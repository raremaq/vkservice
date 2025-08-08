package com.example.vkservice.api;

import com.example.vkservice.dto.VkRequest;
import com.example.vkservice.dto.VkResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import javax.validation.Valid;

@Tag(name = "VK API", description = "Методы для работы с VK API")
public interface VkControllerApi {

    @Operation(
            summary = "Получить информацию о пользователе VK",
            description = "Возвращает ФИО пользователя и статус членства в группе"
    )
    @ApiResponse(
            responseCode = "200",
            description = "Успешный ответ",
            content = @Content(schema = @Schema(implementation = VkResponse.class))
    )
    public ResponseEntity<VkResponse> getUserInfo(
            @Parameter(description = "Сервисный ключ приложения VK", required = true)
            @RequestHeader("vk_service_token") String token,

            @Parameter(description = "Данные запроса", required = true)
            @Valid @RequestBody VkRequest request
    );
}
