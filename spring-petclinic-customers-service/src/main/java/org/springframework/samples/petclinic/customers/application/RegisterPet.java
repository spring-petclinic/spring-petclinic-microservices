package org.springframework.samples.petclinic.customers.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.samples.petclinic.customers.model.Owner;
import org.springframework.samples.petclinic.customers.model.OwnerRepository;
import org.springframework.samples.petclinic.customers.model.Pet;
import org.springframework.samples.petclinic.customers.model.PetRepository;
import org.springframework.samples.petclinic.customers.model.PetType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegisterPet {

    private static final Logger log = LoggerFactory.getLogger(RegisterPet.class);

    private final OwnerRepository owners;
    private final PetRepository pets;

    public RegisterPet(OwnerRepository owners, PetRepository pets) {
        this.owners = owners;
        this.pets = pets;
    }

    @Transactional
    public Pet execute(int ownerId, PetRequest request) {
        Owner owner = owners.findById(ownerId)
            .orElseThrow(() -> new ResourceNotFoundException("Owner", ownerId));
        PetType type = pets.findPetTypeById(request.typeId())
            .orElseThrow(() -> new ResourceNotFoundException("Pet type", request.typeId()));

        Pet pet = owner.registerPet(request.name(), request.birthDate(), type);
        log.info("Saving pet {}", pet);
        return pets.save(pet);
    }
}
