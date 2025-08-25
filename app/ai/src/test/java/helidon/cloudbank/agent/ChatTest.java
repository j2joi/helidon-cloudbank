package helidon.cloudbank.agent;

import io.helidon.microprofile.testing.junit5.HelidonTest;

import org.junit.jupiter.api.MethodOrderer.OrderAnnotation;

import helidon.cloudbank.dto.MessageDto;

import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import jakarta.inject.Inject;
import jakarta.json.JsonArray;
import jakarta.json.JsonObject;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.greaterThan;

import java.util.List;
// import static org.junit.jupiter.api.Assertions.assertThrows;


import java.util.concurrent.CountDownLatch;
// import java.util.concurrent.TimeUnit;

@HelidonTest
@TestMethodOrder(OrderAnnotation.class)
public class ChatTest {
    
    @Inject
    private WebTarget webTarget;

    // @Test
    // @Order(1)    
    void testAskAI() throws Exception {
        CountDownLatch embedCounter = new CountDownLatch(3);        
        String question="How are you doing Today?";
        String queryParam="question";
        Response response = webTarget
        .path("model/language")
        .queryParam(queryParam,question)
        .request(MediaType.TEXT_PLAIN).get();         
        assertThat(response.getStatusInfo().getFamily(), is(Response.Status.Family.SUCCESSFUL));
        System.out.println("-----------Model/language--------------------------");
        System.out.printf("Question: %s\n ", question);
        String answer = response.readEntity(String.class);        
        System.out.print("Answer:\n %s \n".formatted(answer));
        System.out.println("-----------END Model/language--------------------------");
    }

    // @Test
    // @Order(2)    
    void testChatRoom() throws Exception {
        
        CountDownLatch embedCounter = new CountDownLatch(3);        
        String validMessage="Transfer 200 to Julian's Account to pay him for his services";
        String failedMessage="Howdy my friend?";
        String message = failedMessage;
        String queryParam="request";
        Response response = webTarget
            .path("model/chat")
            .queryParam(queryParam,message)
            .request(MediaType.APPLICATION_JSON_TYPE)
            .get();        
        assertThat(response.getStatusInfo().getFamily(), is(Response.Status.Family.SUCCESSFUL));    
        List<MessageDto> messages = response.readEntity(new GenericType<List<MessageDto>>() {
        });
        assertThat("messages in the room: ",messages.size(), greaterThan(0));
        System.out.println("-------------model/chat--------------------------");
        System.out.printf("Question: %s\n\n", message);
        System.out.print("Answer:\n\n");
        for (MessageDto mDto : messages) {
            System.out.println("System: %s".formatted(mDto.system()));
            System.out.println("Agent: %s".formatted(mDto.agent()));
            System.out.println("Me: %s \n".formatted(mDto.you()));
        }
        System.out.println("-------------END model/chat--------------------------");        
    }
    
    @Test
    @Order(1)    
    void testOpenAIChatRoom() throws Exception {
        
        CountDownLatch embedCounter = new CountDownLatch(3);        
        String validMessage="Transfer 200 to Julian's Account to pay him for his services";
        String failedMessage="Howdy my friend?";
        // String message = failedMessage;
        String message = validMessage;
        String queryParam="request";
        Response response = webTarget
        
        .path("model/aichat")
        .queryParam(queryParam,message)
        .request(MediaType.APPLICATION_JSON_TYPE)
        .get();        
        assertThat(response.getStatusInfo().getFamily(), is(Response.Status.Family.SUCCESSFUL));    
        List<MessageDto> messages = response.readEntity(new GenericType<List<MessageDto>>() {
        });
        assertThat("messages in the room: ",messages.size(), greaterThan(0));
        System.out.println("-------------model/chat--------------------------");
        System.out.printf("Question: %s\n\n", message);
        System.out.print("Answer:\n\n");
        for (MessageDto mDto : messages) {
            System.out.println("System: %s".formatted(mDto.system()));
            System.out.println("Agent: %s".formatted(mDto.agent()));
            System.out.println("Me: %s \n".formatted(mDto.you()));
        }
        System.out.println("-------------END model/chat--------------------------");        
    }     
}
