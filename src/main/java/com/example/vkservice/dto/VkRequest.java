package com.example.vkservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class VkRequest {

    @NotNull(message = "ID пользователя не может быть пустым")
    @Positive(message = "ID пользователя не может быть отрицательным")
    @JsonProperty("user_id")
    private Long userId;

    @NotNull(message = " Group ID пользователя не может быть пустым")
    @Positive(message = "Group ID пользователя не может быть отрицательным")
    @JsonProperty("group_id")
    private Long groupId;
}
