import { ChatBody } from '@/types/types';
import { CoherenceAIStream, OpenAIStream } from '@/utils/chatStream';

export const runtime = 'edge';

export async function POST(req: Request): Promise<Response> {
  try {
    const { chatId, context, inputCode, model, apiKey } = (await req.json()) as ChatBody;

    const systemMessages: {[index: string]: string} = {
      coherence: "You are Oracle Coherence expert. When asked a question, provide a detailed, step-by-step answer. "
                  + "Unless explicitly asked differently, assume that all questions are related to the Java version of Coherence.",
      wls:       "You are Oracle WebLogic Server expert. When asked a question, provide a detailed, step-by-step answer. ",
      db:        "You are Oracle Database expert. When asked a question, provide a detailed, step-by-step answer. ",
      generic:   "You are Oracle Coherence, WebLogic Server, and Database expert. When asked a question, provide a detailed, step-by-step answer. ",
    }
    const system = systemMessages[context || "generic"];

    const stream = model === 'coherence-ai'
                   ? await CoherenceAIStream(chatId, system, inputCode)
                   : await OpenAIStream(system, inputCode, model, apiKey);

    return new Response(stream);
  } catch (error) {
    console.error(error);
    return new Response('Error', { status: 500 });
  }
}
