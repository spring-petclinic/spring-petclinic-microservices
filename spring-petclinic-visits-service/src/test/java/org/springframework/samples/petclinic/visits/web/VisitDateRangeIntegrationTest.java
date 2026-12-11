package org.springframework.samples.petclinic.visits.web;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.samples.petclinic.visits.model.Visit;
import org.springframework.samples.petclinic.visits.model.VisitRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class VisitDateRangeIntegrationTest {

    private static final int PET_ID = 100;

    @Autowired
    MockMvc mvc;

    @Autowired
    VisitRepository visitRepository;

    @BeforeEach
    void createVisits() {
        save("2026-01-10", "jan-10");
        save("2026-01-15", "jan-15");
        save("2026-01-20", "jan-20");
        save(PET_ID + 1, "2026-01-15", "other-pet");
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource(delimiter = '|', textBlock = """
        ''                               | jan-10,jan-15,jan-20
        from=2026-01-10&to=2026-01-20    | jan-10,jan-15,jan-20
        from=2026-01-11&to=2026-01-19    | jan-15
        from=2026-01-15&to=2026-01-15    | jan-15
        from=2026-01-21&to=2026-01-30    | ''
        from=2026-01-15                  | jan-15,jan-20
        from=2026-01-16                  | jan-20
        to=2026-01-15                    | jan-10,jan-15
        to=2026-01-14                    | jan-10
        """)
    void returnsOnlyVisitsWithinTheGivenDates(String query, String expected) throws Exception {
        String[] descriptions = expected.isEmpty() ? new String[0] : expected.split(",");

        mvc.perform(get("/owners/1/pets/{petId}/visits?" + query, PET_ID))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].description", containsInAnyOrder((Object[]) descriptions)));
    }

    private void save(String date, String description) {
        save(PET_ID, date, description);
    }

    private void save(int petId, String date, String description) {
        visitRepository.save(Visit.VisitBuilder.aVisit()
            .petId(petId)
            .date(Date.from(LocalDate.parse(date).atStartOfDay(ZoneId.systemDefault()).toInstant()))
            .description(description)
            .build());
    }
}
