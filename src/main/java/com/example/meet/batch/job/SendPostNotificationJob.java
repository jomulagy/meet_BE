package com.example.meet.batch.job;

import com.example.meet.api.post.application.service.PostNotificationService;
import org.quartz.Job;
import org.quartz.JobExecutionContext;

public class SendPostNotificationJob implements Job {
    private final PostNotificationService notificationService;

    public SendPostNotificationJob(PostNotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    public void execute(JobExecutionContext context) {
        Long id = context.getMergedJobDataMap().getLong("notificationId");
        notificationService.dispatch(id);
    }
}
