package com.example.meet.api.post.adapter.in.dto.out;

import com.example.meet.api.member.application.domain.entity.Member;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PostNotificationRecipientResponseDto {
    private Long id;
    private String name;

    public static PostNotificationRecipientResponseDto from(Member member) {
        return PostNotificationRecipientResponseDto.builder()
                .id(member.getId())
                .name(member.getName())
                .build();
    }
}
