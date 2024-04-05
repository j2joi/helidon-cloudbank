// Copyright (c) 2024, Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/
package helidon.cloudbank.dto;

import java.util.List;
import java.util.Optional;

import helidon.cloudbank.model.Customer;
import helidon.cloudbank.mappers.CustomerMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;


@ApplicationScoped
public class CustomerRepository {

    @PersistenceContext(unitName = "customer")
    private EntityManager entityManager;

    public List<CustomerDto> getAllCustomers() {
        // CustomerMapper.MAPPER.toCustomer( customerDto );
        // mapper.employeeToEmployeeDTO(entity);
        TypedQuery<Customer> query = entityManager.createNamedQuery("getCustomers", Customer.class);
        List<CustomerDto> customerDtos= CustomerMapper.MAPPER.customersToCustomerDtos(query.getResultList());
        return customerDtos;
    }

    public Optional<CustomerDto> getCustomerById(CustomerDto dto) {
        Customer c = entityManager.find(Customer.class, Long.valueOf(dto.getId()));
        CustomerDto response=CustomerMapper.MAPPER.customerToCustomerDto(c);
        return Optional.ofNullable(response);
    }

    public Optional<CustomerDto> getCustomerByEmail(CustomerDto dto) {
        TypedQuery<Customer> query = entityManager.createNamedQuery("getCustomerByEmail", Customer.class);
        Customer c = query.setParameter("email", dto.getEmail()).getSingleResult();
        CustomerDto response=CustomerMapper.MAPPER.customerToCustomerDto(c);
        return Optional.ofNullable(response);
    }

    @Transactional(Transactional.TxType.REQUIRED)
    public CustomerDto createCustomer(CustomerDto dto) {
        Customer c =CustomerMapper.MAPPER.fromCustomerDto(dto);
        entityManager.persist(c);
        return dto;
    }

    @Transactional(Transactional.TxType.REQUIRED)
    public CustomerDto updateCustomer(CustomerDto dto) {
        Customer c =CustomerMapper.MAPPER.fromCustomerDto(dto);
        Optional<Customer> existingCustomer = Optional.ofNullable(entityManager.getReference(Customer.class, c.getId()));
        if (existingCustomer.isPresent()) {
            entityManager.merge(c);
        }
        return dto;
    }

    @Transactional(Transactional.TxType.REQUIRED)
    public void deleteCustomer(CustomerDto dto) { 
    // public void deleteCustomer(String id) {
        Customer c =CustomerMapper.MAPPER.fromCustomerDto(dto);
        Optional<Customer> result = Optional.ofNullable(entityManager.getReference(Customer.class, c.getId()));
        if (result.isPresent()) {
            entityManager.remove(result.get());
        }
    }
}
