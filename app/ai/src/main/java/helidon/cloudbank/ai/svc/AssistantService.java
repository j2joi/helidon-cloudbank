// Copyright (c) 2024, Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/

package helidon.cloudbank.ai.svc;

import helidon.cloudbank.ai.OpenAiChatAssistantFactory;
import helidon.cloudbank.ai.model.LocalOnnxEmbeddingModel;
import helidon.cloudbank.ai.model.ModelName;

import dev.langchain4j.model.chat.StreamingChatLanguageModel;
import dev.langchain4j.model.embedding.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.ollama.OllamaEmbeddingModel;
import dev.langchain4j.model.ollama.OllamaStreamingChatModel;
import dev.langchain4j.model.openai.OpenAiEmbeddingModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;

import java.io.IOException;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;


import org.eclipse.microprofile.config.inject.ConfigProperty;

@ApplicationScoped
public class AssistantService
    {
    private static final String DEFAULT_EMBEDDING_MODEL = "-/all-MiniLM-L6-v2";
    private static final String DEFAULT_CHAT_MODEL      = "OpenAI/gpt-4o";

    private static final Logger LOG = System.getLogger(AssistantService.class.getName());

    @Inject
    @ConfigProperty(name = "openai.api.key", defaultValue = "")
    private volatile String openAiApiKey;

    @Inject
    @ConfigProperty(name = "openai.base.url", defaultValue = "https://api.openai.com/v1")
    private volatile String openAiBaseUrl;

    @Inject
    @ConfigProperty(name = "ollama.base.url", defaultValue = "http://localhost:11434")
    private volatile String ollamaBaseUrl;

    @Inject
    @ConfigProperty(name = "model.embedding", defaultValue = DEFAULT_EMBEDDING_MODEL)
    private volatile String embeddingModel;

    @Inject
    @ConfigProperty(name = "model.chat", defaultValue = DEFAULT_CHAT_MODEL)
    private volatile String chatModel;
    

    @Produces EmbeddingModel embeddingModel() throws IOException
        {
        LOG.log(Level.INFO, "%s,%s,ENTRY",AssistantService.class,"embeddingModel");        
        ModelName modelName = new ModelName(embeddingModel);

        if (DEFAULT_EMBEDDING_MODEL.equals(modelName.fullName()))
            {
            return new AllMiniLmL6V2EmbeddingModel();
            }

        if ("OpenAI".equals(modelName.provider()))
            {
            verifyOpenAIApiKey();

            return OpenAiEmbeddingModel.builder()
                    .apiKey(openAiApiKey)
                    .baseUrl(openAiBaseUrl)
                    .modelName(modelName.name())
                    .build();
            }

        if ("ollama".equals(modelName.provider()))
            {
            return OllamaEmbeddingModel.builder()
                    .baseUrl(ollamaBaseUrl)
                    .modelName(modelName.name())
                    .build();
            }
        
        return LocalOnnxEmbeddingModel.create(modelName);
        }

    @Produces StreamingChatLanguageModel chatLanguageModel()
        {
        LOG.log(Level.INFO, "%s,%s,ENTRY".formatted(AssistantService.class,"chatLanguageModel"));    
        ModelName modelName = new ModelName(chatModel);

        if ("OpenAI".equals(modelName.provider()))
            {
            verifyOpenAIApiKey();
            LOG.log(Level.INFO,"properties:  ai key %s , ai base %s , modelname %s".formatted(openAiApiKey,openAiBaseUrl,modelName));
            return OpenAiStreamingChatModel.builder()
                    .apiKey(openAiApiKey)
                    .baseUrl(openAiBaseUrl)
                    .modelName(modelName.name())
                    .logRequests(true)
                    //.temperature(0.0d)
                    .build();
            }

        if ("ollama".equals(modelName.provider()))
            {
            return OllamaStreamingChatModel.builder()
                    .baseUrl(ollamaBaseUrl)
                    .modelName(modelName.name())
                    //.temperature(0.0d)
                    .build();
            }

        return null;
        }

    private void verifyOpenAIApiKey()
        {
        if (openAiApiKey.isEmpty())
            {
            throw new IllegalStateException("OpenAI API Key not set. Please set the config property openai.api.key");
            }
        }
    }
