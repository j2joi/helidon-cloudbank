// Copyright (c) 2024, Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/
package helidon.cloudbank.customer;

import java.util.List;
import java.util.Optional;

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

    public List<Customer> getAllCustomers() {
        return repository.getAllCustomers();
    }

    public Optional<Customer> getCustomerById(String id) {
        return repository.getCustomerById(id);
    }

    public Optional<Customer> getCustomerByEmail(String email) {
        return repository.getCustomerByEmail(email);
    }

    @Transactional(Transactional.TxType.REQUIRED)
    public Customer createCustomer(Customer c) {
        return repository.createCustomer(c);
    }

    @Transactional(Transactional.TxType.REQUIRED)
    public Customer updateCustomer(Customer c) {
        return repository.updateCustomer(c);
    }    

    @Transactional(Transactional.TxType.REQUIRED)
    public void deleteCustomer(String id) {
        repository.deleteCustomer(id);
    }
}
