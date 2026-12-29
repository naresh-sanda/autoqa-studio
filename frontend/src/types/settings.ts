export type LlmProvider = 'OPENAI' | 'GEMINI' | 'ANTHROPIC' | 'OLLAMA' | 'MOCK';
export type BrowserType = 'CHROMIUM' | 'FIREFOX' | 'WEBKIT';

export interface SettingsStatusResponse {
  configured: boolean;
  llmProvider: string | null;
  llmModel: string | null;
  hasApiKey: boolean;
}

export interface StudioSettingsResponse {
  llmProvider: string;
  llmModel: string;
  llmBaseUrl: string;
  hasApiKey: boolean;
  maskedApiKey: string;
  defaultTimeoutMs: number;
  defaultBrowser: string;
}

export interface UpdateSettingsRequest {
  llmProvider?: string;
  llmModel?: string;
  llmApiKey?: string;
  llmBaseUrl?: string;
  defaultTimeoutMs?: number;
  defaultBrowser?: string;
}
