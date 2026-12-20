/*
 * Copyright 2002-2021 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.samples.petclinic.vets.model;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles({"test", "production"})
class VetRepositoryCacheTest {

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private VetRepository vetRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    @AfterEach
    void clearVetsCache() {
        cacheManager.getCache("vets").clear();
    }

    @Test
    void shouldCacheVetRepositoryFindAllResults() {
        List<Vet> firstResult = vetRepository.findAll();
        Vet firstVet = firstResult.stream()
            .filter(vet -> vet.getId() != null)
            .findFirst()
            .orElseThrow();
        String originalLastName = firstVet.getLastName();

        try {
            jdbcTemplate.update("update vets set last_name = ? where id = ?", "CacheMiss", firstVet.getId());

            List<Vet> secondResult = vetRepository.findAll();

            assertThat(secondResult)
                .filteredOn(vet -> vet.getId().equals(firstVet.getId()))
                .singleElement()
                .extracting(Vet::getLastName)
                .isEqualTo(originalLastName);
        }
        finally {
            jdbcTemplate.update("update vets set last_name = ? where id = ?", originalLastName, firstVet.getId());
        }
    }
}
