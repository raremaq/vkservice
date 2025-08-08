package com.example.vkservice.controller;

import com.example.vkservice.api.VkControllerApi;
import com.example.vkservice.dto.VkRequest;
import com.example.vkservice.dto.VkResponse;
import com.example.vkservice.service.VkService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(VkController.ROOT_URL)
public class VkController implements VkControllerApi {

    static final String ROOT_URL = "/vk";
    private final VkService vkService;

    public VkController(VkService vkService) {
        this.vkService = vkService;
    }

    @PostMapping
    public ResponseEntity<VkResponse> getUserInfo(String token, VkRequest request) {
        return ResponseEntity.ok(vkService.getUserInfo(request, token));
    }
}