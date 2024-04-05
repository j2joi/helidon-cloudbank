// Copyright (c) 2024, Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/
package helidon.cloudbank.svc;

import java.util.List;
import java.util.Optional;

import helidon.cloudbank.dto.CustomerDto;
import helidon.cloudbank.dto.CustomerRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class CustomerService {

    private final CustomerRepository repository;

    @Inject
    public CustomerService(CustomerRepository repository) {
        this.repository = repository;
    }

    public List<CustomerDto> getAllCustomers() {
        return repository.getAllCustomers();
    }

    public Optional<CustomerDto> getCustomerById(String id) {
        CustomerDto dto = new CustomerDto();
        dto.setId(Long.valueOf(id));
        return repository.getCustomerById(dto);
    }

    public Optional<CustomerDto> getCustomerByEmail(String email) {
        CustomerDto dto = new CustomerDto();
        dto.setEmail(email);
        return repository.getCustomerByEmail(dto);
    }

    @Transactional(Transactional.TxType.REQUIRED)
    public CustomerDto createCustomer(CustomerDto c) {
        return repository.createCustomer(c);
    }

    @Transactional(Transactional.TxType.REQUIRED)
    public CustomerDto updateCustomer(CustomerDto c) {
        return repository.updateCustomer(c);
    }    

    @Transactional(Transactional.TxType.REQUIRED)
    public void deleteCustomer(String id) {
        CustomerDto dto = new CustomerDto();
        dto.setId(Long.valueOf(id));
        repository.deleteCustomer(dto);
    }


}
