package com.example.meet.api.auth.adapter.in;

import com.example.meet.api.member.application.domain.entity.Member;
import com.example.meet.infrastructure.CommonResponse;
import com.example.meet.infrastructure.auth.JwtTokenProvider;
import com.example.meet.infrastructure.auth.JwtTokenResponseDto;
import com.example.meet.infrastructure.enumulation.MemberRole;
import com.example.meet.infrastructure.repository.MemberRepository;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Profile("local")
@RestController
@RequestMapping("/auth")
public class LocalTestAuthController {
    private static final Long TEST_USER_ID = -1L;
    private static final String TEST_USER_NAME = "TEST_USER";

    private final MemberRepository memberRepository;
    private final JwtTokenProvider jwtTokenProvider;

    public LocalTestAuthController(MemberRepository memberRepository, JwtTokenProvider jwtTokenProvider) {
        this.memberRepository = memberRepository;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @PostMapping("/test-login")
    @Transactional
    public CommonResponse<JwtTokenResponseDto> loginAsTestUser() {
        Member member = memberRepository.findById(TEST_USER_ID).orElseGet(() -> memberRepository.save(
                Member.builder()
                        .id(TEST_USER_ID)
                        .name(TEST_USER_NAME)
                        .email("test-user@local.invalid")
                        .role(MemberRole.admin)
                        .deposit(false)
                        .build()));

        if (!TEST_USER_NAME.equals(member.getName())) {
            throw new IllegalStateException("Reserved local test user id is already used by another member");
        }

        Authentication authentication = new UsernamePasswordAuthenticationToken(
                member.getId().toString(),
                "",
                List.of(new SimpleGrantedAuthority("USER")));
        return CommonResponse.success(jwtTokenProvider.generateToken(authentication));
    }
}
