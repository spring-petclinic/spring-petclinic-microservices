package org.springframework.samples.petclinic.genai;

import java.io.IOException;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.Resource;
import org.springframework.samples.petclinic.genai.dto.Vet;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * Verifies that {@link VectorStoreController} writes the vets with the {@link JsonMapper}
 * it is given, so that the settings of the application apply.
 */
class VectorStoreControllerTests {

    @Test
    void convertListToJsonResourceUsesTheInjectedJsonMapper() throws IOException {
        JsonMapper indenting = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();
        VectorStoreController controller = new VectorStoreController(mock(VectorStore.class),
            RestClient.builder().build(), indenting);
        List<Vet> vets = List.of(new Vet(1, "James", "Carter", null));

        Resource resource = controller.convertListToJsonResource(vets);

        assertThat(resource.getContentAsByteArray()).isEqualTo(indenting.writeValueAsBytes(vets));
    }

}
