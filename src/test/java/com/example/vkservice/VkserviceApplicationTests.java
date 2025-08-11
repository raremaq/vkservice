package com.example.vkservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "token.value=test-token"
})

class VkserviceApplicationTests {

	@Test
	void contextLoads() {
	}

}
