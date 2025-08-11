package com.example.vkservice.service;

import com.example.vkservice.dto.VkRequest;
import com.example.vkservice.dto.VkResponse;
import com.example.vkservice.service.cache.VkServiceCache;
import com.example.vkservice.validator.TokenValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class VkServiceTest {

    private VkServiceCache cache;
    private TokenValidator tokenValidator;
    private VkService service;

    @BeforeEach
    void setUp() {
        cache = mock(VkServiceCache.class);
        tokenValidator = mock(TokenValidator.class);
        service = new VkService(cache, tokenValidator);
    }

    @Test
    void getUserInfo_invalidToken_throws() {
        when(tokenValidator.isValidToken("bad")).thenReturn(false);

        VkRequest req = new VkRequest(1L, 2L);

        assertThatThrownBy(() -> service.getUserInfo(req, "bad"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Invalid token");

        verifyNoInteractions(cache);
    }

    @Test
    void getUserInfo_validToken_delegatesToCache() {
        when(tokenValidator.isValidToken("good")).thenReturn(true);

        VkResponse resp = VkResponse.builder()
                .firstName("Ivan").lastName("Ivanov").member(true).build();
        when(cache.getUserInfo(any(VkRequest.class), eq("good"))).thenReturn(resp);

        VkRequest req = new VkRequest(10L, 20L);
        VkResponse result = service.getUserInfo(req, "good");

        assertThat(result).usingRecursiveComparison().isEqualTo(resp);
        verify(cache, times(1)).getUserInfo(req, "good");
    }
}