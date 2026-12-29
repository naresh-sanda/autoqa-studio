import { useEffect, useState, type FormEvent } from 'react';
import { FolderKanban, Globe, KeyRound, Plus, ShieldCheck } from 'lucide-react';
import {
  createEnvironment,
  createProject,
  listEnvironments,
  listSecrets,
  upsertSecret,
} from '../../api/workspaceApi';
import type { EnvironmentDto, ProjectDto, SecretMetadataDto } from '../../types/workspace';

interface ProjectsVaultPageProps {
  projects: ProjectDto[];
  selectedProject: ProjectDto | null;
  onSelectProject: (project: ProjectDto) => void;
  onProjectCreated: (project: ProjectDto) => void;
}

export function ProjectsVaultPage({
  projects,
  selectedProject,
  onSelectProject,
  onProjectCreated,
}: ProjectsVaultPageProps) {
  const [name, setName] = useState('');
  const [globalRules, setGlobalRules] = useState(
    'Prefer data-testid or ARIA role locators. Wait for spinners before assertions.'
  );
  const [envs, setEnvs] = useState<EnvironmentDto[]>([]);
  const [secrets, setSecrets] = useState<SecretMetadataDto[]>([]);
  const [envName, setEnvName] = useState('QA');
  const [baseUrl, setBaseUrl] = useState('https://demo.playwright.dev/todomvc');
  const [secretKey, setSecretKey] = useState('');
  const [secretValue, setSecretValue] = useState('');
  const [message, setMessage] = useState<string | null>(null);

  useEffect(() => {
    if (!selectedProject) return;
    void Promise.all([listEnvironments(selectedProject.id), listSecrets(selectedProject.id)])
      .then(([e, s]) => {
        setEnvs(e);
        setSecrets(s);
      })
      .catch(() => {});
  }, [selectedProject]);

  async function handleCreateProject(e: FormEvent) {
    e.preventDefault();
    if (!name.trim()) return;
    const created = await createProject({ name, globalRules, appType: 'HYBRID' });
    setName('');
    onProjectCreated(created);
    setMessage(`Created project "${created.name}"`);
  }

  async function handleAddEnv(e: FormEvent) {
    e.preventDefault();
    if (!selectedProject || !envName.trim() || !baseUrl.trim()) return;
    const created = await createEnvironment(selectedProject.id, {
      name: envName,
      baseUrl,
      isDefault: envs.length === 0,
    });
    setEnvs((prev) => [...prev, created]);
    setMessage(`Added environment ${created.name}`);
  }

  async function handleSaveSecret(e: FormEvent) {
    e.preventDefault();
    if (!selectedProject || !secretKey.trim() || !secretValue.trim()) return;
    const saved = await upsertSecret(selectedProject.id, { secretKey, secretValue });
    setSecrets((prev) => [...prev.filter((s) => s.id !== saved.id), saved]);
    setSecretKey('');
    setSecretValue('');
    setMessage(`Encrypted secret {{secret.${saved.secretKey}}} saved with AES-256-GCM`);
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-xl font-semibold text-white">Projects, Environments &amp; Secret Vault</h1>
          <p className="text-xs text-slate-400 mt-1">
            Configure target SaaS applications, natural-language global rules, and AES-256-GCM encrypted credentials.
          </p>
        </div>
        {message && (
          <span className="rounded-lg border border-emerald-500/30 bg-emerald-500/10 px-3 py-1.5 text-xs text-emerald-300">
            {message}
          </span>
        )}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-5">
        {/* Create & Select Project */}
        <div className="rounded-2xl border border-studio-border bg-studio-panel p-5 space-y-4">
          <div className="flex items-center gap-2 text-sm font-semibold text-white">
            <FolderKanban className="h-4 w-4 text-indigo-400" />
            Projects ({projects.length})
          </div>

          <div className="space-y-1.5 max-h-44 overflow-y-auto">
            {projects.map((p) => (
              <button
                key={p.id}
                type="button"
                onClick={() => onSelectProject(p)}
                className={`w-full text-left rounded-lg px-3 py-2 text-xs border transition ${
                  selectedProject?.id === p.id
                    ? 'border-indigo-500 bg-indigo-500/15 text-white'
                    : 'border-slate-800 bg-slate-900/60 text-slate-300 hover:border-slate-700'
                }`}
              >
                <div className="font-medium">{p.name}</div>
                <div className="text-[11px] text-slate-400 mt-0.5">
                  {p.appType} • {p.defaultBrowser} • Self-Heal {p.autoHealEnabled ? 'ON' : 'OFF'}
                </div>
              </button>
            ))}
          </div>

          <form onSubmit={handleCreateProject} className="space-y-2.5 pt-2 border-t border-slate-800">
            <input
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="New project name (e.g., Enterprise CRM)"
              className="w-full rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs text-white"
              required
            />
            <textarea
              value={globalRules}
              onChange={(e) => setGlobalRules(e.target.value)}
              rows={2}
              placeholder="Project-level natural language global rules..."
              className="w-full rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs text-white"
            />
            <button
              type="submit"
              className="w-full inline-flex items-center justify-center gap-1.5 rounded-lg bg-indigo-600 hover:bg-indigo-500 py-2 text-xs font-medium text-white"
            >
              <Plus className="h-3.5 w-3.5" /> Create Project
            </button>
          </form>
        </div>

        {/* Environments */}
        <div className="rounded-2xl border border-studio-border bg-studio-panel p-5 space-y-4">
          <div className="flex items-center gap-2 text-sm font-semibold text-white">
            <Globe className="h-4 w-4 text-sky-400" />
            Environments {selectedProject ? `— ${selectedProject.name}` : ''}
          </div>

          <div className="space-y-2 max-h-44 overflow-y-auto">
            {envs.map((env) => (
              <div
                key={env.id}
                className="rounded-lg border border-slate-800 bg-slate-900/60 px-3 py-2 text-xs"
              >
                <div className="font-medium text-white">{env.name}</div>
                <div className="text-[11px] text-slate-400 truncate">{env.baseUrl}</div>
              </div>
            ))}
            {selectedProject && envs.length === 0 && (
              <div className="text-xs text-slate-500">No environments configured yet.</div>
            )}
          </div>

          {selectedProject && (
            <form onSubmit={handleAddEnv} className="space-y-2.5 pt-2 border-t border-slate-800">
              <input
                value={envName}
                onChange={(e) => setEnvName(e.target.value)}
                placeholder="DEV / QA / STAGING / PROD"
                className="w-full rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs text-white"
                required
              />
              <input
                value={baseUrl}
                onChange={(e) => setBaseUrl(e.target.value)}
                placeholder="https://app.example.com"
                className="w-full rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs text-white"
                required
              />
              <button
                type="submit"
                className="w-full inline-flex items-center justify-center gap-1.5 rounded-lg bg-sky-600 hover:bg-sky-500 py-2 text-xs font-medium text-white"
              >
                <Plus className="h-3.5 w-3.5" /> Add Environment
              </button>
            </form>
          )}
        </div>

        {/* Encrypted Secret Vault */}
        <div className="rounded-2xl border border-studio-border bg-studio-panel p-5 space-y-4">
          <div className="flex items-center gap-2 text-sm font-semibold text-white">
            <KeyRound className="h-4 w-4 text-emerald-400" />
            Encrypted Secret Vault
          </div>

          <div className="space-y-2 max-h-44 overflow-y-auto">
            {secrets.map((s) => (
              <div
                key={s.id}
                className="flex items-center justify-between rounded-lg border border-slate-800 bg-slate-900/60 px-3 py-2 text-xs"
              >
                <div>
                  <div className="font-mono text-emerald-300">{`{{secret.${s.secretKey}}}`}</div>
                  <div className="text-[11px] text-slate-500">v{s.keyVersion} • AES-256-GCM</div>
                </div>
                <span className="font-mono text-slate-400">{s.maskedValue}</span>
              </div>
            ))}
            {selectedProject && secrets.length === 0 && (
              <div className="text-xs text-slate-500">No secrets stored yet.</div>
            )}
          </div>

          {selectedProject && (
            <form onSubmit={handleSaveSecret} className="space-y-2.5 pt-2 border-t border-slate-800">
              <input
                value={secretKey}
                onChange={(e) => setSecretKey(e.target.value)}
                placeholder="SECRET_KEY (e.g., SAAS_PASSWORD)"
                className="w-full rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs font-mono text-white"
                required
              />
              <input
                type="password"
                value={secretValue}
                onChange={(e) => setSecretValue(e.target.value)}
                placeholder="Plaintext value (write-only, never shown again)"
                className="w-full rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs text-white"
                required
              />
              <button
                type="submit"
                className="w-full inline-flex items-center justify-center gap-1.5 rounded-lg bg-emerald-600 hover:bg-emerald-500 py-2 text-xs font-medium text-white"
              >
                <ShieldCheck className="h-3.5 w-3.5" /> Encrypt &amp; Store Secret
              </button>
            </form>
          )}
        </div>
      </div>
    </div>
  );
}
