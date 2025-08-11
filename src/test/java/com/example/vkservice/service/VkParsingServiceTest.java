package com.example.vkservice.service;

import com.example.vkservice.dto.VkResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class VkParsingServiceTest {

    private VkParsingService parsingService;
    private ObjectMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new ObjectMapper();
        parsingService = new VkParsingService(mapper);
    }

    @Test
    void parseJson_valid() {
        String raw = "{\"response\":[{\"first_name\":\"Ivan\"}]}";
        JsonNode node = parsingService.parseJson(raw);
        assertThat(node.has("response")).isTrue();
    }

    @Test
    void parseJson_invalid_throws() {
        assertThatThrownBy(() -> parsingService.parseJson("{not-json"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Неверный JSON");
    }

    @Test
    void hasVkError_true_whenErrorField() throws Exception {
        JsonNode node = mapper.readTree("{\"error\":{\"error_code\":5,\"error_msg\":\"Auth failed\"}}");
        assertThat(parsingService.hasVkError(node)).isTrue();
        assertThat(parsingService.getVkErrorCode(node)).isEqualTo(5);
        assertThat(parsingService.getVkErrorMsg(node)).contains("Auth failed");
    }

    @Test
    void failIfVkError_throws() throws Exception {
        JsonNode node = mapper.readTree("{\"error\":{\"error_code\":100,\"error_msg\":\"Param error\"}}");
        assertThatThrownBy(() -> parsingService.failIfVkError(node))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("VK error [100]");
    }


    @Test
    void asTextSafe_returnsValueOrNull() throws Exception {
        JsonNode user = mapper.readTree("{\"first_name\":\"Ivan\",\"last_name\":null}");
        assertThat(parsingService.asTextSafe(user, VkParsingService.FIRST_NAME)).isEqualTo("Ivan");
        assertThat(parsingService.asTextSafe(user, VkParsingService.LAST_NAME)).isNull();
        assertThat(parsingService.asTextSafe(user, "middle_name")).isNull();
    }

    @Test
    void extractMemberFlag_supportsIntAndObject() throws Exception {
        JsonNode respInt = mapper.readTree("{\"response\":1}").get("response");
        JsonNode respObjTrue = mapper.readTree("{\"response\":{\"member\":1}}").get("response");
        JsonNode respObjFalse = mapper.readTree("{\"response\":{\"member\":0}}").get("response");

        assertThat(parsingService.extractMemberFlag(respInt)).isTrue();
        assertThat(parsingService.extractMemberFlag(respObjTrue)).isTrue();
        assertThat(parsingService.extractMemberFlag(respObjFalse)).isFalse();
        assertThat(parsingService.extractMemberFlag(null)).isFalse();
    }

    @Test
    void buildVkResponse_buildsCorrectDto() {
        VkResponse resp = parsingService.buildVkResponse("Ivan", "Ivanov", true);
        assertThat(resp.getFirstName()).isEqualTo("Ivan");
        assertThat(resp.getLastName()).isEqualTo("Ivanov");
        assertThat(resp.isMember()).isTrue();
    }
}