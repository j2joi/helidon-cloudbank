// Copyright (c) 2024, Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/
package helidon.cloudbank.customer;

import java.util.List;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class CustomerRepository {

    @PersistenceContext(unitName = "customer")
    private EntityManager entityManager;

    public List<Customer> getAllCustomers() {
        TypedQuery<Customer> query = entityManager.createNamedQuery("getCustomers", Customer.class);
        return query.getResultList();
    }

    public Optional<Customer> getCustomerById(String id) {
        return Optional.ofNullable(entityManager.find(Customer.class, Integer.valueOf(id)));
    }

    public Optional<Customer> getCustomerByEmail(String email) {
        TypedQuery<Customer> query = entityManager.createNamedQuery("getCustomerByEmail", Customer.class);
        return Optional.ofNullable(query.setParameter("email", email).getSingleResult());
    }

    @Transactional(Transactional.TxType.REQUIRED)
    public Customer createCustomer(Customer c) {
        entityManager.persist(c);
        return c;
    }

    @Transactional(Transactional.TxType.REQUIRED)
    public Customer updateCustomer(Customer c) {
        Optional<Customer> existingCustomer = Optional.ofNullable(entityManager.getReference(Customer.class, c.getId()));
        if (existingCustomer.isPresent()) {
            entityManager.merge(c);
        }
        return c;
    }

    @Transactional(Transactional.TxType.REQUIRED)
    public void deleteCustomer(String id) {
        Optional<Customer> c = Optional.ofNullable(entityManager.getReference(Customer.class, id));
        if (c.isPresent()) {
            entityManager.remove(c.get());
        }
    }
}
