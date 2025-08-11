package com.example.vkservice.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingRequestHeaderException;
import javax.servlet.http.HttpServletRequest;
import javax.validation.ConstraintViolationException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private HttpServletRequest request;

    @BeforeEach
    void setup() {
        handler = new GlobalExceptionHandler();
        request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn("/test/uri");
    }

    @Test
    void handleNotReadable_returnsBadRequest() {
        HttpMessageNotReadableException ex = mock(HttpMessageNotReadableException.class);
        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response = handler.handleNotReadable(ex, request);

        assertThat(response.getStatusCodeValue()).isEqualTo(400);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getError()).isEqualTo("Bad Request");
        assertThat(response.getBody().getMessage()).isEqualTo("Некорректное тело запроса");
        assertThat(response.getBody().getPath()).isEqualTo("/test/uri");
    }

    @Test
    void handleConstraintViolation_returnsBadRequestWithMessage() {
        ConstraintViolationException ex = new ConstraintViolationException("Ошибка constraint", null);
        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response = handler.handleConstraintViolation(ex, request);

        assertThat(response.getStatusCodeValue()).isEqualTo(400);
        assertThat(response.getBody().getMessage()).contains("Ошибка constraint");
        assertThat(response.getBody().getPath()).isEqualTo("/test/uri");
    }

    @Test
    void handleMissingHeader_returnsBadRequestWithHeaderName() {
        MissingRequestHeaderException ex = new MissingRequestHeaderException("vk_service_token", null);
        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response = handler.handleMissingHeader(ex, request);

        assertThat(response.getStatusCodeValue()).isEqualTo(400);
        assertThat(response.getBody().getMessage()).contains("vk_service_token");
        assertThat(response.getBody().getPath()).isEqualTo("/test/uri");
    }

    @Test
    void handleRuntime_returnsBadGateway() {
        RuntimeException ex = new RuntimeException("Ошибка внешнего сервиса");
        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response = handler.handleRuntime(ex, request);

        assertThat(response.getStatusCodeValue()).isEqualTo(502);
        assertThat(response.getBody().getMessage()).isEqualTo("Ошибка внешнего сервиса");
        assertThat(response.getBody().getPath()).isEqualTo("/test/uri");
    }

    @Test
    void handleGeneric_returnsInternalServerError() {
        Exception ex = new Exception("Что-то пошло не так");
        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response = handler.handleGeneric(ex, request);

        assertThat(response.getStatusCodeValue()).isEqualTo(500);
        assertThat(response.getBody().getMessage()).isEqualTo("Внутренняя ошибка сервера");
        assertThat(response.getBody().getPath()).isEqualTo("/test/uri");
    }
}
