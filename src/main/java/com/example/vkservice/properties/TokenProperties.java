package com.example.vkservice.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import javax.validation.constraints.NotBlank;

@Validated
@ConfigurationProperties(prefix = "token")
public class TokenProperties {

    @NotBlank
    public String value;

}
