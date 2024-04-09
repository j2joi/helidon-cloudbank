// Copyright (c) 2024, Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/
package helidon.cloudbank.customer;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.MethodOrderer.OrderAnnotation;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import helidon.cloudbank.customer.dto.CustomerDto;
import io.helidon.microprofile.testing.junit5.HelidonTest;
import jakarta.inject.Inject;
import jakarta.json.JsonArray;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@HelidonTest
@TestMethodOrder(OrderAnnotation.class)
class MainTest {

    @Inject
    private WebTarget target;

    @Test
    @Order(1)
    void testHealth() {
        Response response = target
                .path("health")
                .request()
                .get();
        assertThat(response.getStatus(), is(200));
    }

    @Test
    @Order(2)
    void testGetCustomerByExistingId() {
        assertThat(getCustomerCount(), is(7));

        CustomerDto c = target
                .path("customer/1")
                .request()
                .get(CustomerDto.class);

        assertThat(c.customerName(), is("Iron Man"));
    }

    @Test
    @Order(3)
    void testGetCustomerByNonExistingId() {
        NotFoundException nfe = assertThrows(NotFoundException.class, () -> target
                .path("customer/12")
                .request()
                .get(CustomerDto.class));

        assertThat(nfe.getMessage(), is("HTTP 404 Not Found"));
    }

    @Test
    @Order(4)
    void testGetCustomerByExistingEmail() {
        CustomerDto c = target
                .path("customer/email/hulk@cloudbank.helidon")
                .request()
                .get(CustomerDto.class);
        assertThat(c.id(), is(2L));
    }

    @Test
    @Order(5)
    void addCustomer() {
        CustomerDto wanda = new CustomerDto(8,"Wanda","wanda@cloudbank.helidon");
        
        Response response = target
                .path("customer")
                .request()
                .post(Entity.entity(wanda, MediaType.APPLICATION_JSON));
        assertThat(response.getStatus(), is(200));
        assertThat(getCustomerCount(), is(8));
    }

    @Test
    @Order(6)
    void deleteCustomer() {
        Response response = target
                .path("customer/7")
                .request()
                .delete();
        assertThat(response.getStatus(), is(204));
        assertThat(getCustomerCount(), is(7));
    }

    @Test
    @Order(7)
    void deleteNonExistingCustomer() {
        Response response = target
                .path("customer/10")
                .request()
                .delete();
        assertThat(response.getStatus(), is(204));
        assertThat(getCustomerCount(), is(7));
    }

    @Test
    @Order(8)
    void updateExistingCustomer() {
        CustomerDto ironman = new CustomerDto(1,"warmachine","warmachine@cloudbank.helidon");
        
        Response response = target
                .path("customer")
                .request()
                .put(Entity.entity(ironman, MediaType.APPLICATION_JSON));
        assertThat(response.getStatus(), is(200));
        assertThat(getCustomerCount(), is(7));
    }   

    @Test
    @Order(8)
    void updateNonExistingCustomer() {
        CustomerDto thanos = new CustomerDto(1000,"thanos","thanos@cloudbank.helidon");

        Response response = target
                .path("customer")
                .request()
                .put(Entity.entity(thanos, MediaType.APPLICATION_JSON));
        assertThat(response.getStatus(), is(204));
        assertThat(getCustomerCount(), is(7));
    }   

    private int getCustomerCount() {
        Response res = target
                .path("customer")
                .request().get();
        assertThat(res.getStatus(), is(200));
        JsonArray customers = res.readEntity(JsonArray.class);
        return customers.size();
    }
}
