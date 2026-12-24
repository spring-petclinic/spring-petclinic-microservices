package org.springframework.samples.petclinic.genai;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.session.DefaultSessionService;
import org.springframework.ai.session.InMemorySessionRepository;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.cloud.client.loadbalancer.DeferringLoadBalancerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * A Configuration class for beans used by the Chat Client.
 *
 * @author Oded Shopen
 */
@Configuration
public class AIBeanConfiguration {

	@Bean
	VectorStore vectorStore(EmbeddingModel embeddingModel) {
		return SimpleVectorStore.builder(embeddingModel).build();
	}

    /**
     * Keeps the chatbot conversations in memory: they are lost on restart and are not
     * shared between several instances of the service.
     */
    @Bean
    SessionService sessionService() {
        return DefaultSessionService.builder()
            .sessionRepository(InMemorySessionRepository.builder().build())
            .build();
    }

    /**
     * {@link RestClient} used to call the other Petclinic services through the load
     * balancer (e.g. {@code http://customers-service/}).
     * <p>
     * It is built from Spring Boot's auto-configured {@link RestClient.Builder} so that
     * observations, trace propagation and message converters are kept. Only this
     * client goes through the load balancer: Boot's default {@link RestClient.Builder}
     * is left untouched for the other components that inject it.
     */
    @Bean
    RestClient loadBalancedRestClient(RestClient.Builder restClientBuilder,
            DeferringLoadBalancerInterceptor loadBalancerInterceptor) {
        return restClientBuilder.requestInterceptor(loadBalancerInterceptor).build();
    }
}
