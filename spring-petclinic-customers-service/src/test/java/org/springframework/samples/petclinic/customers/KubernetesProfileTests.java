package org.springframework.samples.petclinic.customers;

import de.codecentric.boot.admin.client.registration.Application;
import de.codecentric.boot.admin.client.registration.ApplicationFactory;
import de.codecentric.boot.admin.client.registration.ApplicationRegistrator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;

import java.net.InetAddress;
import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("kubernetes")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.boot.admin.client.url=http://admin-server:9090",
    "spring.boot.admin.client.auto-registration=false"
})
class KubernetesProfileTests {

    @Autowired
    private Environment environment;

    @Autowired
    private ApplicationContext context;

    @Autowired
    private ApplicationFactory applicationFactory;

    @Test
    void kubernetesProfileConfiguresSbaClientAndDisablesSpringCloud() {
        assertThat(environment.getProperty("spring.cloud.config.enabled", Boolean.class)).isFalse();
        assertThat(environment.getProperty("eureka.client.enabled", Boolean.class)).isFalse();
        assertThat(environment.getProperty("spring.boot.admin.client.enabled", Boolean.class)).isTrue();
        assertThat(environment.getProperty("spring.boot.admin.client.auto-deregistration", Boolean.class)).isTrue();
        assertThat(context.getBeanProvider(ApplicationRegistrator.class).getIfAvailable()).isNotNull();
    }

    @Test
    void kubernetesProfileRegistersTheIpAddressInSba() throws Exception {
        // The host name of a pod cannot be resolved by admin-server, its IP can
        Application application = applicationFactory.createApplication();
        String ip = InetAddress.getLocalHost().getHostAddress();
        assertThat(URI.create(application.getServiceUrl()).getHost()).isEqualTo(ip);
        assertThat(URI.create(application.getManagementUrl()).getHost()).isEqualTo(ip);
        assertThat(URI.create(application.getHealthUrl()).getHost()).isEqualTo(ip);
    }

}
