package com.example.meet.infrastructure.utils;

import com.example.meet.api.member.application.port.out.GetMemberPort;
import com.example.meet.infrastructure.enumulation.MemberRole;
import com.example.meet.infrastructure.utils.dto.in.MessageRequestDto;
import com.example.meet.infrastructure.enumulation.ErrorCode;
import com.example.meet.infrastructure.enumulation.Message;
import com.example.meet.infrastructure.exception.BusinessException;
import com.example.meet.api.member.application.domain.entity.Member;
import com.example.meet.infrastructure.repository.MemberRepository;
import com.example.meet.service.AuthService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

@Slf4j
@Component
@RequiredArgsConstructor
public class MessageManager {
    private static final String TEST_USER_ID = "-1";
    private final String REQUEST_URI = "http://43.203.36.37/";
    private final MemberRepository memberRepository;
    private final ObjectMapper objectMapper;
    private final AuthService authService;

    private final GetMemberPort getMemberPort;
    @Value("${spring.profiles.active:}")
    private String activeProfiles;

    public Mono<String> sendAll(Message msg){
        if (isTestUser()) {
            log.info("Skipping Kakao broadcast for TEST_USER");
            return Mono.empty();
        }
        if(!activeProfiles.contains("deploy")){
            return Mono.empty();
        }

        WebClient webClient = WebClient.builder().build();
        String url = "https://kapi.kakao.com/v1/api/talk/friends/message/send";
        List<String> uuids = getAllUUIDs();

        if(uuids.isEmpty()){
            return Mono.empty();
        }

        MessageRequestDto messageRequestDto = MessageRequestDto.builder()
                .receiverUuids(uuids)
                .requestUrl(REQUEST_URI)
                .templateId(msg.getId())
                .templateArgs(msg.getTemplateArgs())
                .build();

        try{
            String receiverUuidsJson = convertListToJson(messageRequestDto.getReceiverUuids());
            String templateArgsJson = objectMapper.writeValueAsString(messageRequestDto.getTemplateArgs());

            log.info("receiver_uuids : {}", receiverUuidsJson);
            log.info("template_id : {}", messageRequestDto.getTemplateId());
            log.info("template_args : {}", templateArgsJson);

            Mono<String> response = webClient.post()
                    .uri(url)
                    .headers(headers -> {
                        headers.setBearerAuth(authService.getAccessToken());
                        headers.setContentType(org.springframework.http.MediaType.APPLICATION_FORM_URLENCODED);
                    })
                    .body(BodyInserters.fromFormData("receiver_uuids", receiverUuidsJson)
                            .with("request_url", messageRequestDto.getRequestUrl())
                            .with("template_id", messageRequestDto.getTemplateId())
                            .with("template_args", templateArgsJson))
                    .retrieve()
                    .bodyToMono(String.class)
                    .doOnError(Exception.class, ex -> {
                        try {
                            String errorBody = ex.getLocalizedMessage();
                            System.err.println("Error response: " + errorBody);
                        } catch (Exception e) {
                            System.err.println("Error reading response body: " + e.getMessage());
                        }
                    })
                    .onErrorResume(WebClientResponseException.class, ex -> {
                        System.err.println("Caught WebClientResponseException: " + ex.getMessage());
                        return Mono.error(ex);
                    });
            return response;
        } catch (JsonProcessingException e) {
            throw new BusinessException(ErrorCode.JSON_CONVERT_ERROR);
        }
    }

