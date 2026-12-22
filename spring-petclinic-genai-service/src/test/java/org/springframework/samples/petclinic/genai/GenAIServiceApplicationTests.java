package org.springframework.samples.petclinic.genai;

import org.junit.jupiter.api.Test;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.cloud.client.loadbalancer.DeferringLoadBalancerInterceptor;
import org.springframework.context.ApplicationContext;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.WebApplicationContext;

import java.util.ArrayList;
import java.util.List;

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

	@Test
	void exposesLoadBalancedRestClientAndKeepsBootRestClientBuilder() {
		RestClient loadBalancedRestClient = context.getBean("loadBalancedRestClient", RestClient.class);
		assertThat(interceptorsOf(loadBalancedRestClient.mutate()))
			.hasAtLeastOneElementOfType(DeferringLoadBalancerInterceptor.class);

		// Boot's auto-configured builder must stay the only one, so unqualified injection points still work,
		// and it must not be load-balanced
		assertThat(interceptorsOf(context.getBean(RestClient.Builder.class)))
			.doesNotHaveAnyElementsOfTypes(DeferringLoadBalancerInterceptor.class);
	}

	@Test
	void configuresSupportedOpenAiChatModelOptions() {
		OpenAiChatModel chatModel = context.getBean(OpenAiChatModel.class);
		OpenAiChatOptions options = (OpenAiChatOptions) chatModel.getDefaultOptions();

		assertThat(options.getModel()).isEqualTo("gpt-6-luna");
		assertThat(options.getReasoningEffort()).isEqualTo("none");
		assertThat(options.getTemperature()).isNull();
	}

	private static List<ClientHttpRequestInterceptor> interceptorsOf(RestClient.Builder builder) {
		List<ClientHttpRequestInterceptor> interceptors = new ArrayList<>();
		builder.requestInterceptors(interceptors::addAll);
		return interceptors;
	}

}
