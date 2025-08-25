// Copyright (c) 2024, Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/

package helidon.cloudbank.ai;

import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.service.TokenStream;
import java.util.function.Function;

/**
 * A simple chat assistant.
 */
public interface ChatAssistant
        extends AutoCloseable
    {
    /**
     * Ask the assistant a question.
     *
     * @param question  the question text
     *
     * @return the chat response
     */
    TokenStream answer(String question);

    /**
     * Close the chat assistant, deleting any chat history.
     */
    @Override
    void close();

    /**
     * A factory to create a {@link ChatAssistant}.
     */
    interface Factory
        {
        /**
         * Create a {@link ChatAssistant} with new chat memory.
         *
         * @return a new {@link ChatAssistant}
         */
        ChatAssistant create(ChatMemory memory, Function<Object, String> systemMessageProvider);
        }
    }