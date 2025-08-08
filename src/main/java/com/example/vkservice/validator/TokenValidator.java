package com.example.vkservice.validator;

import com.example.vkservice.properties.TokenProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TokenValidator {

    private final TokenProperties tokenProperties;

    public boolean isValidToken(String token) {
        return token != null && token.equals(tokenProperties.value);
    }


}
