package helidon.cloudbank.ai;

import dev.langchain4j.memory.ChatMemory;

import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.chat.StreamingChatLanguageModel;

import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;

import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.TokenStream;
import helidon.cloudbank.ai.rest.AssistantResource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;

import java.util.function.Function;

/**
 * A {@link ChatAssistant.Factory} that produces {@link ChatAssistant} instances.
 * <p/>
 * The {@link ChatLanguageModel} to use is configured via {@code model.chat} config
 * property and defaults to {@code OpenAI/gpt-4o}.
 */
@ApplicationScoped
public class OpenAiChatAssistantFactory
        implements ChatAssistant.Factory
    {
    // /**
    //  * The {@link DocumentChunkRepository} that stores document chunks.
    //  */
    // @Inject
    // private DocumentChunkRepository repository;

    private static final Logger LOG = System.getLogger(OpenAiChatAssistantFactory.class.getName());

    /**
     * The {@link ChatLanguageModel} to use.
     */
    @Inject
    private StreamingChatLanguageModel model;

    @Override
    public ChatAssistant create(ChatMemory memory, Function<Object, String> systemMessageProvider)
        {
            LOG.log(Level.INFO, "%s,%s,ENTRY",OpenAiChatAssistantFactory.class,"create");
            ContentRetriever retriever = EmbeddingStoreContentRetriever.builder()
                // .embeddingStore(repository.getEmbeddingStore())
                // .embeddingModel(repository.getEmbeddingModel())
                .maxResults(4) // on each interaction we will retrieve the 4 most relevant segments
                .minScore(0.75) // we want to retrieve segments at least somewhat similar to user query
                .build();

        Assistant assistant = AiServices.builder(Assistant.class)
                .streamingChatLanguageModel(model)
                .contentRetriever(retriever)
                .systemMessageProvider(systemMessageProvider)
                .chatMemory(memory)
                .build();

        LOG.log(Level.INFO, "%s,%s,RETURN",OpenAiChatAssistantFactory.class,"create");        
        return new OpenAiChatAssistant(assistant, memory);
        }

    /**
     * An instance of a {@link ChatAssistant} that uses Open AI.
     */
    protected static class OpenAiChatAssistant
            implements ChatAssistant
        {
        /**
         * The wrapped {@link Assistant}.
         */
        private final Assistant assistant;

        /**
         * The memory for this chat session.
         */
        private final ChatMemory memory;

        /**
         * Create an {@link OpenAiChatAssistant}.
         *
         * @param assistant  the wrapped {@link Assistant}
         * @param memory     the memory for this chat session
         */
        public OpenAiChatAssistant(Assistant assistant, ChatMemory memory)
            {
            this.assistant = assistant;
            this.memory    = memory;
            }

        @Override
        public TokenStream answer(String question)
            {
            return assistant.answer(question);
            }

        @Override
        public void close()
            {
            memory.clear();
            }
        }

    /**
     * The interface passed to the LangChain {@link AiServices} builder
     * that actually builds the chat assistant.
     */
    public interface Assistant
        {
        /**
         * Answer a chat question.
         *
         * @param question  the question to answer
         *
         * @return the model response to the question
         */
        TokenStream answer(String question);
        }
    }
