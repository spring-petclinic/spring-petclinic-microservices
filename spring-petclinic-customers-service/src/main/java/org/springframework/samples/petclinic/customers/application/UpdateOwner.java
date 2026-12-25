package org.springframework.samples.petclinic.customers.application;

import org.springframework.samples.petclinic.customers.application.mapper.OwnerEntityMapper;
import org.springframework.samples.petclinic.customers.model.Owner;
import org.springframework.samples.petclinic.customers.model.OwnerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UpdateOwner {

    private final OwnerRepository owners;
    private final OwnerEntityMapper mapper;

    public UpdateOwner(OwnerRepository owners, OwnerEntityMapper mapper) {
        this.owners = owners;
        this.mapper = mapper;
    }

    @Transactional
    public void execute(int ownerId, OwnerRequest request) {
        Owner owner = owners.findById(ownerId)
            .orElseThrow(() -> new ResourceNotFoundException("Owner", ownerId));
        mapper.map(owner, request);
        owners.save(owner);
    }
}
