package helidon.cloudbank.customer;

import java.util.List;
import java.util.Optional;

import org.eclipse.microprofile.metrics.annotation.Counted;

import jakarta.enterprise.context.RequestScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/customer")
@RequestScoped
@Counted(name = "totalCustomers")
public class CustomerResource {

    @PersistenceContext(unitName = "customer")
    private EntityManager entityManager;

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    @Counted(absolute = true)
    public List<Customer> getCustomers() {
        return entityManager.createNamedQuery("getCustomers", Customer.class).getResultList();
    }

    @GET
    @Path("{id}")
    @Produces(MediaType.APPLICATION_JSON)
    @Counted(absolute = true)
    public Customer getCustomerById(@PathParam("id") String id) {
        return Optional.ofNullable(entityManager.find(Customer.class, Integer.valueOf(id)))
                .orElseThrow(() -> new NotFoundException("Unable to find customer with ID"));
    }

    @DELETE
    @Path("{id}")
    @Produces(MediaType.APPLICATION_JSON)
    @Counted(absolute = true)
    @Transactional(Transactional.TxType.REQUIRED)
    public void deleteCustomer(@PathParam("id") String id) {
        entityManager.remove(Optional.ofNullable(entityManager.getReference(Customer.class,Integer.valueOf(id)))
                .orElseThrow(() -> new NotFoundException("Unable to delete customer with ID")));
    }

    @GET
    @Path("/email/{email}")
    @Produces(MediaType.APPLICATION_JSON)
    @Counted(absolute = true)
    public Customer getCustomerByEmail(@PathParam("email") String email) {       
        TypedQuery<Customer> query = entityManager.createNamedQuery("getCustomerByEmail", Customer.class);
        Optional<Customer> c = Optional.ofNullable(query.setParameter("email", email).getSingleResult());
        if(c.isPresent())
            return c.get();
        else
            throw new NotFoundException("Unable to find customer with email");    
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Counted(absolute = true)
    @Transactional(Transactional.TxType.REQUIRED)
    public void createCustomer(Customer c) {
        try {
            entityManager.persist(c);
        } catch (Exception e) {
            throw new BadRequestException("Unable to create Customer with ID " + c.getId());
        }
    }
}
