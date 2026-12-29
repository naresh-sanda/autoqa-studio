import { useEffect, useState, type FormEvent } from 'react';
import { Eye, ShieldCheck, Activity, KeyRound, Plus } from 'lucide-react';
import { apiRequest } from '../../api/client';
import type { ProjectDto } from '../../types/workspace';

interface AuthProfileDto {
  id: string;
  projectId: string;
  name: string;
  roleLabel: string;
  hasStorageState: boolean;
  totpSecretKey: string | null;
}

interface MultiModalAuditsPageProps {
  selectedProject: ProjectDto | null;
}

export function MultiModalAuditsPage({ selectedProject }: MultiModalAuditsPageProps) {
  const [profiles, setProfiles] = useState<AuthProfileDto[]>([]);
  const [name, setName] = useState('Enterprise Admin SSO');
  const [roleLabel, setRoleLabel] = useState('ADMIN');
  const [totpSecretKey, setTotpSecretKey] = useState('ADMIN_TOTP_SEED');

  useEffect(() => {
    if (!selectedProject) return;
    void apiRequest<AuthProfileDto[]>(`/projects/${selectedProject.id}/auth-profiles`)
      .then(setProfiles)
      .catch(() => {});
  }, [selectedProject?.id]);

  async function handleAddProfile(e: FormEvent) {
    e.preventDefault();
    if (!selectedProject) return;
    const created = await apiRequest<AuthProfileDto>(
      `/projects/${selectedProject.id}/auth-profiles`,
      {
        method: 'POST',
        body: JSON.stringify({ name, roleLabel, totpSecretKey }),
      }
    );
    setProfiles((prev) => [...prev, created]);
  }

  if (!selectedProject) {
    return (
      <div className="rounded-2xl border border-studio-border bg-studio-panel p-8 text-center text-sm text-slate-400">
        Select a project to manage Visual Regression, WCAG Accessibility, Web Vitals, and Auth Profiles.
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-white">Multi-Modal QA &amp; Enterprise Auth Profiles</h1>
        <p className="text-xs text-slate-400 mt-1">
          Visual Regression baselines, WCAG 2.1 AA axe-core audits, Core Web Vitals SLAs, and reusable encrypted storageState + TOTP MFA profiles.
        </p>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <div className="rounded-2xl border border-studio-border bg-studio-panel p-5">
          <Eye className="h-5 w-5 text-indigo-400 mb-2" />
          <div className="text-sm font-semibold text-white">Visual Regression Engine</div>
          <p className="text-xs text-slate-400 mt-1">
            Per-viewport baseline comparison with dynamic masking and pixel-diff highlight overlays.
          </p>
        </div>
        <div className="rounded-2xl border border-studio-border bg-studio-panel p-5">
          <ShieldCheck className="h-5 w-5 text-emerald-400 mb-2" />
          <div className="text-sm font-semibold text-white">WCAG 2.1 AA (axe-core)</div>
          <p className="text-xs text-slate-400 mt-1">
            Automated accessibility audits enforcing zero critical violations per custom rule pack.
          </p>
        </div>
        <div className="rounded-2xl border border-studio-border bg-studio-panel p-5">
          <Activity className="h-5 w-5 text-sky-400 mb-2" />
          <div className="text-sm font-semibold text-white">Core Web Vitals &amp; SLAs</div>
          <p className="text-xs text-slate-400 mt-1">
            Tracks LCP, FCP, TTFB, CLS, and API p95 latency against project performance budgets.
          </p>
        </div>
      </div>

      <div className="rounded-2xl border border-studio-border bg-studio-panel p-5 space-y-4">
        <div className="flex items-center gap-2 text-sm font-semibold text-white">
          <KeyRound className="h-4 w-4 text-amber-400" /> Enterprise Auth &amp; RBAC Profiles (storageState + TOTP MFA)
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div className="space-y-2">
            {profiles.map((p) => (
              <div key={p.id} className="rounded-xl border border-slate-800 bg-slate-900/60 p-3 text-xs">
                <div className="flex justify-between">
                  <span className="font-semibold text-white">{p.name}</span>
                  <span className="rounded bg-indigo-500/20 px-2 py-0.5 text-[10px] text-indigo-300">
                    {p.roleLabel}
                  </span>
                </div>
                <div className="text-[11px] text-slate-400 mt-1">
                  TOTP Key: <span className="font-mono text-emerald-300">{p.totpSecretKey || 'None'}</span> •
                  storageState: {p.hasStorageState ? 'Encrypted' : 'Dynamic Login'}
                </div>
              </div>
            ))}
            {profiles.length === 0 && (
              <div className="text-xs text-slate-500">No auth profiles created yet.</div>
            )}
          </div>

          <form onSubmit={handleAddProfile} className="space-y-2.5">
            <input
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="Profile name (e.g. Workday Admin SSO)"
              className="w-full rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs text-white"
              required
            />
            <div className="grid grid-cols-2 gap-2">
              <input
                value={roleLabel}
                onChange={(e) => setRoleLabel(e.target.value)}
                placeholder="Role (ADMIN, VIEWER)"
                className="rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs text-white"
              />
              <input
                value={totpSecretKey}
                onChange={(e) => setTotpSecretKey(e.target.value)}
                placeholder="Secret key for TOTP"
                className="rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs font-mono text-emerald-300"
              />
            </div>
            <button
              type="submit"
              className="inline-flex items-center gap-1.5 rounded-lg bg-indigo-600 hover:bg-indigo-500 px-4 py-2 text-xs font-medium text-white"
            >
              <Plus className="h-3.5 w-3.5" /> Add Auth Profile
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}
