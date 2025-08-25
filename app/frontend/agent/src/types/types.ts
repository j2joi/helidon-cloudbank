export type OpenAIModel = 'gpt-3.5-turbo' | 'gpt-4o' | 'coherence-ai';

export interface ChatBody {
  chatId: string;
  context: string;
  inputCode: string;
  model: OpenAIModel;
  apiKey?: string | undefined;
}
