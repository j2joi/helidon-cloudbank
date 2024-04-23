// Copyright (c) 2024, Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/
package helidon.cloudbank.customer.rest;

import java.util.Optional;

import org.eclipse.microprofile.metrics.annotation.Counted;

import helidon.cloudbank.dto.CustomerDto;
import helidon.cloudbank.customer.svc.CustomerService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;



@Path("/customer")
@RequestScoped
@Counted(name = "totalCustomers")
public class CustomerResource {

    private final CustomerService service;

    @Inject
    public CustomerResource(CustomerService service) {
        this.service = service;
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    @Counted(absolute = true)
    public Response getCustomers() {
        return Response.ok(service.getAllCustomers()).build();
    }

    @GET
    @Path("{id}")
    @Produces(MediaType.APPLICATION_JSON)
    @Counted(absolute = true)
    public Response getCustomerById(@PathParam("id") String id) {
        CustomerDto dto = new CustomerDto(Long.valueOf(id),"","");
        Optional<CustomerDto> c = service.getCustomerById(dto);

        if (c.isPresent()) {
            return Response.ok(c.get()).build();
        } else {
            return Response.ok().status(Response.Status.NOT_FOUND).build();
        }
    }

    @GET
    @Path("/email/{email}")
    @Produces(MediaType.APPLICATION_JSON)
    @Counted(absolute = true)
    public Response getCustomerByEmail(@PathParam("email") String email) {
        CustomerDto dto = new CustomerDto(-1,"",email);
        Optional<CustomerDto> c = service.getCustomerByEmail(dto);
        if (c.isPresent()) {
            return Response.ok(c.get()).build();
        } else {
            return Response.ok().status(Response.Status.NOT_FOUND).build();
        }
    }

    @DELETE
    @Path("{id}")
    @Produces(MediaType.APPLICATION_JSON)
    @Counted(absolute = true)
    @Transactional(Transactional.TxType.REQUIRED)
    public Response deleteCustomer(@PathParam("id") String id) {
        try {
            CustomerDto dto = new CustomerDto(Long.valueOf(id),"","");
            service.deleteCustomer(dto);
            return Response.status(Response.Status.NO_CONTENT).build();
        } catch (Exception e) {
            return Response.status(Response.Status.NO_CONTENT).build();
        }
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Counted(absolute = true)
    @Transactional(Transactional.TxType.REQUIRED)
    public Response createCustomer(CustomerDto c) {
        return Response.ok(service.createCustomer(c)).entity("Customer successfully created").build();
    }

    @PUT
    @Consumes(MediaType.APPLICATION_JSON)
    @Counted(absolute = true)
    @Transactional(Transactional.TxType.REQUIRED)
    public Response updateCustomer(CustomerDto c) {
        try {
            return Response.ok(service.updateCustomer(c)).entity("Customer successfully updated").build();
        } catch (Exception e) {
            return Response.status(Response.Status.NO_CONTENT).build();
        }
    }
}
