package com.example.meet.api.post.application.domain.entity;

import com.example.meet.api.member.application.domain.entity.Member;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.JoinTable;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "post_notification", indexes = {
        @Index(name = "idx_post_notification_post_schedule", columnList = "post_id, scheduled_at")
})
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PostNotification {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_id", nullable = false)
    private Post post;

    @Column(name = "scheduled_at", nullable = false)
    private LocalDateTime scheduledAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "notification_type", nullable = false, length = 40)
    private PostNotificationType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private PostNotificationStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Builder.Default
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "post_notification_recipient",
            joinColumns = @JoinColumn(name = "notification_id"),
            inverseJoinColumns = @JoinColumn(name = "member_id"))
    private Set<Member> recipients = new LinkedHashSet<>();

    public static PostNotification scheduled(Post post, LocalDateTime scheduledAt, PostNotificationType type,
            Set<Member> recipients) {
        LocalDateTime now = LocalDateTime.now(SEOUL);
        return PostNotification.builder()
                .post(post)
                .scheduledAt(scheduledAt)
                .type(type)
                .status(PostNotificationStatus.SCHEDULED)
                .recipients(new LinkedHashSet<>(recipients))
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    public void reschedule(LocalDateTime scheduledAt) {
        this.scheduledAt = scheduledAt;
        this.status = PostNotificationStatus.SCHEDULED;
        this.updatedAt = LocalDateTime.now(SEOUL);
    }

    public void reschedule(LocalDateTime scheduledAt, Set<Member> recipients) {
        reschedule(scheduledAt);
        this.recipients.clear();
        this.recipients.addAll(recipients);
    }

    public void markSent() {
        this.status = PostNotificationStatus.SENT;
        this.updatedAt = LocalDateTime.now(SEOUL);
    }

    public void markFailed() {
        this.status = PostNotificationStatus.FAILED;
        this.updatedAt = LocalDateTime.now(SEOUL);
    }

    public void cancel() {
        this.status = PostNotificationStatus.CANCELLED;
        this.updatedAt = LocalDateTime.now(SEOUL);
    }
}
