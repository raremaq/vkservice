package com.example.vkservice.service.cache;

import com.example.vkservice.dto.VkRequest;
import com.example.vkservice.dto.VkResponse;
import com.example.vkservice.service.VkParsingService;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.camel.ProducerTemplate;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class VkServiceCache {
    private static final String CACHE_NAME = "vkUserInfo";
    private static final String VK_SERVICE_TOKEN = "vk_service_token";
    private static final String USER_ID = "user_id";
    private static final String GROUP_ID = "group_id";

    private final ProducerTemplate template;
    private final VkParsingService parsingService;

    @Cacheable(
            value = CACHE_NAME,
            key = "#request.userId.toString() + ':' + #request.groupId.toString()",
            unless = "#result == null"
    )
    public VkResponse getUserInfo(VkRequest request, String token) {
        Map<String, Object> headersBase = Map.of(
                VK_SERVICE_TOKEN, token,
                USER_ID, request.getUserId()
        );

        // 1) users.get
        String usersRaw = template.requestBodyAndHeaders(
                "direct:vk-users-get", null, headersBase, String.class);

        JsonNode usersJson = parsingService.parseJson(usersRaw);
        parsingService.failIfVkError(usersJson);

        JsonNode responseArr = usersJson.get("response");
        if (responseArr == null || !responseArr.isArray() || responseArr.isEmpty()) {
            throw new RuntimeException("VK users.get: пустой ответ");
        }

        JsonNode user = responseArr.get(0);
        String firstName = parsingService.asTextSafe(user, VkParsingService.FIRST_NAME);
        String lastName = parsingService.asTextSafe(user, VkParsingService.LAST_NAME);

        // 2) groups.isMember
        Map<String, Object> headersGroup = new HashMap<>(headersBase);
        headersGroup.put(GROUP_ID, request.getGroupId());

        String memberRaw = template.requestBodyAndHeaders(
                "direct:vk-groups-isMember", null, headersGroup, String.class);

        JsonNode memberJson = parsingService.parseJson(memberRaw);

        if (parsingService.hasVkError(memberJson)) {
            int code = parsingService.getVkErrorCode(memberJson);
            String msg = parsingService.getVkErrorMsg(memberJson);
            if (code == 203) {
                log.warn("VK groups.isMember: access denied (code 203) for group {} and user {}. Сообщение VK: {}",
                        request.getGroupId(), request.getUserId(), msg);

                return parsingService.buildVkResponse(firstName, lastName, false);
            } else {
                parsingService.failIfVkError(memberJson);
            }
        }

        boolean isMember = parsingService.extractMemberFlag(memberJson.get("response"));
        return parsingService.buildVkResponse(firstName, lastName, isMember);
    }
}
