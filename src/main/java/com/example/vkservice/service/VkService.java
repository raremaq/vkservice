package com.example.vkservice.service;

import com.example.vkservice.dto.VkRequest;
import com.example.vkservice.dto.VkResponse;
import com.example.vkservice.service.cache.VkServiceCache;
import com.example.vkservice.validator.TokenValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class VkService {

    private final VkServiceCache vkServiceCache;
    private final TokenValidator tokenValidator;

    public VkResponse getUserInfo(VkRequest request, String token) {
        if (!tokenValidator.isValidToken(token)) {
            throw new RuntimeException("Invalid token");
        }
        //todo parse json -> result -> cache -> response
        return vkServiceCache.getUserInfo(request, token);
    }
}