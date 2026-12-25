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
package org.springframework.samples.petclinic.customers.web;

import io.micrometer.core.annotation.Timed;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.samples.petclinic.customers.application.PetRequest;
import org.springframework.samples.petclinic.customers.application.RegisterPet;
import org.springframework.samples.petclinic.customers.application.ResourceNotFoundException;
import org.springframework.samples.petclinic.customers.application.UpdatePet;
import org.springframework.samples.petclinic.customers.model.Pet;
import org.springframework.samples.petclinic.customers.model.PetRepository;
import org.springframework.samples.petclinic.customers.model.PetType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @author Juergen Hoeller
 * @author Ken Krebs
 * @author Arjen Poutsma
 * @author Maciej Szarlinski
 * @author Ramazan Sakin
 */
@RestController
@Timed("petclinic.pet")
class PetResource {

    private final PetRepository petRepository;
    private final RegisterPet registerPet;
    private final UpdatePet updatePet;

    PetResource(PetRepository petRepository, RegisterPet registerPet, UpdatePet updatePet) {
        this.petRepository = petRepository;
        this.registerPet = registerPet;
        this.updatePet = updatePet;
    }

    @GetMapping("/petTypes")
    public List<PetType> getPetTypes() {
        return petRepository.findPetTypes();
    }

    @PostMapping("/owners/{ownerId}/pets")
    @ResponseStatus(HttpStatus.CREATED)
    public Pet processCreationForm(
        @RequestBody @Valid PetRequest petRequest,
        @PathVariable("ownerId") @Min(1) int ownerId) {

        return registerPet.execute(ownerId, petRequest);
    }

    @PutMapping("/owners/*/pets/{petId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void processUpdateForm(@Valid @RequestBody PetRequest petRequest,
                                  @PathVariable("petId") @Min(1) int petId) {
        updatePet.execute(petId, petRequest);
    }

    @GetMapping("owners/*/pets/{petId}")
    public PetDetails findPet(@PathVariable("petId") int petId) {
        Pet pet = petRepository.findById(petId)
            .orElseThrow(() -> new ResourceNotFoundException("Pet", petId));
        return new PetDetails(pet);
    }
}
