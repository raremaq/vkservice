package com.example.vkservice;

import com.example.vkservice.properties.TokenProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@EnableConfigurationProperties({TokenProperties.class})
@SpringBootApplication
public class VkserviceApplication {

    public static void main(String[] args) {
        SpringApplication.run(VkserviceApplication.class, args);
    }

}
