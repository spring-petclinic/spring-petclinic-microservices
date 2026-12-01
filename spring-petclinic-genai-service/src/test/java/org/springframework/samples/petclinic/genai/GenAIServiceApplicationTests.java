package org.springframework.samples.petclinic.genai;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.ApplicationContext;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;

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

	@Autowired
	private ApplicationContext context;

	@Value("${local.server.port}")
	private int serverPort;

	@Value("${local.management.port}")
	private int managementPort;

	@Test
	void contextLoadsWithSeparateManagementPort() {
		assertThat(context).isInstanceOf(WebApplicationContext.class);
		assertThat(managementPort).isPositive().isNotEqualTo(serverPort);
	}

}
