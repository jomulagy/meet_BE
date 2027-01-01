package com.example.meet.api.post.adapter.in.dto.in;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class SavePostNotificationRequestDto {
    @NotNull
    private LocalDateTime scheduledAt;

    @NotEmpty
    private List<Long> recipientIds;
}
