package com.example.meet.api.post.application.service;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.example.meet.api.member.application.domain.entity.Member;
import com.example.meet.api.message.application.port.in.SendMessageUseCase;
import com.example.meet.api.post.application.domain.entity.Post;
import com.example.meet.api.post.application.domain.entity.PostNotification;
import com.example.meet.api.post.application.domain.entity.PostNotificationType;
import com.example.meet.api.post.application.port.in.GetPostUseCase;
import com.example.meet.api.post.application.port.out.GetPostPort;
import com.example.meet.api.member.application.port.out.GetMemberPort;
import com.example.meet.api.auth.application.port.in.GetLogginedInfoUseCase;
import com.example.meet.infrastructure.repository.PostNotificationRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.quartz.Scheduler;

class PostNotificationServiceTest {
    @Test
    void manualNotificationSendsOnlyToConfiguredRecipients() {
        PostNotificationRepository repository = mock(PostNotificationRepository.class);
        SendMessageUseCase sendMessage = mock(SendMessageUseCase.class);
        Post post = Post.builder().id(80L).title("모임 안내").build();
        Member firstRecipient = Member.builder().id(101L).name("민지").email("m@example.test").build();
        Member secondRecipient = Member.builder().id(202L).name("지훈").email("j@example.test").build();
        PostNotification notification = PostNotification.scheduled(post, LocalDateTime.now().plusHours(1),
                PostNotificationType.MANUAL, Set.of(firstRecipient, secondRecipient));
        when(repository.findById(11L)).thenReturn(Optional.of(notification));
        PostNotificationService service = new PostNotificationService(repository, mock(GetPostUseCase.class),
                mock(GetPostPort.class), mock(GetMemberPort.class), mock(GetLogginedInfoUseCase.class),
                mock(Scheduler.class), sendMessage);

        service.dispatch(11L);

        verify(sendMessage).sendScheduledPostNotification("모임 안내", 80L, firstRecipient);
        verify(sendMessage).sendScheduledPostNotification("모임 안내", 80L, secondRecipient);
        verifyNoMoreInteractions(sendMessage);
    }
}
