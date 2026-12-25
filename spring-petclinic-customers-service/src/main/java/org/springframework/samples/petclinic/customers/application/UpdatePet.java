package org.springframework.samples.petclinic.customers.application;

import org.springframework.samples.petclinic.customers.model.Pet;
import org.springframework.samples.petclinic.customers.model.PetRepository;
import org.springframework.samples.petclinic.customers.model.PetType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UpdatePet {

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

        request.applyTo(pet, type);
        pets.save(pet);
    }
}
