package com.example.meet.infrastructure.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.example.meet.infrastructure.CommonResponse;
import com.example.meet.infrastructure.enumulation.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void unexpectedExceptionReturnsGenericServerMessageInsteadOfExceptionText() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/post/create/notification");

        CommonResponse<Void> response = handler.handleException(
                request, new IllegalStateException("internal reactive detail"));

        assertEquals(Integer.toString(ErrorCode.INTERNAL_SERVER_ERROR.getHttpStatus().value()), response.getCode());
        assertEquals(ErrorCode.INTERNAL_SERVER_ERROR.getMessage(), response.getMessage());
        assertNotEquals("internal reactive detail", response.getMessage());
    }

    @Test
    void businessExceptionReturnsItsUserDefinedMessage() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/post/create/notification");

        CommonResponse<Void> response = handler.handleBusinessException(
                request, new BusinessException(ErrorCode.KAKAO_TOKEN_REFRESH_FAILED));

        assertEquals(Integer.toString(ErrorCode.KAKAO_TOKEN_REFRESH_FAILED.getHttpStatus().value()), response.getCode());
        assertEquals(ErrorCode.KAKAO_TOKEN_REFRESH_FAILED.getMessage(), response.getMessage());
    }
}
