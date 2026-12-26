package org.springframework.samples.petclinic.customers.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.samples.petclinic.customers.model.Pet;
import org.springframework.samples.petclinic.customers.model.PetRepository;
import org.springframework.samples.petclinic.customers.model.PetType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UpdatePet {

    private static final Logger log = LoggerFactory.getLogger(UpdatePet.class);

    private final PetRepository pets;

    public UpdatePet(PetRepository pets) {
        this.pets = pets;
    }

    @Transactional
    public void execute(int petId, PetRequest request) {
        Pet pet = pets.findById(petId)
            .orElseThrow(() -> new ResourceNotFoundException("Pet", petId));
        PetType type = pets.findPetTypeById(request.typeId())
            .orElseThrow(() -> new ResourceNotFoundException("Pet type", request.typeId()));

        pet.updateDetails(request.name(), request.birthDate(), type);
        log.info("Saving pet {}", pet);
        pets.save(pet);
    }
}
