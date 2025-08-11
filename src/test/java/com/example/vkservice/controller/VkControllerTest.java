package com.example.vkservice.controller;

import com.example.vkservice.dto.VkRequest;
import com.example.vkservice.dto.VkResponse;
import com.example.vkservice.exception.GlobalExceptionHandler;
import com.example.vkservice.service.VkService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = VkController.class)
@AutoConfigureMockMvc(addFilters = false) // отключаем Security/CSRF в тестах контроллера
@Import(GlobalExceptionHandler.class)     // подключаем обработчик ошибок
class VkControllerTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper objectMapper;

    @MockBean
    VkService vkService;

    @Test
    void shouldReturn200_onSuccess() throws Exception {
        VkResponse resp = VkResponse.builder()
                .firstName("Ivan")
                .lastName("Ivanov")
                .middleName(null)
                .member(true)
                .build();

        Mockito.when(vkService.getUserInfo(any(VkRequest.class), anyString()))
                .thenReturn(resp);

        VkRequest req = new VkRequest(123L, 456L);

        mvc.perform(post("/vk")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("vk_service_token", "test-token")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.first_name", is("Ivan")))
                .andExpect(jsonPath("$.last_name", is("Ivanov")))
                .andExpect(jsonPath("$.member", is(true)));
    }

    @Test
    void shouldReturn400_onValidationError() throws Exception {
        // нарушаем @Positive
        VkRequest invalid = new VkRequest(0L, 0L);

        mvc.perform(post("/vk")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("vk_service_token", "test-token")
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.error", is("Bad Request")))
                .andExpect(jsonPath("$.message", containsString("не может быть")));
    }

    @Test
    void shouldReturn400_whenHeaderMissing() throws Exception {
        VkRequest req = new VkRequest(123L, 456L);

        mvc.perform(post("/vk")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message", containsString("vk_service_token")));
    }

    @Test
    void shouldReturn502_whenServiceThrows() throws Exception {
        Mockito.when(vkService.getUserInfo(any(VkRequest.class), anyString()))
                .thenThrow(new RuntimeException("VK error [5]: User authorization failed"));

        VkRequest req = new VkRequest(123L, 456L);

        mvc.perform(post("/vk")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("vk_service_token", "test-token")
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status", is(502)))
                .andExpect(jsonPath("$.message", containsString("VK error [5]")));
    }
}