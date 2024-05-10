// Copyright (c) 2024, Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/
package helidon.cloudbank.customer.svc;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import helidon.cloudbank.customer.mappers.CustomerMapper;
import helidon.cloudbank.customer.model.Customer;
import helidon.cloudbank.dto.AccountDto;
import helidon.cloudbank.dto.CustomerDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class CustomerService {

    @PersistenceContext(unitName = "customer")
    private EntityManager entityManager;

    public List<CustomerDto> getAllCustomers() {
        // CustomerMapper.INSTANCE.toCustomer( customerDto );
        // mapper.employeeToEmployeeDTO(entity);
        TypedQuery<Customer> query = entityManager.createNamedQuery("getCustomers", Customer.class);
        List<CustomerDto> customerDtos= CustomerMapper.INSTANCE.customersToCustomerDtos(query.getResultList());
        return customerDtos;
    }

    public Optional<CustomerDto> getCustomerById(CustomerDto dto) {
        Customer c = entityManager.find(Customer.class, dto.id());
        CustomerDto response=CustomerMapper.INSTANCE.customerToCustomerDto(c);
        return Optional.ofNullable(response);
    }

    public Optional<CustomerDto> getCustomerByEmail(CustomerDto dto) {
        TypedQuery<Customer> query = entityManager.createNamedQuery("getCustomerByEmail", Customer.class);
        Customer c = query.setParameter("email", dto.email()).getSingleResult();
        CustomerDto response=CustomerMapper.INSTANCE.customerToCustomerDto(c);
        return Optional.ofNullable(response);
    }

    @Transactional(Transactional.TxType.REQUIRED)
    public CustomerDto createCustomer(CustomerDto dto) {
        Customer c =CustomerMapper.INSTANCE.fromCustomerDto(dto);
        entityManager.persist(c);
        return dto;
    }

    @Transactional(Transactional.TxType.REQUIRED)
    public CustomerDto updateCustomer(CustomerDto dto) {
        Customer c =CustomerMapper.INSTANCE.fromCustomerDto(dto);
        Optional<Customer> existingCustomer = Optional.ofNullable(entityManager.getReference(Customer.class, c.getId()));
        if (existingCustomer.isPresent()) {
            entityManager.merge(c);
        }
        return dto;
    }

    @Transactional(Transactional.TxType.REQUIRED)
    public void deleteCustomer(CustomerDto dto) { 
    // public void deleteCustomer(String id) {
        Customer c =CustomerMapper.INSTANCE.fromCustomerDto(dto);
        Optional<Customer> result = Optional.ofNullable(entityManager.getReference(Customer.class, c.getId()));
        if (result.isPresent()) {
            entityManager.remove(result.get());
        }
    }

    public List<AccountDto> findAccountsByCustomer(CustomerDto dto) {
        // TODO
        var sortedAccounts = new ArrayList<AccountDto>();
        // Get lists from Accounts Service
        // RestTemplate restTemplate = new RestTemplate();
        // String result = restTemplate.getForObject("path", String.class);
        // JSONObject resultObject = new JSONObject(result);
        // JSONArray accounts = resultObject.getJSONArray("features");
        // resultObject. 
        sortedAccounts.sort(Comparator.comparing(AccountDto::openedDate));
        return Collections.unmodifiableList(sortedAccounts);

    }    
}
