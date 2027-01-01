package com.example.meet.infrastructure.exception;

import com.example.meet.infrastructure.CommonResponse;
import com.example.meet.infrastructure.enumulation.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;


@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    protected CommonResponse<Void> handleBusinessException(HttpServletRequest request, BusinessException e) {
        return CommonResponse.fail(e.getErrorCode());
    }

    @ExceptionHandler(Exception.class)
    protected CommonResponse<Void> handleException(HttpServletRequest request, Exception e) {
        log.error("Unhandled server error for {} {}", request.getMethod(), request.getRequestURI(), e);
        return CommonResponse.fail(ErrorCode.INTERNAL_SERVER_ERROR);
    }
}
