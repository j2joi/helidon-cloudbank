package helidon.cloudbank.agent.rest;

import static dev.langchain4j.data.message.SystemMessage.systemMessage;
import static dev.langchain4j.data.message.UserMessage.userMessage;
import static dev.langchain4j.data.segment.TextSegment.textSegment;
import static dev.langchain4j.model.huggingface.HuggingFaceModelName.SENTENCE_TRANSFORMERS_ALL_MINI_LM_L6_V2;
import static dev.langchain4j.model.huggingface.HuggingFaceModelName.TII_UAE_FALCON_7B_INSTRUCT;
import static dev.langchain4j.model.openai.OpenAiChatModelName.GPT_4_O;
import static dev.langchain4j.model.openai.OpenAiChatModelName.GPT_3_5_TURBO_0125;

import static dev.langchain4j.store.embedding.CosineSimilarity.between;
import static dev.langchain4j.store.embedding.RelevanceScore.fromCosineSimilarity;
import static java.time.Duration.ofSeconds;
import java.util.Arrays;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.util.List;
import java.math.BigDecimal;
import java.util.Properties;

import org.apache.poi.hdgf.streams.Stream;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.openapi.annotations.Operation;

import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.huggingface.HuggingFaceChatModel;
import dev.langchain4j.model.huggingface.HuggingFaceEmbeddingModel;
import dev.langchain4j.model.huggingface.HuggingFaceLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiEmbeddingModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import dev.langchain4j.model.chat.StreamingChatLanguageModel;
import dev.langchain4j.model.embedding.AllMiniLmL6V2EmbeddingModel;
import helidon.cloudbank.agent.svc.SmartBankingService;
import helidon.cloudbank.ai.rest.AssistantResource;
import helidon.cloudbank.dto.MessageDto;
import helidon.cloudbank.dto.TransferOperationDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.json.bind.JsonbBuilder;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import okhttp3.internal.ws.RealWebSocket.Message;
import java.util.ArrayList;

// @ApplicationScoped
@RequestScoped
@Path("model")
public class ModelResource {
    private static final String className=AssistantResource.class.getName();
    private static final Logger LOG = System.getLogger(className);
    private final String GENERIC_RESPONSE = "We apologize but we could not undertand your request. Try again.";
    private final String ACTION_INVALID = "invalid";
    private final String ACTION_TRANSFER =  "transfer";
    private final String ACTION_MYACCOUNTS =  "accounts";
    private final String ACTION_SPENDING =  "spending";
    
    @Inject
    @ConfigProperty(name = "hugging.face.api.key")
    private String HUGGING_FACE_API_KEY;

    @Inject
    @ConfigProperty(name = "openai.api.key", defaultValue = "")
    private volatile String OPENAI_API_KEY;

    @Inject
    @ConfigProperty(name = "openai.base.url", defaultValue = "https://api.openai.com/v1")
    private volatile String openAiBaseUrl;

    
    private SmartBankingService bankSvc;

    private HuggingFaceLanguageModel languageModel = null;
    private HuggingFaceEmbeddingModel embeddingModel = null;

    
    @Inject
    public ModelResource(SmartBankingService bankSvc) {
        this.bankSvc = bankSvc;
    }

