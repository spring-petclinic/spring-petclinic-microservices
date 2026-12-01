package org.springframework.samples.petclinic.genai;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;

/**
 * Verifies that genai-service starts as a servlet (WebMVC) application with actuator
 * endpoints exposed on a separate management port.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = {
	"management.server.port=0",
	"spring.cloud.config.enabled=false",
	"eureka.client.enabled=false"
})
class GenAIServiceApplicationTests {

	@Test
	void contextLoadsWithSeparateManagementPort() {
	}

}
