package com.example.vkservice.service.cache;

import com.example.vkservice.dto.VkRequest;
import com.example.vkservice.dto.VkResponse;
import com.example.vkservice.service.VkParsingService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.camel.ProducerTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class VkServiceCacheTest {

    private ProducerTemplate template;
    private VkParsingService parsingService;
    private VkServiceCache cacheService;

    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        template = mock(ProducerTemplate.class);
        parsingService = mock(VkParsingService.class);
        cacheService = new VkServiceCache(template, parsingService);
    }

    @Test
    void getUserInfo_success_member_true() throws Exception {
        when(template.requestBodyAndHeaders(eq("direct:vk-users-get"), isNull(), anyMap(), eq(String.class)))
                .thenReturn("{users_raw}");
        when(template.requestBodyAndHeaders(eq("direct:vk-groups-isMember"), isNull(), anyMap(), eq(String.class)))
                .thenReturn("{member_raw}");

        JsonNode usersJson = mapper.readTree("{\"response\":[{\"id\":1,\"first_name\":\"Ivan\",\"last_name\":\"Ivanov\"}]}");
        when(parsingService.parseJson("{users_raw}")).thenReturn(usersJson);
        doNothing().when(parsingService).failIfVkError(usersJson);
        when(parsingService.asTextSafe(any(JsonNode.class), eq(VkParsingService.FIRST_NAME))).thenReturn("Ivan");
        when(parsingService.asTextSafe(any(JsonNode.class), eq(VkParsingService.LAST_NAME))).thenReturn("Ivanov");

        JsonNode memberJson = mapper.readTree("{\"response\":1}");
        when(parsingService.parseJson("{member_raw}")).thenReturn(memberJson);
        when(parsingService.hasVkError(memberJson)).thenReturn(false);
        when(parsingService.extractMemberFlag(any())).thenReturn(true);

        VkResponse expected = VkResponse.builder()
                .firstName("Ivan")
                .lastName("Ivanov")
                .member(true)
                .build();
        when(parsingService.buildVkResponse("Ivan", "Ivanov", true)).thenReturn(expected);

        VkResponse actual = cacheService.getUserInfo(new VkRequest(10L, 20L), "token");
        assertThat(actual).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void getUserInfo_groupAccessDenied203_returnsMemberFalse() throws Exception {
        when(template.requestBodyAndHeaders(eq("direct:vk-users-get"), isNull(), anyMap(), eq(String.class)))
                .thenReturn("{users_raw}");
        when(template.requestBodyAndHeaders(eq("direct:vk-groups-isMember"), isNull(), anyMap(), eq(String.class)))
                .thenReturn("{member_raw}");

        JsonNode usersJson = mapper.readTree("{\"response\":[{\"id\":1,\"first_name\":\"Ivan\",\"last_name\":\"Ivanov\"}]}");
        when(parsingService.parseJson("{users_raw}")).thenReturn(usersJson);
        doNothing().when(parsingService).failIfVkError(usersJson);
        when(parsingService.asTextSafe(any(JsonNode.class), eq(VkParsingService.FIRST_NAME))).thenReturn("Ivan");
        when(parsingService.asTextSafe(any(JsonNode.class), eq(VkParsingService.LAST_NAME))).thenReturn("Ivanov");

        JsonNode memberJson = mapper.readTree("{\"error\":{\"error_code\":203,\"error_msg\":\"Access denied\"}}");
        when(parsingService.parseJson("{member_raw}")).thenReturn(memberJson);
        when(parsingService.hasVkError(memberJson)).thenReturn(true);
        when(parsingService.getVkErrorCode(memberJson)).thenReturn(203);
        when(parsingService.getVkErrorMsg(memberJson)).thenReturn("Access denied");

        VkResponse expected = VkResponse.builder()
                .firstName("Ivan")
                .lastName("Ivanov")
                .member(false)
                .build();
        when(parsingService.buildVkResponse("Ivan", "Ivanov", false)).thenReturn(expected);

        VkResponse actual = cacheService.getUserInfo(new VkRequest(10L, 20L), "token");
        assertThat(actual).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void getUserInfo_usersGetError_throwsRuntime() throws Exception {
        when(template.requestBodyAndHeaders(eq("direct:vk-users-get"), isNull(), anyMap(), eq(String.class)))
                .thenReturn("{users_raw}");

        JsonNode usersError = mapper.readTree("{\"error\":{\"error_code\":5,\"error_msg\":\"Auth failed\"}}");
        when(parsingService.parseJson("{users_raw}")).thenReturn(usersError);
        doThrow(new RuntimeException("VK error [5]: Auth failed"))
                .when(parsingService).failIfVkError(usersError);

        assertThatThrownBy(() -> cacheService.getUserInfo(new VkRequest(10L, 20L), "token"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("VK error [5]");
    }

    @Test
    void getUserInfo_emptyUsersArray_throwsRuntime() throws Exception {
        when(template.requestBodyAndHeaders(eq("direct:vk-users-get"), isNull(), anyMap(), eq(String.class)))
                .thenReturn("{users_raw}");

        JsonNode usersEmpty = mapper.readTree("{\"response\":[]}");
        when(parsingService.parseJson("{users_raw}")).thenReturn(usersEmpty);
        doNothing().when(parsingService).failIfVkError(usersEmpty);

        assertThatThrownBy(() -> cacheService.getUserInfo(new VkRequest(10L, 20L), "token"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("пустой ответ");
    }
}