// Copyright (c) 2024, Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/

package helidon.cloudbank.ai.model;

import jakarta.inject.Inject;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import helidon.cloudbank.ai.model.PoolingConfig;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.lang.System.Logger;

import dev.langchain4j.model.embedding.AbstractInProcessEmbeddingModel;
import dev.langchain4j.model.embedding.OnnxBertBiEncoder;
import helidon.cloudbank.ai.config.MLModelProvider;
import io.helidon.http.Status;

import jakarta.json.bind.Jsonb;
import jakarta.json.bind.JsonbBuilder;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import java.nio.file.Files;
import java.nio.file.Path;

import static java.lang.System.Logger.Level.DEBUG;
import static java.lang.System.Logger.Level.INFO;

@ApplicationScoped
public class LocalOnnxEmbeddingModel
        extends AbstractInProcessEmbeddingModel
    {
    
    private static final System.Logger LOG = System.getLogger(LocalOnnxEmbeddingModel.class.getName());
    
    // private static final string mlSite = "https://huggingface.co/";

    private static final Path BASE_PATH = Path.of("models");
    
    private static final Jsonb JSONB = JsonbBuilder.create();

    private final ModelName name;
    private final OnnxBertBiEncoder model;

    

    public static LocalOnnxEmbeddingModel createDefault(ModelName name)
            throws IOException
        {
        LOG.log(Logger.Level.DEBUG, "Loading default embedding model [%s]".formatted(name.name()));

        PoolingConfig config    = JSONB.fromJson(inputStreamFor(name, "config.json"), PoolingConfig.class);
        InputStream   model     = inputStreamFor(name, "model.onnx");
        InputStream   tokenizer = inputStreamFor(name, "tokenizer.json");

        return new LocalOnnxEmbeddingModel(name, new OnnxBertBiEncoder(model, tokenizer, config.mode()));
        }

    public static LocalOnnxEmbeddingModel create(ModelName name)
            throws IOException
        {
        PoolingConfig config    = getPoolingConfig(name);
        InputStream   model     = getModelStream(name);
        InputStream   tokenizer = getTokenizerStream(name);

        return new LocalOnnxEmbeddingModel(name, new OnnxBertBiEncoder(model, tokenizer, config.mode()));
        }

    protected LocalOnnxEmbeddingModel(ModelName name, OnnxBertBiEncoder model)
        {
        this.name  = name;
        this.model = model;
        }

    public ModelName name()
        {
        return name;
        }

    protected OnnxBertBiEncoder model()
        {
        return model;
        }

    public String toString()
        {
        return "LocalOnnxEmbeddingModel{" +
                "modelName=" + name.fullName() +
               '}';
        }

    // ---- helpers ---------------------------------------------------------

    static InputStream getModelStream(ModelName name)
            throws IOException
        {
        Path path = pathTo(name, "model.onnx");
        if (!Files.exists(path))
            {
            fetch(name, path, "onnx/model.onnx", new byte[65536]);
            }

        return Files.newInputStream(path);
        }

    static InputStream getTokenizerStream(ModelName name)
            throws IOException
        {
        Path path = pathTo(name, "tokenizer.json");
        if (!Files.exists(path))
            {
            fetch(name, path, "tokenizer.json", new byte[65536]);
            }

        return Files.newInputStream(path);
        }

    static PoolingConfig getPoolingConfig(ModelName name)
            throws IOException
        {
        Path path = pathTo(name, "config.json");
        if (!Files.exists(path))
            {
            fetch(name, path, "1_Pooling/config.json", new byte[1024]);
            }

        return JSONB.fromJson(Files.newInputStream(path), PoolingConfig.class);
        }

    static InputStream inputStreamFor(ModelName name, String fileName)
        {
        return LocalOnnxEmbeddingModel.class.getResourceAsStream("/models/" + name.fullName() + "/" + fileName);
        }

    static Path pathTo(ModelName modelName, String... path)
        {
        return BASE_PATH
                .resolve(modelName.provider())
                .resolve(Path.of(modelName.name(), path));
        }

    private static void fetch(ModelName modelName, Path path, String uri, byte[] buf)
            throws IOException
        {
            // TODO move to @Inject providerConfig 
            // final MLModelProvider providerConfig;                
            int cbBufferSize = (int) buf.length;
            // final WebTarget mlCommunityTarget = ClientBuilder.newClient().target(providerConfig.getModelUrl());
            final WebTarget mlCommunityTarget = ClientBuilder.newClient().target("https://huggingface.co/");
            String url = "%s/resolve/main/%s".formatted(modelName.fullName(), uri);
            // TODO : what type of MediaType. should i pass to .request()
          
            Response response = mlCommunityTarget.path(url).request().get();
            LOG.log(INFO, "Downloading %s to %s".formatted(url, path));        
            Files.createDirectories(path.getParent());
            if (response.getStatusInfo().getFamily() != Response.Status.Family.SUCCESSFUL) {
                // throw new WebApplicationException(Response.status(response.getStatusInfo().getStatusCode())
                //         .tag("Failed to download files from %s".formatted(providerConfig.getModelUrl()))
                //         .build());
                throw new WebApplicationException(Response.status(response.getStatusInfo().getStatusCode())
                        .tag("Failed to download files from %s".formatted("https://huggingface.co/"))
                        .build());
            }
            try (OutputStream out = Files.newOutputStream(path))
            {
            InputStream in  = response.readEntity(InputStream.class);
            

            int cbRead;
            while ((cbRead = in.read(buf, 0, cbBufferSize)) != -1)
                {
                out.write(buf, 0, cbRead);
                }
            }
            }           
    }