    @GET
    @Produces(MediaType.TEXT_PLAIN)
    @Path("language")
    @Operation(
        summary = "Use the language model.",
        description = "Provide a sequence of words to a large language model.",
        operationId = "languageModelAsk" )
    public String languageModelAsk(@QueryParam("question") String question) {
        String methodName="languageModelAsk";
        LOG.log(Level.INFO, "%s,%s,ENTRY".formatted(className,methodName));
        HuggingFaceLanguageModel model = getLanguageModel();        
        String answer;
        try {
            answer = model.generate(question).content();
        } catch (Exception e) {
            answer = "My failure reason is:\n\n" + e.getMessage();
        }
        LOG.log(Level.INFO, "%s,%s,EXIT".formatted(className,methodName),answer);
        return answer;

    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    @Path("chat")
    @Operation(
        summary = "Alfred Bank assistant",
        // description = "Assume you are talking with an agent that is knowledgeable about " +
        //               "Large Language Models. Ask any question about it.",
        description = "You are using a Bank Assistant agent that can help you with a transfer, operation, in your accounts",
        operationId = "chatModelAsk" )
    public List<MessageDto> chatModelAsk(@QueryParam("request") String userMessage) {
        String methodName="chatModelAsk";
        LOG.log(Level.INFO, "%s,%s,ENTRY".formatted(className,methodName));
        HuggingFaceChatModel model = HuggingFaceChatModel.builder()
            .accessToken(HUGGING_FACE_API_KEY)
            .modelId(TII_UAE_FALCON_7B_INSTRUCT)
            .timeout(ofSeconds(120))
            .temperature(1.0)
            .maxNewTokens(200)
            .waitForModel(true)
            .build();

        SystemMessage systemMessage =
            systemMessage("You must identify the account destination, the amount and description."+
            "Response in JSON format."+
            "if you identify all account, amount, description, write your response in the following fields"+
            "{\"account\": \"ANSWER_ACCOUNT_HERE\",\"amount\": \"ANSWER_AMOUNT_HERE\", \"description\": \"ANSWER_DESCRIPTION_HERE\"}"+
            "Do not give me any information about procedures and service features that are not mentioned in the PROVIDED CONTEXT."+
            "If you cannot identify the three fields, formulate a question asking for more details"
            );

     
        AiMessage aiMessage = model.generate(
            systemMessage,
            userMessage(userMessage)
        ).content();
        MessageDto dto = new MessageDto(systemMessage.text(), userMessage, aiMessage.text());        
        LOG.log(Level.INFO, "{0},{1}, RETURN <{2}>",className,methodName,dto);
        return List.of(dto);

    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    @Path("aichat")
    @Operation(
        summary = "Alfred Bank OpenAI assistant",
        description = "You are using a Bank Assistant agent that can help you with a transfer, operation, in your accounts",
        operationId = "bankAssistantModel" )
    public List<MessageDto> bankAssistantModel(@QueryParam("request") String customerMessage) {
        String methodName="bankAssistantModel";
        LOG.log(Level.INFO, "%s,%s,ENTRY".formatted(className,methodName));
        OpenAiChatModel model = OpenAiChatModel.builder()
        .apiKey(OPENAI_API_KEY)
        .modelName(GPT_3_5_TURBO_0125)
        .timeout(ofSeconds(120))
        .temperature(1.0)
        .maxTokens(40)
        .logRequests(true)
        .build();
        
        // SystemMessage systemMessage =
        //     systemMessage("You must identify the account destination, the amount and description."+
        //     "Response in JSON format."+
        //     "if you identify all account, amount, description, write your response in the following fields"+
        //     "{\"account\": \"ANSWER_ACCOUNT_HERE\",\"amount\": \"ANSWER_AMOUNT_HERE\", \"description\": \"ANSWER_DESCRIPTION_HERE\"}"+
        //     "Do not give me any information about procedures and service features that are not mentioned in the PROVIDED CONTEXT."+
        //     "If you cannot identify the three fields, formulate a question asking for more details"
        //     );

        SystemMessage systemMessage =
        systemMessage("You are a Bank Teller."+
        "You must identify the bank operation customer is asking you to perform."+ 
        "Valid Bank operations are Transfer or Deposit, Accounts, Spending Analysis or Financial Analysis."+
        "If the Bank operation is a transfer or deposit, identify the destination, the amount and the description from the sentence."+
        "If you did not identify all three fields in the transfer or deposit, respond with the word INVALID, followed by a comma, and elaborate a question asking for more details on the field missing." +
        "If you did identify all three fields, respond in the following format: transfer, ANSWER_ACCOUNT_HERE , ANSWER_AMOUNT_HERE, ANSWER_DESCRIPTION_HERE"+
        "If the operation is Accounts, respond with listAccounts."+
        "If the operation is Spending Analysis or Financial, respond with spendingAnalysis."+
        "If you did not identify any bank operation, respond with the word INVALID, and elaborate a question asking for more details on the field missing." +
        "Give your response in a comma separated list format."+
        "Do not give me any information about procedures and service features that are not mentioned in the PROVIDED CONTEXT."
        );
        
        // Call to OpenAI Service
        AiMessage aiMessage = model.generate(
            systemMessage,
            userMessage(customerMessage)
        ).content();
        List<String> aiResponse = parseAIResponse(aiMessage.text());

        // List<String> aiResponse = parseAIResponse("Julian's Account,  200,  payment for services");
        if (!aiResponse.isEmpty()){
            // Check Operation
            // Field 0 = Hmm.. maybe a white space.. error must be.
            // Field 1 = Operation { Invalid, Transfer, listAccounts, spendingAnalysis}
            // Field 2 = Need more details question, if transfer , ToAccount, if listAccounts Empty, if spendingAnalysis Empty
            // Field 3 = Only Transfer , Amount,
            // Field 4 = Only Transfer, Description
            // Field 5 = Hmm.. maybe a white space.. error must be.
            if (aiResponse.size() >= 1) {
                String operation = aiResponse.get(0);
                // TODO remove this after testing. 
                // operation =  ACTION_TRANSFER;
                switch(operation){
                    case ACTION_INVALID :
                        return notifyInvalidAction(aiResponse,customerMessage);
                    case ACTION_TRANSFER :
                        return processTransfer(aiResponse,true);
                    case ACTION_MYACCOUNTS :
                        return notifyListAccountsAction(aiResponse);
                    case ACTION_SPENDING :
                        return notifySpendingAction(aiResponse);
                    case ACTION_ :
                        return notifySpendingAction(aiResponse);                        
                }
            }                                                    
        }
        // Oh ohh.. 
        MessageDto dto = new MessageDto("ERROR", customerMessage, GENERIC_RESPONSE);
        LOG.log(Level.INFO, "{0},{1}, RETURN <{2}>",className,methodName,dto);
        return List.of(dto);            
    }



    private List<MessageDto> notifySpendingAction(List<String> aiResponse) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'notifySpendingAction'");
    }

    private List<MessageDto> notifyListAccountsAction(List<String> aiResponse) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'notifyListAction'");
    }

