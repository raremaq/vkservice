package com.example.vkservice.service;

import com.example.vkservice.dto.VkResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class VkParsingService {

    public static final String FIRST_NAME = "first_name";
    public static final String LAST_NAME = "last_name";
    public static final String MEMBER = "member";

    private final ObjectMapper objectMapper;

    public JsonNode parseJson(String raw) {
        try {
            return objectMapper.readTree(raw);
        } catch (Exception e) {
            log.error("Ошибка парсинга JSON: {}", raw, e);
            throw new RuntimeException("Неверный JSON от VK", e);
        }
    }

    public void failIfVkError(JsonNode root) {
        if (root != null && root.has("error")) {
            JsonNode err = root.get("error");
            int code = err.has("error_code") ? err.get("error_code").asInt() : -1;
            String message = err.has("error_msg") ? err.get("error_msg").asText() : "Unknown VK error";
            throw new RuntimeException("VK error [" + code + "]: " + message);
        }
    }

    public boolean hasVkError(JsonNode root) {
        return root != null && root.has("error");
    }

    public int getVkErrorCode(JsonNode root) {
        if (root == null || !root.has("error")) return -1;
        JsonNode err = root.get("error");
        return err.has("error_code") ? err.get("error_code").asInt() : -1;
    }

    public String getVkErrorMsg(JsonNode root) {
        if (root == null || !root.has("error")) return "Unknown VK error";
        JsonNode err = root.get("error");
        return err.has("error_msg") ? err.get("error_msg").asText() : "Unknown VK error";
    }

    public String asTextSafe(JsonNode node, String field) {
        return node != null && node.has(field) && !node.get(field).isNull()
                ? node.get(field).asText()
                : null;
    }

    public boolean extractMemberFlag(JsonNode resp) {
        if (resp == null) return false;
        if (resp.isInt()) {
            return resp.asInt(0) == 1;
        }
        if (resp.isObject() && resp.has(MEMBER)) {
            return resp.get(MEMBER).asInt(0) == 1;
        }
        return false;
    }

    public VkResponse buildVkResponse(String firstName, String lastName, boolean isMember) {
        return VkResponse.builder()
                .firstName(firstName)
                .lastName(lastName)
                .middleName(null)
                .member(isMember)
                .build();
    }
}
