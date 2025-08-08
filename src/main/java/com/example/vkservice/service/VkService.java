package com.example.vkservice.service;

import com.example.vkservice.dto.VkRequest;
import com.example.vkservice.dto.VkResponse;
import com.example.vkservice.validator.TokenValidator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.camel.ProducerTemplate;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class VkService {

    private final TokenValidator tokenValidator;
    private final static String CACHE_NAME = "vkUserInfo";
    private static final String VK_SERVICE_TOKEN = "vk_service_token";
    private static final String USER_ID = "user_id";
    private final ProducerTemplate template;
    private final ObjectMapper objectMapper;

    public VkService(ProducerTemplate template,
                     TokenValidator tokenValidator,
                     ObjectMapper objectMapper) {
        this.template = template;
        this.tokenValidator = tokenValidator;
        this.objectMapper = objectMapper;
    }


    @Cacheable(
            value = CACHE_NAME,
            key = "#request.userId.toString() + ':' + #request.groupId.toString()",
            unless = "#result == null"
    )

    public VkResponse getUserInfo(VkRequest request, String token) {
        // валидировать токен + если ошибка бросить invalid token
        if (!tokenValidator.isValidToken(token)) {
            throw new RuntimeException("Invalid token");
        }
        Map<String, Object> headersBase = new HashMap<>();
        headersBase.put(VK_SERVICE_TOKEN, token);
        headersBase.put(USER_ID, request.getUserId());

        // 1) users.get
        String usersRaw = template.requestBodyAndHeaders(
                "direct:vk-users-get", null, headersBase, String.class);

        JsonNode usersJson = parseJson(usersRaw);
        failIfVkError(usersJson);

        JsonNode responseArr = usersJson.get("response");
        if (responseArr == null || !responseArr.isArray() || responseArr.isEmpty()) {
            throw new RuntimeException("VK users.get: пустой ответ");
        }

        JsonNode user = responseArr.get(0);
        String firstName = asTextSafe(user, "first_name");
        String lastName = asTextSafe(user, "last_name");

        // 2) groups.isMember
        Map<String, Object> headersGroup = new HashMap<>(headersBase);
        headersGroup.put("group_id", request.getGroupId());

        String memberRaw = template.requestBodyAndHeaders(
                "direct:vk-groups-isMember", null, headersGroup, String.class);

        JsonNode memberJson = parseJson(memberRaw);

        // Если VK вернул ошибку, обрабатываем отдельно код 203 (нет доступа к членам группы)
        if (hasVkError(memberJson)) {
            int code = getVkErrorCode(memberJson);
            String msg = getVkErrorMsg(memberJson);
            if (code == 203) {
                log.warn("VK groups.isMember: access denied (code 203) for group {} and user {}. " +
                                "Возвращаем member=false. Сообщение VK: {}",
                        request.getGroupId(), request.getUserId(), msg);

                return getVkResponse(firstName,lastName, false);
            } else {
                // прочие ошибки VK считаем критичными
                failIfVkError(memberJson);
            }
        }

        boolean isMember = extractMemberFlag(memberJson.get("response"));

        return getVkResponse(firstName, lastName, isMember);
    }


    private static VkResponse getVkResponse(String firstName, String lastName, boolean isMember) {
        return VkResponse.builder()
                .firstName(firstName)
                .lastName(lastName)
                .middleName(null)
                .member(false)
                .build();
    }

    private JsonNode parseJson(String raw) {
        try {
            return objectMapper.readTree(raw);
        } catch (Exception e) {
            log.error("Ошибка парсинга JSON: {}", raw, e);
            throw new RuntimeException("Неверный JSON от VK", e);
        }
    }

    private boolean hasVkError(JsonNode root) {
        return root != null && root.has("error");
    }

    private int getVkErrorCode(JsonNode root) {
        if (root == null || !root.has("error")) return -1;
        JsonNode err = root.get("error");
        return err.has("error_code") ? err.get("error_code").asInt() : -1;
    }

    private String getVkErrorMsg(JsonNode root) {
        if (root == null || !root.has("error")) return "Unknown VK error";
        JsonNode err = root.get("error");
        return err.has("error_msg") ? err.get("error_msg").asText() : "Unknown VK error";
    }

    private void failIfVkError(JsonNode root) {
        if (root != null && root.has("error")) {
            JsonNode err = root.get("error");
            int code = err.has("error_code") ? err.get("error_code").asInt() : -1;
            String message = err.has("error_msg") ? err.get("error_msg").asText() : "Unknown VK error";
            throw new RuntimeException("VK error [" + code + "]: " + message);
        }
    }

    private String asTextSafe(JsonNode node, String field) {
        return node != null && node.has(field) && !node.get(field).isNull()
                ? node.get(field).asText()
                : null;
    }

    // Поддержка двух форматов ответа groups.isMember:
    //  - число 0/1
    //  - объект { "member": 0/1, ... }
    private boolean extractMemberFlag(JsonNode resp) {
        if (resp == null) return false;
        if (resp.isInt()) {
            return resp.asInt(0) == 1;
        }
        if (resp.isObject() && resp.has("member")) {
            return resp.get("member").asInt(0) == 1;
        }
        return false;
    }
}