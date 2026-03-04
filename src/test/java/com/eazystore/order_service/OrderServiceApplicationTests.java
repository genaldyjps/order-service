package com.eazystore.order_service;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@Disabled("PostgreSQL not available in test environment")
class OrderServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}
