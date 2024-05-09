
package helidon.cloudbank.bankfacade;

import io.helidon.microprofile.testing.junit5.HelidonTest;

@HelidonTest
class MainTest {

    // @Inject
    // private MetricRegistry registry;

    // @Inject
    // private WebTarget target;


    // @Test
    // void testHealth() {
    //     Response response = target
    //             .path("health")
    //             .request()
    //             .get();
    //     assertThat(response.getStatus(), is(200));
    // }

    // @Test
    // void testMicroprofileMetrics() {
    //     Message message = target.path("simple-greet/Joe")
    //             .request()
    //             .get(Message.class);

    //     assertThat(message.getMessage(), is("Hello Joe"));
    //     Counter counter = registry.counter("personalizedGets");
    //     double before = counter.getCount();

    //     message = target.path("simple-greet/Eric")
    //             .request()
    //             .get(Message.class);

    //     assertThat(message.getMessage(), is("Hello Eric"));
    //     double after = counter.getCount();
    //     assertEquals(1d, after - before, "Difference in personalized greeting counter between successive calls");
    // }

    // @AfterAll
    // static void clear() {
    //     MetricsFactory.closeAll();
    // }


    // @Test
    // void testGreet() {
    //     Message message = target
    //             .path("simple-greet")
    //             .request()
    //             .get(Message.class);
    //     assertThat(message.getMessage(), is("Hello World!"));
    // }
                
}
