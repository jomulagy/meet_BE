package com.example.meet.infrastructure.filter;

import com.example.meet.infrastructure.CommonResponse;
import com.example.meet.infrastructure.enumulation.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.meet.infrastructure.auth.JwtTokenProvider;
import com.example.meet.infrastructure.exception.BusinessException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.PathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.GenericFilterBean;
import java.util.List;

@RequiredArgsConstructor
public class JwtAuthenticationFilter extends GenericFilterBean {
    private final JwtTokenProvider jwtTokenProvider;
    private final List<String> whiteList = List.of("/auth/login", "/auth/token/refresh", "/auth/test-login", "/v2/api-docs", "/v3/api-docs",
            "/v3/api-docs/**", "/swagger-resources",
            "/swagger-resources/**", "/configuration/ui", "/configuration/security", "/swagger-ui/**",
            "/webjars/**", "/swagger-ui.html", "/api-reference", "/favicon.ico", "/test/**", "/batch/**");
    private final PathMatcher pathMatcher = new AntPathMatcher();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
        // /auth/** 경로에 대한 요청을 직접 허용
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        String requestURI = httpRequest.getRequestURI();

        try{
            if(!isWhiteListed(requestURI)){
                // 1. Request Header에서 JWT 토큰 추출
                String token = resolveToken((HttpServletRequest) request);

                // 2. validateToken으로 토큰 유효성 검사
                if (token != null && jwtTokenProvider.validateToken(token)) {
                    // 토큰이 유효할 경우 토큰에서 Authentication 객체를 가지고 와서 SecurityContext에 저장
                    Authentication authentication = jwtTokenProvider.getAuthentication(token);
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
                else{
                    throw new BusinessException(ErrorCode.JWT_TOKEN_INVALID);
                }
            }

            chain.doFilter(request, response);
        } catch (BusinessException e) {
            handleException(response, e);
        }
        
    }

    private void handleException(ServletResponse response, BusinessException e) throws IOException, ServletException {
        ObjectMapper objectMapper = new ObjectMapper();
        if (response instanceof ServletResponse) {
            HttpServletResponse httpResponse = (HttpServletResponse) response;
            httpResponse.setHeader("Content-Type", "application/json; charset=UTF-8");
            httpResponse.setStatus(e.getErrorCode().getHttpStatus().value());
            httpResponse.setCharacterEncoding("UTF-8");


            String jsonResponse = objectMapper.writeValueAsString(CommonResponse.fail(e.getErrorCode()));
            httpResponse.getWriter().write(jsonResponse);
            httpResponse.getWriter().flush();
        } else {
            throw new ServletException("Expected HttpServletResponse but got " + response.getClass().getName());
        }
    }

    // Request Header에서 토큰 정보 추출
    private String resolveToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer")) {
            return bearerToken.substring(7);
        }
        return null;
    }

    private boolean isWhiteListed(String requestURI) {
        for (String pattern : whiteList) {
            if (pathMatcher.match(pattern, requestURI)) {
                return true;
            }
        }
        return false;
    }
}

