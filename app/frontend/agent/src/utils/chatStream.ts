import endent from 'endent';
import {
  createParser,
  ParsedEvent,
  ReconnectInterval,
} from 'eventsource-parser';

const createPrompt = (inputCode: string) => {
  const data = (inputCode: string) => {
    return endent`${inputCode}`;
  };

  if (inputCode) {
    return data(inputCode);
  }
};

export const CoherenceAIStream = async (
    chatId: string,
    system: string,
    inputCode: string,
) => {
  // const baseUrl = process.env.COHERENCE_AI_URL || 'http://localhost:7001';
  const baseUrl = process.env.CLOUDBANK_AI_URL || 'http://cloudbank.129.80.21.146.nip.io';
  const res = await fetch(`${baseUrl}/api/chat/${chatId}`, {
    headers: {
      'Content-Type': 'application/json',
    },
    method: 'POST',
    body: JSON.stringify({
      context: system,
      question: inputCode
    }),
  });

  const decoder = new TextDecoder()
  const reader = res.body?.getReader()

  if (reader === undefined || res.status !== 200) {
    const statusText = res.statusText;
    const result = await res.body?.getReader().read();
    throw new Error(
      `CoherenceAI API returned an error: ${
        decoder.decode(result?.value) || statusText
      }`,
    );
  }

  const stream = new ReadableStream({
    async start(controller) {
      while (true)
        {
        const {done, value} = await reader.read();

        // When no more data needs to be consumed, break the reading
        if (done)
          {
          break;
          }

        // Enqueue the next data chunk into our target stream
        controller.enqueue(value);
        }

      // Close the stream
      controller.close();
      //reader.releaseLock();
    },
  });

  return stream;
};

export const OpenAIStream = async (
    system: string,
    inputCode: string,
    model: string,
    key: string | undefined,
) => {
  const messages = [
    { role: 'system', content: system },
    { role: 'user', content: createPrompt(inputCode) }
  ];

  const res = await fetch(`https://api.openai.com/v1/chat/completions`, {
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${key || process.env.NEXT_PUBLIC_OPENAI_API_KEY}`,
    },
    method: 'POST',
    body: JSON.stringify({
                           model,
                           messages,
                           //temperature: 0.3,
                           stream: true,
                         }),
  });

  const encoder = new TextEncoder();
  const decoder = new TextDecoder();

  if (res.status !== 200) {
  const statusText = res.statusText;
  const result = await res.body?.getReader().read();
  throw new Error(
      `OpenAI API returned an error: ${
          decoder.decode(result?.value) || statusText
      }`,
  );
  }

  const stream = new ReadableStream({
                                      async start(controller) {
                                      const onParse = (event: ParsedEvent | ReconnectInterval) => {
                                        if (event.type === 'event') {
                                        const data = event.data;

                                        if (data === '[DONE]') {
                                        controller.close();
                                        return;
                                        }

                                        try {
                                        const json = JSON.parse(data);
                                        const text = json.choices[0].delta.content;
                                        const queue = encoder.encode(text);
                                        controller.enqueue(queue);
                                        } catch (e) {
                                        controller.error(e);
                                        }
                                        }
                                      };

                                      const parser = createParser(onParse);

                                      for await (const chunk of res.body as any) {
                                      parser.feed(decoder.decode(chunk));
                                      }
                                      },
                                    });

  return stream;
};
