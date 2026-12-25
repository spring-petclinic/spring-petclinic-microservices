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
package org.springframework.samples.petclinic.customers.application;

import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import org.springframework.samples.petclinic.customers.model.Pet;
import org.springframework.samples.petclinic.customers.model.PetType;

import java.time.LocalDate;

/**
 * @author mszarlinski@bravurasolutions.com on 2016-12-05.
 */
public record PetRequest(
    @PastOrPresent LocalDate birthDate,
    @Size(min = 1) String name,
    int typeId
) {
    void applyTo(Pet pet, PetType type) {
        pet.setName(name);
        pet.setBirthDate(birthDate);
        pet.setType(type);
    }
}