    // TODO obtain customer id , customer account source, and account target by name
    private List<MessageDto> processTransfer(List<String> fields,boolean proceed) {
        LOG.log(Level.INFO, "{0},{1}, Entry <>",ModelResource.class.getName(),"processTransfer");
        long customerId = 1;
        long fromAccount = 102;
        long toAccount = 101; // Long.valueOf(fields.get(1)); this is after all is completed. 
        BigDecimal amount = new BigDecimal(fields.get(2).trim());
        String memo = fields.get(3);
        TransferOperationDto transferDto = new TransferOperationDto(customerId,fromAccount,toAccount,amount,new java.util.Date(),memo);
        if(proceed){
            try{
                String response = bankSvc.transfer(transferDto);
                LOG.log(Level.INFO, "{0},{1}, RETURN <{2}>",ModelResource.class.getName(),"processTransfer",response);
                return List.of(new MessageDto("", memo, response));
            }catch(WebApplicationException wae){
                LOG.log(Level.ERROR, "{0},{1}, RETURN Exception <{2}>",ModelResource.class.getName(),"processTransfer",wae.getMessage());
            }                
        }
        return List.of(new MessageDto("error", "invalid", "request"));
    }

    private List<String> parseAIResponse(String response){
        
        List<String> actions = Arrays.asList(response.split(",", -1));
        LOG.log(Level.INFO, "{0},{1}, RETURN <{2}>",ModelResource.class.getName(),"parseAIResponse",actions);
        return actions;
        // ArrayList<String> list = 
        //     Stream.of(response.split(","))
        //     .collect(Collectors.toCollection(ArrayList<String>::new));
    }
    
    private List<MessageDto> notifyInvalidAction(List<String> actions,String customerMessage) {
        if (actions.isEmpty())
            return List.of(new MessageDto("Repeat","Could not Understand",GENERIC_RESPONSE));
        else
            return List.of(new MessageDto("","",actions.get(0)));
    }


    private Properties getProperties(String value, Embedding embedding) {
        Properties p = new Properties();
        p.put("words", value.split(" "));
        p.put("embedding-vector", embedding.vectorAsList());
        return p;
    }


    @GET
    @Produces(MediaType.APPLICATION_JSON)
    @Path("similarity")
    @Operation(
        summary = "Use the embedding model.",
        description = "Determine the similarity and relevance score of two sentences.",
        operationId = "similarity" )
    public Properties similarity(
               @QueryParam("text1") String text1,
               @QueryParam("text2") String text2) {

        HuggingFaceEmbeddingModel model = getEmbeddingModel();

        List<TextSegment> textSegments = List.of(textSegment(text1), textSegment(text2));
        List<Embedding> embeddings = model.embedAll(textSegments).content();
        double similarity = between(embeddings.get(0), embeddings.get(1));

        Properties p = new Properties();
        p.put("text1", getProperties(text1, embeddings.get(0)));
        p.put("text2", getProperties(text2, embeddings.get(1)));
        p.put("similarity", similarity);
        p.put("relevance-score", fromCosineSimilarity(similarity));

        return p;

    }

    private HuggingFaceLanguageModel getLanguageModel() {
        if (languageModel == null) {
            languageModel = HuggingFaceLanguageModel.builder()
                            .accessToken(HUGGING_FACE_API_KEY)
                            .modelId(TII_UAE_FALCON_7B_INSTRUCT)
                            .timeout(ofSeconds(120))
                            .temperature(1.0)
                            .maxNewTokens(30)
                            .waitForModel(true)
                            .build();
        }
        return languageModel;
    }

    private HuggingFaceEmbeddingModel getEmbeddingModel() {
        if (embeddingModel == null) {
            embeddingModel = HuggingFaceEmbeddingModel.builder()
                            .accessToken(HUGGING_FACE_API_KEY)
                            .modelId(SENTENCE_TRANSFORMERS_ALL_MINI_LM_L6_V2)
                            .timeout(ofSeconds(120))
                            .waitForModel(true)
                            .build();
        }
        return embeddingModel;
    }
}