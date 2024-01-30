package helidon.cloudbank.customer;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import io.helidon.metrics.api.MetricsFactory;
import io.helidon.microprofile.testing.junit5.HelidonTest;
import jakarta.inject.Inject;
import jakarta.json.JsonArray;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@HelidonTest
class MainTest {

    @Inject
    private WebTarget target;

    @BeforeAll
    static void clear() {
        MetricsFactory.closeAll();
    }

    @Test
    void testHealth() {
        Response response = target
                .path("health")
                .request()
                .get();
        assertThat(response.getStatus(), is(200));
    }

    @Test
    void testCustomer() {
        assertThat(getCustomerCount(), is(7));

        Customer c = target
                .path("customer/1")
                .request()
                .get(Customer.class);
        assertThat(c.getName(), is("Iron Man"));

        c = target
                .path("customer/email/hulk@cloudbank.helidon")
                .request()
                .get(Customer.class);
        assertThat(c.getId(), is(2));

        Response response = target
                .path("customer/3")
                .request()
                .get();
        assertThat(response.getStatus(), is(200));

        Customer wanda = new Customer();
        wanda.setId(8);
        wanda.setName("Wanda");
        wanda.setEmail("wanda@cloudbank.helidon");

        response = target
                .path("customer")
                .request()
                .post(Entity.entity(wanda, MediaType.APPLICATION_JSON));
        assertThat(response.getStatus(), is(204));
        assertThat(getCustomerCount(), is(8));

        response = target
                .path("customer/8")
                .request()
                .delete();
        assertThat(response.getStatus(), is(204));
        assertThat(getCustomerCount(), is(7));
    }

    private int getCustomerCount() {
        JsonArray customers = target
                .path("customer")
                .request()
                .get(JsonArray.class);
        return customers.size();
    }

}
