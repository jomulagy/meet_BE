package com.example.meet.api.post.application.service;

import com.example.meet.api.auth.application.port.in.GetLogginedInfoUseCase;
import com.example.meet.api.member.application.domain.entity.Member;
import com.example.meet.api.member.application.port.out.GetMemberPort;
import com.example.meet.api.message.application.port.in.SendMessageUseCase;
import com.example.meet.api.post.adapter.in.dto.in.SavePostNotificationRequestDto;
import com.example.meet.api.post.adapter.in.dto.out.PostNotificationResponseDto;
import com.example.meet.api.post.adapter.in.dto.out.PostNotificationRecipientResponseDto;
import com.example.meet.api.post.application.domain.entity.Post;
import com.example.meet.api.post.application.domain.entity.PostNotification;
import com.example.meet.api.post.application.domain.entity.PostNotificationStatus;
import com.example.meet.api.post.application.domain.entity.PostNotificationType;
import com.example.meet.api.post.application.port.in.GetPostUseCase;
import com.example.meet.api.post.application.port.out.GetPostPort;
import com.example.meet.infrastructure.enumulation.ErrorCode;
import com.example.meet.infrastructure.enumulation.MemberRole;
import com.example.meet.infrastructure.exception.BusinessException;
import com.example.meet.infrastructure.repository.PostNotificationRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.LinkedHashSet;
import lombok.RequiredArgsConstructor;
import org.quartz.JobBuilder;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.TriggerBuilder;
import org.springframework.stereotype.Service;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PostNotificationService {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private final PostNotificationRepository repository;
    private final GetPostUseCase getPostUseCase;
    private final GetPostPort getPostPort;
    private final GetMemberPort getMemberPort;
    private final GetLogginedInfoUseCase login;
    private final Scheduler scheduler;
    private final SendMessageUseCase sendMessage;

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void restoreAutomaticMeetReminders() {
        getPostPort.findAll().stream()
                .filter(post -> post.getMeetDate() != null)
                .forEach(post -> scheduleAutomaticMeetReminder(post.getId(), post.getMeetDate().atTime(0, 0)));
    }

    @Transactional(readOnly = true)
    public List<PostNotificationResponseDto> findByPostId(Long postId) {
        Post post = getPostUseCase.getEntity(postId);
        authorize(post);
        return repository.findByPost_IdOrderByScheduledAtAsc(postId).stream()
                .map(PostNotificationResponseDto::from).toList();
    }

    @Transactional(readOnly = true)
    public List<PostNotificationRecipientResponseDto> findRecipients(Long postId) {
        Post post = getPostUseCase.getEntity(postId);
        authorize(post);
        return getMemberPort.getAllMembers().stream()
                .filter(member -> member.getUuid() != null && member.getRole() != MemberRole.denied)
                .sorted((left, right) -> left.getName().compareToIgnoreCase(right.getName()))
                .map(PostNotificationRecipientResponseDto::from)
                .toList();
    }

    @Transactional
    public PostNotificationResponseDto create(Long postId, SavePostNotificationRequestDto request) {
        Post post = getPostUseCase.getEntity(postId);
        authorize(post);
        validateSchedule(request.getScheduledAt());
        Set<Member> recipients = resolveRecipients(request.getRecipientIds());
        PostNotification notification = repository.save(PostNotification.scheduled(
                post, request.getScheduledAt(), PostNotificationType.MANUAL, recipients));
        schedule(notification);
        return PostNotificationResponseDto.from(notification);
    }

    @Transactional
    public PostNotificationResponseDto update(Long postId, Long notificationId, SavePostNotificationRequestDto request) {
        Post post = getPostUseCase.getEntity(postId);
        authorize(post);
        PostNotification notification = find(postId, notificationId);
        if (notification.getType() != PostNotificationType.MANUAL) {
            throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE);
        }
        validateSchedule(request.getScheduledAt());
        Set<Member> recipients = resolveRecipients(request.getRecipientIds());
        unschedule(notificationId);
        notification.reschedule(request.getScheduledAt(), recipients);
        schedule(notification);
        return PostNotificationResponseDto.from(notification);
    }

    @Transactional
    public void delete(Long postId, Long notificationId) {
        Post post = getPostUseCase.getEntity(postId);
        authorize(post);
        PostNotification notification = find(postId, notificationId);
        if (notification.getType() != PostNotificationType.MANUAL) {
            throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE);
        }
        unschedule(notificationId);
        notification.cancel();
    }

    @Transactional
    public void scheduleAutomaticMeetReminder(Long postId, LocalDateTime meetDateTime) {
        // 기존 Quartz job이 남아 있으면 새 예약과 중복 발송되므로 제거한다.
        try { scheduler.deleteJob(JobKey.jobKey("NotifyMeet_" + postId)); }
        catch (Exception exception) { throw new IllegalStateException("기존 모임 알림 스케줄 삭제 실패", exception); }
        Post post = getPostUseCase.getEntity(postId);
        var scheduledAt = meetDateTime.minusDays(7).withHour(9).withMinute(0).withSecond(0).withNano(0);
        var existing = repository.findByPost_IdAndType(postId, PostNotificationType.MEET_ONE_WEEK_BEFORE);
        if (scheduledAt.isBefore(LocalDateTime.now(SEOUL))) {
            existing.ifPresent(item -> { unschedule(item.getId()); item.cancel(); });
            return;
        }
        PostNotification notification = existing.orElseGet(() -> repository.save(
                PostNotification.scheduled(post, scheduledAt, PostNotificationType.MEET_ONE_WEEK_BEFORE, Set.of())));
        if (existing.isPresent()) notification.reschedule(scheduledAt);
        schedule(notification);
    }

    @Transactional
    public void dispatch(Long notificationId) {
        PostNotification notification = repository.findById(notificationId).orElse(null);
        if (notification == null || notification.getStatus() != PostNotificationStatus.SCHEDULED) return;
        try {
            Post post = notification.getPost();
            if (notification.getType() == PostNotificationType.MEET_ONE_WEEK_BEFORE) {
                var vote = post.getParticipateVote();
                if (vote != null) vote.getParticipateVoteItems().stream()
                        .filter(item -> Boolean.TRUE.equals(item.getIsParticipate()))
                        .flatMap(item -> item.getParticipateVoters().stream())
                        .forEach(member -> sendMessage.sendMeetNotification(post.getTitle(), post.getId(), member));
            } else {
                for (Member member : notification.getRecipients()) {
                    sendMessage.sendScheduledPostNotification(post.getTitle(), post.getId(), member);
                }
            }
            notification.markSent();
        } catch (RuntimeException exception) {
            notification.markFailed();
            throw exception;
        }
    }

    private void authorize(Post post) {
        Member user = login.get();
        if (user.getRole() != MemberRole.admin && !Objects.equals(post.getAuthor().getId(), user.getId())) {
            throw new BusinessException(ErrorCode.MEET_EDIT_PERMISSION_REQUIRED);
        }
    }

    private PostNotification find(Long postId, Long id) {
        return repository.findById(id).filter(n -> Objects.equals(n.getPost().getId(), postId))
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOTIFICATION_NOT_EXISTS));
    }

    private void validateSchedule(LocalDateTime scheduledAt) {
        if (scheduledAt == null || !scheduledAt.isAfter(LocalDateTime.now(SEOUL))) {
            throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE);
        }
    }

    private Set<Member> resolveRecipients(List<Long> recipientIds) {
        if (recipientIds == null || recipientIds.isEmpty()) {
            throw new BusinessException(ErrorCode.POST_NOTIFICATION_RECIPIENT_REQUIRED);
        }
        Set<Long> requestedIds = new LinkedHashSet<>(recipientIds);
        if (requestedIds.size() != recipientIds.size()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE);
        }
        Set<Member> recipients = getMemberPort.getAllMembers().stream()
                .filter(member -> requestedIds.contains(member.getId()))
                .filter(member -> member.getUuid() != null && member.getRole() != MemberRole.denied)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
        if (recipients.size() != requestedIds.size()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE);
        }
        return recipients;
    }

    private void schedule(PostNotification notification) {
        try {
            JobKey key = jobKey(notification.getId());
            if (scheduler.checkExists(key)) scheduler.deleteJob(key);
            var job = JobBuilder.newJob(com.example.meet.batch.job.SendPostNotificationJob.class)
                    .withIdentity(key).usingJobData("notificationId", notification.getId()).build();
            var trigger = TriggerBuilder.newTrigger().withIdentity("trigger_" + key.getName(), "POST_NOTIFICATION")
                    .forJob(job).startAt(java.util.Date.from(notification.getScheduledAt().atZone(SEOUL).toInstant())).build();
            scheduler.scheduleJob(job, trigger);
        } catch (Exception exception) {
            throw new IllegalStateException("예약 알림 스케줄 등록 실패", exception);
        }
    }

    private void unschedule(Long id) {
        try { scheduler.deleteJob(jobKey(id)); }
        catch (Exception exception) { throw new IllegalStateException("예약 알림 스케줄 삭제 실패", exception); }
    }

    private JobKey jobKey(Long id) { return JobKey.jobKey("PostNotification_" + id, "POST_NOTIFICATION"); }
}