    public Mono<String> send(Message message, Member member) {
        if (isTestUser()) {
            log.info("Skipping Kakao message for TEST_USER");
            return Mono.empty();
        }
        if(!activeProfiles.contains("deploy")){
            return Mono.empty();
        }

        if(member.getUuid() == null){
            return Mono.empty();
        }

        WebClient webClient = WebClient.builder().build();
        String url = "https://kapi.kakao.com/v1/api/talk/friends/message/send";

        List<String> uuids = new ArrayList<>();
        uuids.add(member.getUuid());

        MessageRequestDto messageRequestDto = MessageRequestDto.builder()
                .receiverUuids(uuids)
                .requestUrl(REQUEST_URI)
                .templateId(message.getId())
                .templateArgs(message.getTemplateArgs())
                .build();

        try{
            String receiverUuidsJson = convertListToJson(messageRequestDto.getReceiverUuids());
            String templateArgsJson = objectMapper.writeValueAsString(messageRequestDto.getTemplateArgs());

            Mono<String> response = webClient.post()
                    .uri(url)
                    .headers(headers -> {
                        headers.setBearerAuth(authService.getAccessToken());
                        headers.setContentType(org.springframework.http.MediaType.APPLICATION_FORM_URLENCODED);
                    })
                    .body(BodyInserters.fromFormData("receiver_uuids", receiverUuidsJson)
                            .with("request_url", messageRequestDto.getRequestUrl())
                            .with("template_id", messageRequestDto.getTemplateId())
                            .with("template_args", templateArgsJson))
                    .retrieve()
                    .bodyToMono(String.class)
                    .doOnError(WebClientResponseException.class, ex -> {
                        try {
                            String errorBody = ex.getResponseBodyAsString();
                            System.err.println("Error response: " + errorBody);
                        } catch (Exception e) {
                            System.err.println("Error reading response body: " + e.getMessage());
                        }
                    })
                    .onErrorResume(WebClientResponseException.class, ex -> {
                        System.err.println("Caught WebClientResponseException: " + ex.getMessage());
                        return Mono.error(ex);
                    });
            return response;
        } catch (JsonProcessingException e) {
            throw new BusinessException(ErrorCode.JSON_CONVERT_ERROR);
        }
    }

    public Mono<String> sendMe(Message message) {
        if (isTestUser()) {
            log.info("Skipping Kakao memo for TEST_USER");
            return Mono.empty();
        }
//        if(!activeProfiles.contains("deploy")){
//            return Mono.empty();
//        }

        WebClient webClient = WebClient.builder().build();
        String url = "https://kapi.kakao.com/v2/api/talk/memo/send";

        MessageRequestDto messageRequestDto = MessageRequestDto.builder()
                .requestUrl(REQUEST_URI)
                .templateId(message.getId())
                .templateArgs(message.getTemplateArgs())
                .build();

        try{
            String templateArgsJson = objectMapper.writeValueAsString(messageRequestDto.getTemplateArgs());

            Mono<String> response = webClient.post()
                    .uri(url)
                    .headers(headers -> {
                        headers.setBearerAuth(authService.getAccessToken());
                        headers.setContentType(org.springframework.http.MediaType.APPLICATION_FORM_URLENCODED);
                    })
                    .body(BodyInserters.fromFormData("template_id", messageRequestDto.getTemplateId()) // template_id 전달
                            .with("template_args", templateArgsJson))
                    .retrieve()
                    .bodyToMono(String.class)
                    .doOnError(WebClientResponseException.class, ex -> {
                        try {
                            String errorBody = ex.getResponseBodyAsString();
                            System.err.println("Error response: " + errorBody);
                        } catch (Exception e) {
                            System.err.println("Error reading response body: " + e.getMessage());
                        }
                    })
                    .onErrorResume(WebClientResponseException.class, ex -> {
                        System.err.println("Caught WebClientResponseException: " + ex.getMessage());
                        return Mono.error(ex);
                    });
            return response;
        } catch (JsonProcessingException e) {
            throw new BusinessException(ErrorCode.JSON_CONVERT_ERROR);
        }
    }

    private List<String> getAllUUIDs(){
        return getMemberPort.getAllUUIDs();
    }

    private boolean isTestUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null
                && authentication.isAuthenticated()
                && TEST_USER_ID.equals(authentication.getName());
    }

    private String convertListToJson(List<String> list) {
        return "[" + String.join(",", list.stream()
                .map(s -> "\"" + s + "\"")
                .collect(Collectors.toList())) + "]";
    }


}
