package org.springframework.samples.petclinic.customers;

import de.codecentric.boot.admin.client.registration.ApplicationRegistrator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("kubernetes")
@SpringBootTest(properties = {
    "spring.boot.admin.client.url=http://admin-server:9090",
    "spring.boot.admin.client.auto-registration=false"
})
class KubernetesProfileTests {

    @Autowired
    private Environment environment;

    @Autowired
    private ApplicationContext context;

    @Test
    void kubernetesProfileConfiguresSbaClientAndDisablesSpringCloud() {
        assertThat(environment.getProperty("spring.cloud.config.enabled", Boolean.class)).isFalse();
        assertThat(environment.getProperty("eureka.client.enabled", Boolean.class)).isFalse();
        assertThat(environment.getProperty("spring.boot.admin.client.enabled", Boolean.class)).isTrue();
        assertThat(environment.getProperty("spring.boot.admin.client.auto-deregistration", Boolean.class)).isTrue();
        assertThat(context.getBeanProvider(ApplicationRegistrator.class).getIfAvailable()).isNotNull();
    }

}
