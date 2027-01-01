package com.example.meet.api.message.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.meet.api.member.application.domain.entity.Member;
import com.example.meet.infrastructure.enumulation.Message;
import com.example.meet.infrastructure.utils.MessageManager;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

class SendMessageServiceTest {
    @Test
    void scheduledPostNotificationPrefixesTitleWithRemind() {
        MessageManager messageManager = mock(MessageManager.class);
        Member recipient = Member.builder().id(10L).name("받는 사람").email("recipient@example.test").build();
        when(messageManager.send(Message.POST, recipient)).thenReturn(Mono.empty());
        SendMessageService service = new SendMessageService(messageManager);

        service.sendScheduledPostNotification("모임 안내", 80L, recipient);

        assertEquals("remind 모임 안내", Message.POST.getTemplateArgs().getTitle());
        verify(messageManager).send(Message.POST, recipient);
    }
}
