import { useEffect, useState, type FormEvent } from 'react';
import { CalendarClock, Webhook, Plus, Pause, Play } from 'lucide-react';
import { apiRequest } from '../../api/client';
import { listEnvironments, listSuites } from '../../api/workspaceApi';
import type { EnvironmentDto, ProjectDto, TestSuiteDto } from '../../types/workspace';

interface ScheduleDto {
  id: string;
  suiteId: string;
  environmentId: string;
  cronExpression: string;
  timezone: string;
  browser: string;
  enabled: boolean;
}

interface SchedulesCiPageProps {
  selectedProject: ProjectDto | null;
}

export function SchedulesCiPage({ selectedProject }: SchedulesCiPageProps) {
  const [schedules, setSchedules] = useState<ScheduleDto[]>([]);
  const [suites, setSuites] = useState<TestSuiteDto[]>([]);
  const [envs, setEnvs] = useState<EnvironmentDto[]>([]);
  const [suiteId, setSuiteId] = useState('');
  const [envId, setEnvId] = useState('');
  const [cron, setCron] = useState('0 0 2 * * *');

  useEffect(() => {
    if (!selectedProject) return;
    void Promise.all([
      apiRequest<ScheduleDto[]>(`/projects/${selectedProject.id}/schedules`),
      listSuites(selectedProject.id),
      listEnvironments(selectedProject.id),
    ]).then(([sc, su, en]) => {
      setSchedules(sc);
      setSuites(su);
      setEnvs(en);
      if (su[0]) setSuiteId(su[0].id);
      if (en[0]) setEnvId(en[0].id);
    });
  }, [selectedProject?.id]);

  async function handleCreate(e: FormEvent) {
    e.preventDefault();
    if (!selectedProject || !suiteId || !envId) return;
    const created = await apiRequest<ScheduleDto>(`/projects/${selectedProject.id}/schedules`, {
      method: 'POST',
      body: JSON.stringify({ suiteId, environmentId: envId, cronExpression: cron, browser: 'CHROMIUM' }),
    });
    setSchedules((prev) => [created, ...prev]);
  }

  async function handleToggle(id: string) {
    const updated = await apiRequest<ScheduleDto>(`/schedules/${id}/toggle`, { method: 'PATCH' });
    setSchedules((prev) => prev.map((s) => (s.id === id ? updated : s)));
  }

  if (!selectedProject) {
    return (
      <div className="rounded-2xl border border-studio-border bg-studio-panel p-8 text-center text-sm text-slate-400">
        Select a project to manage Cron Schedules and CI/CD Webhooks.
      </div>
    );
  }

  const ciSnippet = `curl -X POST http://localhost:8080/api/v1/webhooks/ci/trigger \\
  -H "Authorization: Bearer $AUTOQA_TOKEN" \\
  -H "Content-Type: application/json" \\
  -d '{"projectId":"${selectedProject.id}","suiteId":"${suiteId || '<SUITE_ID>'}","environmentId":"${envId || '<ENV_ID>'}","gitBranch":"main"}'`;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-white">Cron Schedules &amp; CI/CD Webhooks</h1>
        <p className="text-xs text-slate-400 mt-1">
          Automate nightly regression runs and trigger release gates from GitHub Actions, GitLab CI, or Jenkins.
        </p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
        <div className="rounded-2xl border border-studio-border bg-studio-panel p-5 space-y-4">
          <div className="flex items-center gap-2 text-sm font-semibold text-white">
            <CalendarClock className="h-4 w-4 text-indigo-400" /> Scheduled Regression Runs
          </div>

          <form onSubmit={handleCreate} className="grid grid-cols-2 gap-2.5">
            <select
              value={suiteId}
              onChange={(e) => setSuiteId(e.target.value)}
              className="rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs text-white"
            >
              {suites.map((s) => (
                <option key={s.id} value={s.id}>{s.name}</option>
              ))}
            </select>
            <select
              value={envId}
              onChange={(e) => setEnvId(e.target.value)}
              className="rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs text-white"
            >
              {envs.map((env) => (
                <option key={env.id} value={env.id}>{env.name}</option>
              ))}
            </select>
            <input
              value={cron}
              onChange={(e) => setCron(e.target.value)}
              placeholder="Cron expression (e.g. 0 0 2 * * *)"
              className="rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs font-mono text-emerald-300"
              required
            />
            <button
              type="submit"
              className="inline-flex items-center justify-center gap-1.5 rounded-lg bg-indigo-600 hover:bg-indigo-500 text-xs font-medium text-white"
            >
              <Plus className="h-3.5 w-3.5" /> Add Schedule
            </button>
          </form>

          <div className="space-y-2">
            {schedules.map((sc) => (
              <div key={sc.id} className="flex items-center justify-between rounded-xl border border-slate-800 bg-slate-900/60 px-3 py-2 text-xs">
                <div>
                  <div className="font-mono text-emerald-300">{sc.cronExpression}</div>
                  <div className="text-[11px] text-slate-400">{sc.browser} • {sc.timezone}</div>
                </div>
                <button
                  type="button"
                  onClick={() => void handleToggle(sc.id)}
                  className="inline-flex items-center gap-1 rounded-lg border border-slate-700 px-2.5 py-1 text-xs text-slate-200 hover:bg-slate-800"
                >
                  {sc.enabled ? <Pause className="h-3 w-3" /> : <Play className="h-3 w-3" />}
                  {sc.enabled ? 'Pause' : 'Resume'}
                </button>
              </div>
            ))}
          </div>
        </div>

        <div className="rounded-2xl border border-studio-border bg-studio-panel p-5 space-y-3">
          <div className="flex items-center gap-2 text-sm font-semibold text-white">
            <Webhook className="h-4 w-4 text-emerald-400" /> CI/CD Webhook Trigger (GitHub Actions / Jenkins)
          </div>
          <pre className="rounded-xl bg-slate-950 border border-slate-800 p-4 text-[11px] font-mono text-emerald-300 overflow-x-auto">
            {ciSnippet}
          </pre>
          <p className="text-xs text-slate-400">
            Export JUnit XML after completion via{' '}
            <code className="text-indigo-300">GET /api/v1/runs/&lt;runId&gt;/junit.xml</code>.
          </p>
        </div>
      </div>
    </div>
  );
}
