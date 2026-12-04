package org.springframework.samples.petclinic.api;

import de.codecentric.boot.admin.client.registration.ApplicationRegistrator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest
class ApiGatewayApplicationTests {

	@Autowired
	private ApplicationContext context;

	@Test
	void contextLoadsWithSbaClientDisabledByDefault() {
		assertThat(context.getBeanProvider(ApplicationRegistrator.class).getIfAvailable()).isNull();
	}

}
