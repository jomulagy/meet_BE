package com.example.meet.api.post.adapter.in;

import static java.lang.Long.parseLong;

import com.example.meet.infrastructure.CommonResponse;
import com.example.meet.api.post.adapter.in.dto.CreateMeetRequestDto;
import com.example.meet.api.post.adapter.in.dto.in.DeleteMeetRequestDto;
import com.example.meet.api.post.adapter.in.dto.in.GetPostRequestDto;
import com.example.meet.api.post.adapter.in.dto.in.SaveMeetDateRequestDto;
import com.example.meet.api.post.adapter.in.dto.in.UpdatePostRequestDto;
import com.example.meet.api.post.adapter.in.dto.CreateMeetResponseDto;
import com.example.meet.api.post.adapter.in.dto.out.UpdatePostResponseDto;
import com.example.meet.api.post.adapter.in.dto.out.GetPostResponseDto;
import com.example.meet.api.post.adapter.in.dto.in.SavePostNotificationRequestDto;
import com.example.meet.api.post.adapter.in.dto.out.PostNotificationResponseDto;
import com.example.meet.api.post.adapter.in.dto.out.PostNotificationRecipientResponseDto;
import com.example.meet.api.post.application.service.PostNotificationService;
import com.example.meet.api.post.application.port.in.CreatePostUseCase;
import com.example.meet.api.post.application.port.in.GetPostUseCase;
import com.example.meet.api.post.application.port.in.UpdatePostUseCase;
import com.example.meet.service.MeetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import jakarta.validation.Valid;

@RestController
@RequiredArgsConstructor
@RequestMapping("/post")
public class PostController {
    private final MeetService meetService;
    private final CreatePostUseCase createPostUseCase;
    private final GetPostUseCase getPostUseCase;
    private final UpdatePostUseCase updatePostUseCase;
    private final PostNotificationService postNotificationService;

    @GetMapping("/{postId}/notifications")
    public CommonResponse<List<PostNotificationResponseDto>> getNotifications(@PathVariable Long postId) {
        return CommonResponse.success(postNotificationService.findByPostId(postId));
    }

    @GetMapping("/{postId}/notifications/recipients")
    public CommonResponse<List<PostNotificationRecipientResponseDto>> getNotificationRecipients(@PathVariable Long postId) {
        return CommonResponse.success(postNotificationService.findRecipients(postId));
    }

    @PostMapping("/{postId}/notifications")
    public CommonResponse<PostNotificationResponseDto> createNotification(@PathVariable Long postId,
            @Valid @RequestBody SavePostNotificationRequestDto request) {
        return CommonResponse.success(postNotificationService.create(postId, request));
    }

    @PutMapping("/{postId}/notifications/{notificationId}")
    public CommonResponse<PostNotificationResponseDto> updateNotification(@PathVariable Long postId,
            @PathVariable Long notificationId, @Valid @RequestBody SavePostNotificationRequestDto request) {
        return CommonResponse.success(postNotificationService.update(postId, notificationId, request));
    }

    @DeleteMapping("/{postId}/notifications/{notificationId}")
    public CommonResponse<Void> deleteNotification(@PathVariable Long postId, @PathVariable Long notificationId) {
        postNotificationService.delete(postId, notificationId);
        return CommonResponse.success();
    }

    @PostMapping("/create/meet")
    public CommonResponse<CreateMeetResponseDto> createMeet(@RequestBody CreateMeetRequestDto requestDto){
        return CommonResponse.success(createPostUseCase.createMeet(requestDto));
    }

    @PostMapping("/create/notification")
    public CommonResponse<CreateMeetResponseDto> createNotification(@RequestBody CreateMeetRequestDto requestDto){
        return CommonResponse.success(createPostUseCase.createNotification(requestDto));
    }

    @PostMapping("/create/vote")
    public CommonResponse<CreateMeetResponseDto> createVote(@RequestBody CreateMeetRequestDto requestDto){
        return CommonResponse.success(createPostUseCase.createVote(requestDto));
    }

    @PostMapping("/create/travel")
    public CommonResponse<CreateMeetResponseDto> createTravel(@RequestBody CreateMeetRequestDto requestDto){
        return CommonResponse.success(createPostUseCase.createTravel(requestDto));
    }

    @GetMapping("/list")
    public CommonResponse<List<GetPostResponseDto>> findPostList(@RequestParam String type){
        return CommonResponse.success(getPostUseCase.findPostList(type));
    }

    @GetMapping("/{postId}")
    public CommonResponse<GetPostResponseDto> findPost(@PathVariable(name = "postId") Long postId){
        GetPostRequestDto inDto = GetPostRequestDto.builder()
                .postId(postId)
                .build();

        return CommonResponse.success(getPostUseCase.get(inDto));
    }

    @PutMapping("")
    public CommonResponse<UpdatePostResponseDto> editMeet(@RequestParam String meetId, @RequestBody UpdatePostRequestDto requestDto){
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();

        UpdatePostRequestDto inDto = UpdatePostRequestDto.builder()
                .postId(parseLong(meetId))
                .title(requestDto.getTitle())
                .content(requestDto.getContent())
                .date(requestDto.getDate())
                .time(requestDto.getTime())
                .place(requestDto.getPlace())
                .build();

        return CommonResponse.success(updatePostUseCase.update(inDto));
    }

    @DeleteMapping("")
    public CommonResponse<Void> deleteMeet(@RequestParam String meetId){
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();

        DeleteMeetRequestDto inDto = DeleteMeetRequestDto.builder()
                .userId(parseLong(userDetails.getUsername()))
                .meetId(parseLong(meetId))
                .build();
        meetService.deleteMeet(inDto);
        return CommonResponse.success();
    }

    @PutMapping("/{postId}/meetDate")
    public CommonResponse<Void> saveMeetDate(@PathVariable(name = "postId") Long postId,
                                             @RequestBody SaveMeetDateRequestDto requestDto) {
        SaveMeetDateRequestDto inDto = SaveMeetDateRequestDto.builder()
                .postId(postId)
                .meetDate(requestDto.getMeetDate())
                .build();

        updatePostUseCase.saveMeetDate(inDto);
        return CommonResponse.success();
    }


}
