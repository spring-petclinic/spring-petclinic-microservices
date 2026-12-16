package org.springframework.samples.petclinic.genai;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.samples.petclinic.genai.dto.OwnerDetails;
import org.springframework.samples.petclinic.genai.dto.PetDetails;
import org.springframework.samples.petclinic.genai.dto.PetRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Verifies that {@link AIDataProvider} calls {@code customers-service} by its service
 * name, so that the requests go through the load-balanced {@link RestClient}.
 */
class AIDataProviderTests {

    private MockRestServiceServer server;

    private AIDataProvider aiDataProvider;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        aiDataProvider = new AIDataProvider(mock(VectorStore.class), builder.build());
    }

    @Test
    void getAllOwnersCallsCustomersServiceByName() {
        server.expect(requestTo("http://customers-service/owners"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("""
                [{"id": 1, "firstName": "George", "lastName": "Franklin", "address": "110 W. Liberty St.",
                  "city": "Madison", "telephone": "6085551023", "pets": []}]
                """, MediaType.APPLICATION_JSON));

        List<OwnerDetails> owners = aiDataProvider.getAllOwners();

        assertThat(owners).singleElement()
            .satisfies(owner -> assertThat(owner.lastName()).isEqualTo("Franklin"));
        server.verify();
    }

    @Test
    void addPetToOwnerPostsToTheOwnerPetsEndpoint() {
        server.expect(requestTo("http://customers-service/owners/7/pets"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.name").value("Leo"))
            .andRespond(withSuccess("""
                {"id": 14, "name": "Leo", "birthDate": "2020-09-07", "type": {"name": "cat"}, "visits": []}
                """, MediaType.APPLICATION_JSON));

        PetDetails pet = aiDataProvider.addPetToOwner(7, new PetRequest(null, "Leo", 1));

        assertThat(pet.id()).isEqualTo(14);
        server.verify();
    }

    @Test
    void addOwnerToPetclinicPostsToTheOwnersEndpoint() {
        server.expect(requestTo("http://customers-service/owners"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(jsonPath("$.lastName").value("Davis"))
            .andRespond(withSuccess("""
                {"id": 11, "firstName": "Betty", "lastName": "Davis", "address": "638 Cardinal Ave.",
                 "city": "Sun Prairie", "telephone": "6085551749", "pets": []}
                """, MediaType.APPLICATION_JSON));

        OwnerDetails owner = aiDataProvider.addOwnerToPetclinic(
            new OwnerRequest("Betty", "Davis", "638 Cardinal Ave.", "Sun Prairie", "6085551749"));

        assertThat(owner.id()).isEqualTo(11);
        server.verify();
    }

}
