package org.springframework.samples.petclinic.customers.application;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.jpa.support.OpenEntityManagerInViewInterceptor;
import org.springframework.samples.petclinic.customers.model.Owner;
import org.springframework.samples.petclinic.customers.model.OwnerRepository;
import org.springframework.samples.petclinic.customers.model.Pet;
import org.springframework.samples.petclinic.customers.model.PetRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CustomerTransactionsTest {

    private static final PetRequest PET = new PetRequest(LocalDate.of(2020, 1, 1), "Milo", 2);
    private static final String FAILURE = "Failure after flush";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    RegisterPet registerPet;

    @Autowired
    UpdatePet updatePet;

    @Autowired
    UpdateOwner updateOwner;

    @MockitoSpyBean
    PetRepository pets;

    @MockitoSpyBean
    OwnerRepository owners;

    // No test transaction: observe the database after the application transaction has ended.
    @Test
    void rollsBackPetRegistration() {
        String sql = "select count(*) from pets where owner_id = 2 and name = 'Milo'";
        failAfterFlush(pets, Pet.class, () -> assertThat(jdbc.queryForObject(sql, Integer.class)).isOne());

        assertThatThrownBy(() -> registerPet.execute(2, PET))
            .isInstanceOf(IllegalStateException.class).hasMessage(FAILURE);

        assertThat(jdbc.queryForObject(sql, Integer.class)).isZero();
    }

    @Test
    void rollsBackPetUpdate() {
        String sql = "select name from pets where id = 2";
        failAfterFlush(pets, Pet.class, () -> assertThat(jdbc.queryForObject(sql, String.class)).isEqualTo("Milo"));

        assertThatThrownBy(() -> updatePet.execute(2, PET))
            .isInstanceOf(IllegalStateException.class).hasMessage(FAILURE);

        assertThat(jdbc.queryForObject(sql, String.class)).isEqualTo("Basil");
    }

    @Test
    void rollsBackOwnerUpdate() {
        String sql = "select city from owners where id = 2";
        failAfterFlush(owners, Owner.class, () -> assertThat(jdbc.queryForObject(sql, String.class)).isEqualTo("Madison"));
        OwnerRequest request = new OwnerRequest("Betty", "Davis", "638 Cardinal Ave.", "Madison", "6085551749");

        assertThatThrownBy(() -> updateOwner.execute(2, request))
            .isInstanceOf(IllegalStateException.class).hasMessage(FAILURE);

        assertThat(jdbc.queryForObject(sql, String.class)).isEqualTo("Sun Prairie");
    }

    private static <T> void failAfterFlush(JpaRepository<T, Integer> repository, Class<T> type, Runnable checkWrite) {
        doAnswer(invocation -> {
            T entity = invocation.getArgument(0);
            // Force the SQL to run before the exception, even for updates deferred by JPA.
            repository.saveAndFlush(entity);
            checkWrite.run();
            throw new IllegalStateException(FAILURE);
        }).when(repository).save(any(type));
    }

    @Test
    void openInViewIsDisabled(@Autowired ApplicationContext context) {
        assertThat(context.getBeansOfType(OpenEntityManagerInViewInterceptor.class)).isEmpty();
    }

    @Test
    @Sql(scripts = {"/db/hsqldb/schema.sql", "/db/hsqldb/data.sql"},
        executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    void commitsChangesAndSerializesPetsAndTypesWithoutOpenInView() throws Exception {
        mvc.perform(post("/owners/2/pets").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Milo","typeId":2,"birthDate":"2020-01-01"}
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.type.name").value("dog"));

        mvc.perform(put("/owners/2/pets/2").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Basil II","typeId":1,"birthDate":"2021-02-03"}
                    """))
            .andExpect(status().isNoContent());

        mvc.perform(put("/owners/2").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"firstName":"Betty","lastName":"Davis","address":"638 Cardinal Ave.",
                     "city":"Madison","telephone":"6085551749"}
                    """))
            .andExpect(status().isNoContent());

        mvc.perform(get("/owners/2"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.city").value("Madison"))
            .andExpect(jsonPath("$.pets[0].name").value("Basil II"))
            .andExpect(jsonPath("$.pets[0].type.name").value("cat"))
            .andExpect(jsonPath("$.pets[1].name").value("Milo"))
            .andExpect(jsonPath("$.pets[1].type.name").value("dog"));

        mvc.perform(get("/owners/2/pets/2"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.owner").value("Betty Davis"))
            .andExpect(jsonPath("$.birthDate").value("2021-02-03"));
    }
}
