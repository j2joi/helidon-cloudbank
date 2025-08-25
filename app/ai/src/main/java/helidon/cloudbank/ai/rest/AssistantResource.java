// Copyright (c) 2024, Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/

package helidon.cloudbank.ai.rest;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.OPTIONS;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.StreamingOutput;

import java.io.IOException;
import java.io.OutputStream;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;

import helidon.cloudbank.ai.ChatAssistant;
import helidon.cloudbank.ai.rest.filters.Log;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.service.TokenStream;

import io.helidon.microprofile.cors.CrossOrigin;

@ApplicationScoped
@Path("/api/chat")
public class AssistantResource {

    private static final Logger LOG = System.getLogger(AssistantResource.class.getName());

    public static final String DEFAULT_SYSTEM_MESSAGE = "You are Oracle Coherence expert. When asked a question, provide a detailed, "
            + "step-by-step answer. Unless explicitly asked differently, assume that all questions "
            + "are related to the Java version of Coherence.";

    @Inject
    ChatAssistant.Factory factory;

    /**
     * A map of {@link ChatAssistant} instances keyed by a chat identifier.
     */
    private final Map<String, ChatAssistant> chatAssistants = new ConcurrentHashMap<>();

    private ThreadLocal<String> systemMessage = new ThreadLocal<>();

    @OPTIONS
    @CrossOrigin()
    @Path("{id}")
    public void cors() {
    }

    /**
     * Ask the chat assistant a question.
     * <p/>
     * A new {@link ChatAssistant} instance will be created for the
     * first request for a chat identifier.
     *
     * @param id      the chat session identifier
     * @param request the request containing the question to ask
     *
     * @return a response containing the answer to the request
     */
    @Log
    @POST
    @Path("{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.TEXT_PLAIN)
    @SuppressWarnings("resource")
    public Response chat(@PathParam("id") String id, QuestionRequest request) {
        systemMessage.set(systemMessage(request));
        LOG.log(Level.INFO, "JOI: request received %s".formatted(request.context()));
        ChatAssistant assistant = chatAssistants.computeIfAbsent(id,
                k -> factory.create(createMemory(k), this::getSystemMessage));
        LOG.log(Level.INFO, "Paso chatAssistants");                
        TokenStream answer = assistant.answer(request.question());
        LOG.log(Level.INFO, "Paso assitant.answer");                
        return Response.ok(new StreamingAnswer(request.question(), answer)).build();
    }

    private ChatMemory createMemory(String id) {
        LOG.log(Level.INFO, "%s,%s,ENTRY",AssistantResource.class,"createMemory");
        return MessageWindowChatMemory.builder()
                .id(id)
                .maxMessages(5)
                .build();
    }

    private String getSystemMessage(Object id) {
        LOG.log(Level.INFO, "%s,%s,ENTRY",AssistantResource.class,"getSystemMessage");
        return systemMessage.get();
    }

    private String systemMessage(QuestionRequest request) {
        LOG.log(Level.INFO, "%s,%s,ENTRY",AssistantResource.class,"systemMessage");
        return request.context() == null ? DEFAULT_SYSTEM_MESSAGE : request.context();
    }

    public record QuestionRequest(String context, String question, boolean stream) {
    }

    /**
     * Delete a chat session.
     *
     * @param id the identifier of the chat session to delete
     *
     * @return an OK response if the chat session was deleted, or
     *         a NOT_FOUND response if the identifier is invalid
     */
    @DELETE
    @Path("{id}")
    public Response chat(@PathParam("id") String id) {
        ChatAssistant assistant = chatAssistants.remove(id);
        if (assistant != null) {
            assistant.close();
            return Response.ok().build();
        }
        return Response.status(Response.Status.NOT_FOUND).build();
    }

    private static class StreamingAnswer implements StreamingOutput {
        private final String question;
        private final TokenStream answer;

        private int cTokens = 0;
        private long timeToFirstToken;

        public StreamingAnswer(String question, TokenStream answer) {
            this.question = question;
            this.answer = answer;
        }

        public void write(OutputStream out)
                throws WebApplicationException {
            CountDownLatch finished = new CountDownLatch(1);
            long start = System.currentTimeMillis();

            answer.onNext(token -> writeToken(out, token, start))
                    .onComplete(res -> finishStreaming(out, start, finished))
                    .onError(Throwable::printStackTrace)
                    .start();

            try {
                finished.await();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }

        private void writeToken(OutputStream out, String token, long startTime) {
            try {
                if (cTokens++ == 0) {
                    timeToFirstToken = System.currentTimeMillis() - startTime;
                }

                out.write(token.getBytes(StandardCharsets.UTF_8));
                out.flush();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

        private void finishStreaming(OutputStream out, long startTime, CountDownLatch finished) {
            long duration = System.currentTimeMillis() - startTime;
            finished.countDown();

            LOG.log(Logger.Level.INFO,
                    "Answered question '%s' in %,d ms (timeToFirstToken = %,d ms, tokenCount = %,d)"
                            .formatted(question, duration, timeToFirstToken, cTokens));

        }
    }
}
