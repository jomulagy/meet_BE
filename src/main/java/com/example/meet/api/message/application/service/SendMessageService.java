package com.example.meet.api.message.application.service;

import com.example.meet.api.member.application.domain.entity.Member;
import com.example.meet.infrastructure.dto.TemplateArgs;
import com.example.meet.infrastructure.enumulation.Message;
import com.example.meet.infrastructure.utils.MessageManager;
import com.example.meet.api.message.application.port.in.SendMessageUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SendMessageService implements SendMessageUseCase {
    private final MessageManager messageManager;

    @Override
    public void sendParticipate(String title, String id) {
        TemplateArgs templateArgs = TemplateArgs.builder()
                .title(title)
                .scheduleType(null)
                .but(id)
                .build();
        Message.PARTICIPATE.setTemplateArgs(templateArgs);

        messageManager.sendAll(Message.PARTICIPATE).block();
    }

    @Override
    public void sendVoteCreated(String title, String id) {
        TemplateArgs templateArgs = TemplateArgs.builder()
                .title(title)
                .but(id)
                .scheduleType(null)
                .build();


        Message.VOTE.setTemplateArgs(templateArgs);
        messageManager.sendAll(Message.VOTE).block();
    }

    @Override
    public void sendVoteItemCreated(String title, String id) {
        TemplateArgs templateArgs = TemplateArgs.builder()
                .title(title)
                .but(id)
                .scheduleType(null)
                .build();

        Message.VOTE_ITEM_CREATED.setTemplateArgs(templateArgs);
        messageManager.sendAll(Message.VOTE_ITEM_CREATED).block();
    }

    @Override
    public void sendVoteTerminated(String title, String id) {
        TemplateArgs templateArgs = TemplateArgs.builder()
                .title(title)
                .but(id)
                .scheduleType(null)
                .build();

        Message.VOTE_TERMINATE.setTemplateArgs(templateArgs);
        messageManager.sendAll(Message.VOTE_TERMINATE).block();
    }

    @Override
    public void sendParticipateVoteTerminated(String title, Long id) {
        TemplateArgs templateArgs = TemplateArgs.builder()
                .title(title)
                .but(String.valueOf(id))
                .scheduleType(null)
                .build();

        Message.PARTICIPATE_TERMINATE.setTemplateArgs(templateArgs);
        messageManager.sendAll(Message.PARTICIPATE_TERMINATE).block();
    }

    @Override
    public void sendParticipantInputReminder(String title, Long id) {
        TemplateArgs templateArgs = TemplateArgs.builder()
                .title(title)
                .but(String.valueOf(id))
                .build();

        Message.PARTICIPANT_INPUT_REMIND.setTemplateArgs(templateArgs);
        messageManager.sendMe(Message.PARTICIPANT_INPUT_REMIND).block();
    }

    @Override
    public void sendMeetNotification(String title, Long id, Member member) {
        TemplateArgs templateArgs = TemplateArgs.builder()
                .title(title)
                .but(String.valueOf(id))
                .scheduleType(null)
                .build();

        Message.MEET_NOTIFICATION.setTemplateArgs(templateArgs);
        messageManager.send(Message.MEET_NOTIFICATION, member).block();
    }

    @Override
    public void sendDepositPenalty(Member member, String meetTitle, String deadline) {
        TemplateArgs templateArgs = TemplateArgs.builder()
                .title(meetTitle)
                .deadline(deadline)
                .build();

        Message.DEPOSIT_PENALTY.setTemplateArgs(templateArgs);
        messageManager.sendMe(Message.DEPOSIT_PENALTY).block();
    }

    @Override
    public void sendVoteEndReminder(String title, String id) {
        TemplateArgs templateArgs = TemplateArgs.builder()
                .title(title)
                .but(id)
                .scheduleType(null)
                .build();

        Message.VOTE_END_REMIND.setTemplateArgs(templateArgs);
        messageManager.sendAll(Message.VOTE_END_REMIND).block();
    }

    @Override
    public void sendScheduledPostNotification(String title, Long id, Member member) {
        TemplateArgs templateArgs = TemplateArgs.builder()
                .title("remind " + title)
                .but(String.valueOf(id))
                .build();
        Message.POST.setTemplateArgs(templateArgs);
        messageManager.send(Message.POST, member).block();
    }
}
