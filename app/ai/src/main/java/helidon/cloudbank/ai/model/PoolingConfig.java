package helidon.cloudbank.ai.model;

import dev.langchain4j.model.embedding.PoolingMode;

import jakarta.json.bind.annotation.JsonbProperty;

public record PoolingConfig(

	@JsonbProperty("word_embedding_dimension")
	int dimension,

	@JsonbProperty("pooling_mode_cls_token")
	boolean clsToken,

	@JsonbProperty("pooling_mode_mean_tokens")
	boolean mean
)
	{
	public PoolingMode mode()
		{
		if (clsToken == mean)
			{
			throw new IllegalStateException("Pooling mode must be either Mean or CLS");
			}

		return mean ? PoolingMode.MEAN : PoolingMode.CLS;
		}
	}