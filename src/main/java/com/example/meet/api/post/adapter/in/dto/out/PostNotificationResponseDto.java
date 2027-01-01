package com.example.meet.api.post.adapter.in.dto.out;

import com.example.meet.api.post.application.domain.entity.PostNotification;
import com.example.meet.api.post.application.domain.entity.PostNotificationStatus;
import com.example.meet.api.post.application.domain.entity.PostNotificationType;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PostNotificationResponseDto {
    private Long id;
    private LocalDateTime scheduledAt;
    private PostNotificationType type;
    private PostNotificationStatus status;
    private List<Long> recipientIds;

    public static PostNotificationResponseDto from(PostNotification notification) {
        return PostNotificationResponseDto.builder()
                .id(notification.getId())
                .scheduledAt(notification.getScheduledAt())
                .type(notification.getType())
                .status(notification.getStatus())
                .recipientIds(notification.getRecipients().stream().map(member -> member.getId()).sorted().toList())
                .build();
    }
}
