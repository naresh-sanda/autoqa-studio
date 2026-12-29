import { useState, type FormEvent } from 'react';
import { KeyRound, Sliders, CheckCircle2, X } from 'lucide-react';
import { updateStudioSettings } from '../../api/settingsApi';
import type { BrowserType, LlmProvider, StudioSettingsResponse } from '../../types/settings';

interface SetupWizardModalProps {
  isOpen: boolean;
  canDismiss: boolean;
  onClose: () => void;
  onSaved: (settings: StudioSettingsResponse) => void;
}

const PROVIDER_MODELS: Record<LlmProvider, string> = {
  OPENAI: 'gpt-4o-mini',
  GEMINI: 'gemini-2.5-flash',
  ANTHROPIC: 'claude-3-5-sonnet-latest',
  OLLAMA: 'llama3.1:8b',
  MOCK: 'mock-deterministic-v1',
};

export function SetupWizardModal({
  isOpen,
  canDismiss,
  onClose,
  onSaved,
}: SetupWizardModalProps) {
  const [provider, setProvider] = useState<LlmProvider>('OPENAI');
  const [model, setModel] = useState(PROVIDER_MODELS.OPENAI);
  const [apiKey, setApiKey] = useState('');
  const [baseUrl, setBaseUrl] = useState('');
  const [browser, setBrowser] = useState<BrowserType>('CHROMIUM');
  const [timeoutMs, setTimeoutMs] = useState(15000);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  if (!isOpen) return null;

  const requiresKey = provider !== 'OLLAMA' && provider !== 'MOCK';

  function handleProviderChange(next: LlmProvider) {
    setProvider(next);
    setModel(PROVIDER_MODELS[next]);
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setError(null);
    setSaving(true);
    try {
      const updated = await updateStudioSettings({
        llmProvider: provider,
        llmModel: model,
        llmApiKey: apiKey || undefined,
        llmBaseUrl: baseUrl,
        defaultBrowser: browser,
        defaultTimeoutMs: timeoutMs,
      });
      onSaved(updated);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to save studio settings');
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 backdrop-blur-sm p-4">
      <div className="w-full max-w-lg rounded-2xl border border-studio-border bg-studio-panel p-6 shadow-2xl">
        <div className="flex items-start justify-between mb-5">
          <div className="flex items-center gap-3">
            <div className="h-9 w-9 rounded-lg bg-indigo-500/20 border border-indigo-400/30 flex items-center justify-center text-indigo-400">
              <Sliders className="h-4 w-4" />
            </div>
            <div>
              <h2 className="text-lg font-semibold text-white">Studio Initial Setup</h2>
              <p className="text-xs text-slate-400">
                Saved directly in MySQL (API keys encrypted with AES-256-GCM — zero static .env needed)
              </p>
            </div>
          </div>
          {canDismiss && (
            <button
              type="button"
              onClick={onClose}
              className="text-slate-400 hover:text-white p-1"
              aria-label="Close setup wizard"
            >
              <X className="h-4 w-4" />
            </button>
          )}
        </div>

        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-300 mb-1">LLM Provider</label>
              <select
                value={provider}
                onChange={(e) => handleProviderChange(e.target.value as LlmProvider)}
                className="w-full rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-sm text-white focus:border-indigo-500 focus:outline-none"
              >
                <option value="OPENAI">OpenAI</option>
                <option value="GEMINI">Google Gemini</option>
                <option value="ANTHROPIC">Anthropic Claude</option>
                <option value="OLLAMA">Ollama (Local)</option>
                <option value="MOCK">Mock (Offline Dev)</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-300 mb-1">Model Name</label>
              <input
                type="text"
                required
                value={model}
                onChange={(e) => setModel(e.target.value)}
                className="w-full rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-sm text-white focus:border-indigo-500 focus:outline-none"
              />
            </div>
          </div>

          {requiresKey && (
            <div>
              <label className="block text-xs font-medium text-slate-300 mb-1">
                LLM API Key (Encrypted at Rest)
              </label>
              <div className="relative">
                <KeyRound className="h-4 w-4 text-slate-500 absolute left-3 top-2.5" />
                <input
                  type="password"
                  required={requiresKey}
                  value={apiKey}
                  onChange={(e) => setApiKey(e.target.value)}
                  placeholder="sk-..."
                  className="w-full rounded-lg bg-slate-900 border border-slate-700 pl-9 pr-3 py-2 text-sm text-white focus:border-indigo-500 focus:outline-none"
                />
              </div>
            </div>
          )}

          {provider === 'OLLAMA' && (
            <div>
              <label className="block text-xs font-medium text-slate-300 mb-1">
                Ollama Base URL
              </label>
              <input
                type="url"
                value={baseUrl}
                onChange={(e) => setBaseUrl(e.target.value)}
                placeholder="http://localhost:11434/v1"
                className="w-full rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-sm text-white focus:border-indigo-500 focus:outline-none"
              />
            </div>
          )}

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-300 mb-1">
                Default Browser
              </label>
              <select
                value={browser}
                onChange={(e) => setBrowser(e.target.value as BrowserType)}
                className="w-full rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-sm text-white focus:border-indigo-500 focus:outline-none"
              >
                <option value="CHROMIUM">Chromium</option>
                <option value="FIREFOX">Firefox</option>
                <option value="WEBKIT">WebKit</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-300 mb-1">
                Step Timeout (ms)
              </label>
              <input
                type="number"
                min={1000}
                max={120000}
                step={1000}
                value={timeoutMs}
                onChange={(e) => setTimeoutMs(Number(e.target.value))}
                className="w-full rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-sm text-white focus:border-indigo-500 focus:outline-none"
              />
            </div>
          </div>

          {error && (
            <div className="rounded-lg border border-rose-500/40 bg-rose-500/10 px-3 py-2 text-xs text-rose-300">
              {error}
            </div>
          )}

          <div className="flex items-center justify-end gap-2 pt-2">
            {canDismiss && (
              <button
                type="button"
                onClick={onClose}
                className="rounded-lg border border-slate-700 px-4 py-2 text-sm text-slate-300 hover:bg-slate-800"
              >
                Cancel
              </button>
            )}
            <button
              type="submit"
              disabled={saving}
              className="inline-flex items-center gap-2 rounded-lg bg-indigo-600 hover:bg-indigo-500 disabled:opacity-60 px-4 py-2 text-sm font-medium text-white"
            >
              <CheckCircle2 className="h-4 w-4" />
              {saving ? 'Encrypting & Saving...' : 'Save Studio Settings'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
