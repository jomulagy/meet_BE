package com.example.meet.infrastructure.utils;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import com.example.meet.api.member.application.domain.entity.Member;
import com.example.meet.api.member.application.port.out.GetMemberPort;
import com.example.meet.infrastructure.enumulation.Message;
import com.example.meet.infrastructure.repository.MemberRepository;
import com.example.meet.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

class MessageManagerTest {
    private final MemberRepository memberRepository = mock(MemberRepository.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final AuthService authService = mock(AuthService.class);
    private final GetMemberPort getMemberPort = mock(GetMemberPort.class);
    private MessageManager messageManager;

    @BeforeEach
    void setUp() {
        messageManager = new MessageManager(memberRepository, objectMapper, authService, getMemberPort);
        ReflectionTestUtils.setField(messageManager, "activeProfiles", "deploy");
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "-1", "", List.of(new SimpleGrantedAuthority("USER"))));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void testUserSkipsBroadcastWithoutLookingUpRecipientsOrToken() {
        assertNull(messageManager.sendAll(Message.POST).block());

        verifyNoInteractions(authService, getMemberPort);
    }

    @Test
    void testUserSkipsDirectMessageWithoutRequestingToken() {
        Member member = Member.builder().id(22L).uuid("friend-uuid").build();

        assertNull(messageManager.send(Message.POST, member).block());

        verifyNoInteractions(authService, getMemberPort);
    }

    @Test
    void testUserSkipsMemoWithoutRequestingToken() {
        assertNull(messageManager.sendMe(Message.POST).block());

        verifyNoInteractions(authService, getMemberPort);
    }
}
