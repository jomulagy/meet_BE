package com.example.meet.batch;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.meet.batch.job.SendDepositWarningMessage;
import com.example.meet.infrastructure.repository.BatchLogRepository;
import com.example.meet.infrastructure.repository.MemberRepository;
import com.example.meet.infrastructure.utils.MessageManager;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.quartz.JobDetail;
import org.quartz.JobKey;
import org.quartz.JobExecutionContext;

class SendDepositWarningMessageTest {
    @Test
    void emptyRecipientListDoesNotSendMessages() {
        BatchLogRepository batchLogRepository = mock(BatchLogRepository.class);
        MemberRepository memberRepository = mock(MemberRepository.class);
        MessageManager messageManager = mock(MessageManager.class);
        when(memberRepository.findByDeposit(false)).thenReturn(List.of());
        SendDepositWarningMessage job = new SendDepositWarningMessage(
                batchLogRepository, memberRepository, messageManager);

        JobExecutionContext context = mock(JobExecutionContext.class);
        JobDetail detail = mock(JobDetail.class);
        when(context.getJobDetail()).thenReturn(detail);
        when(detail.getKey()).thenReturn(new JobKey("test"));
        job.execute(context);

        verifyNoInteractions(messageManager);
    }
}
