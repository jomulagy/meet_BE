package com.example.meet.service;

import com.example.meet.infrastructure.dto.response.AdminAccessTokenResponseDto;
import com.example.meet.infrastructure.exception.BusinessException;
import com.example.meet.infrastructure.enumulation.ErrorCode;
import com.example.meet.infrastructure.enumulation.MemberRole;
import com.example.meet.api.member.application.domain.entity.Member;
import com.example.meet.api.token.application.domain.entity.Token;
import com.example.meet.infrastructure.repository.MemberRepository;
import com.example.meet.infrastructure.repository.TokenRepository;
import java.time.LocalDateTime;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {
    @Value("${kakao.rest-api-key}")
    private String kakaoRestApiKey;
    @Value("${kakao.client-secret}")
    private String kakaoClientSecret;

    private final MemberRepository memberRepository;
    private final TokenRepository tokenRepository;



    public AdminAccessTokenResponseDto findAdminAccessToken(Long userId) {
        //로그인 한 유저 확인
        Member user = memberRepository.findById(userId).orElseThrow(
                () -> new BusinessException(ErrorCode.MEMBER_NOT_EXISTS)
        );

        //로그인 한 유저의 권한 확인 (관리자 여부)
        if(!user.getRole().equals(MemberRole.admin)){
            throw new BusinessException(ErrorCode.MEMBER_PERMISSION_REQUIRED);
        }

        return AdminAccessTokenResponseDto.builder()
                .adminAccessToken(getAccessToken())
                .build();
    }

    private boolean isAccessTokenExpired(Token accessToken) {
        return accessToken== null || accessToken.getExpiresIn() == null || LocalDateTime.now().isAfter(accessToken.getExpiresIn());
    }

    public String getAccessToken() {
        Token kakaoToken = tokenRepository.findByName("kakao");
        if (isAccessTokenExpired(kakaoToken)) {
            kakaoToken = refreshAccessToken();
        }
        return kakaoToken.getAccessToken();
    }

    @Transactional
    public Token refreshAccessToken() {
        Token kakaoToken = tokenRepository.findByName("kakao");
        if (kakaoToken == null || kakaoToken.getRefreshToken() == null
                || kakaoToken.getRefreshToken().isBlank()) {
            log.warn("Kakao admin refresh token is missing");
            throw new BusinessException(ErrorCode.KAKAO_TOKEN_REFRESH_FAILED);
        }

        WebClient webClient = WebClient.builder().build();
        try {
            Map response = webClient.post()
                    .uri("https://kauth.kakao.com/oauth/token")
                    .headers(headers -> headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED))
                    .body(BodyInserters.fromFormData("grant_type", "refresh_token")
                            .with("client_id", kakaoRestApiKey)
                            .with("refresh_token", kakaoToken.getRefreshToken())
                            .with("client_secret", kakaoClientSecret))
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();

            if (response == null || !(response.get("access_token") instanceof String accessToken)
                    || !(response.get("expires_in") instanceof Number expiresIn)) {
                log.warn("Kakao admin token refresh response was incomplete");
                throw new BusinessException(ErrorCode.KAKAO_TOKEN_REFRESH_FAILED);
            }

            kakaoToken.setAccessToken(accessToken);
            kakaoToken.setExpiresIn(LocalDateTime.now().plusSeconds(expiresIn.longValue()));
            if (response.get("refresh_token") instanceof String refreshToken && !refreshToken.isBlank()) {
                kakaoToken.setRefreshToken(refreshToken);
            }
            return tokenRepository.save(kakaoToken);
        } catch (BusinessException exception) {
            throw exception;
        } catch (WebClientResponseException exception) {
            log.warn("Kakao admin token refresh rejected with HTTP status {}", exception.getStatusCode());
            throw new BusinessException(ErrorCode.KAKAO_TOKEN_REFRESH_FAILED);
        } catch (WebClientRequestException exception) {
            log.warn("Kakao admin token refresh request failed");
            throw new BusinessException(ErrorCode.KAKAO_TOKEN_REFRESH_FAILED);
        }
    }
}
