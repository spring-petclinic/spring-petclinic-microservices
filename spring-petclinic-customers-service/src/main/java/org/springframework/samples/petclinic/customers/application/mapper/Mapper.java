package org.springframework.samples.petclinic.customers.application.mapper;

public interface Mapper<R, E> {
    E map(E response, R request);
}
