package org.springframework.samples.petclinic.customers.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.samples.petclinic.customers.application.mapper.OwnerEntityMapper;
import org.springframework.samples.petclinic.customers.model.Owner;
import org.springframework.samples.petclinic.customers.model.OwnerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UpdateOwner {

    private static final Logger log = LoggerFactory.getLogger(UpdateOwner.class);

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
        log.info("Saving owner {}", owner);
        owners.save(owner);
    }
}
