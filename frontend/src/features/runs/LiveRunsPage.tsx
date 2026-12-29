import { useEffect, useState } from 'react';
import { Play, Radio, CheckCircle2, XCircle, Wrench, Sparkles } from 'lucide-react';
import { getRunDetail, getRunStreamUrl, listRuns, triggerRun } from '../../api/runsApi';
import { listEnvironments, listSuites } from '../../api/workspaceApi';
import type { LiveRunEvent, RunDetailResponse, TestRunDto } from '../../types/runs';
import type { EnvironmentDto, ProjectDto, TestSuiteDto } from '../../types/workspace';

interface LiveRunsPageProps {
  selectedProject: ProjectDto | null;
}

export function LiveRunsPage({ selectedProject }: LiveRunsPageProps) {
  const [runs, setRuns] = useState<TestRunDto[]>([]);
  const [suites, setSuites] = useState<TestSuiteDto[]>([]);
  const [envs, setEnvs] = useState<EnvironmentDto[]>([]);
  const [suiteId, setSuiteId] = useState('');
  const [envId, setEnvId] = useState('');
  const [browser, setBrowser] = useState('CHROMIUM');
  const [datasetOverride, setDatasetOverride] = useState('');
  const [activeDetail, setActiveDetail] = useState<RunDetailResponse | null>(null);
  const [liveEvents, setLiveEvents] = useState<LiveRunEvent[]>([]);

  useEffect(() => {
    if (!selectedProject) return;
    void Promise.all([
      listRuns(selectedProject.id),
      listSuites(selectedProject.id),
      listEnvironments(selectedProject.id),
    ]).then(([r, s, e]) => {
      setRuns(r);
      setSuites(s);
      setEnvs(e);
      if (s[0]) setSuiteId(s[0].id);
      if (e[0]) setEnvId(e[0].id);
    });
  }, [selectedProject?.id]);

  async function handleRunSuite() {
    if (!selectedProject || !suiteId || !envId) return;
    setLiveEvents([]);
    const run = await triggerRun({
      projectId: selectedProject.id,
      suiteId,
      environmentId: envId,
      browser,
      datasetOverrideJson: datasetOverride.trim() || undefined,
    });
    setRuns((prev) => [run, ...prev]);
    subscribeToRun(run.id);
  }

  function subscribeToRun(runId: string) {
    const source = new EventSource(getRunStreamUrl(runId));
    const push = (e: MessageEvent) => {
      try {
        const parsed = JSON.parse(e.data) as LiveRunEvent;
        setLiveEvents((prev) => [...prev, parsed]);
        if (parsed.eventType === 'RUN_COMPLETED') {
          source.close();
          void getRunDetail(runId).then(setActiveDetail);
          if (selectedProject) void listRuns(selectedProject.id).then(setRuns);
        }
      } catch {
        // ignore malformed chunk
      }
    };
    ['RUN_STARTED', 'STEP_PASSED', 'STEP_HEALED', 'STEP_FAILED', 'RUN_COMPLETED'].forEach((evt) =>
      source.addEventListener(evt, push as EventListener)
    );
    source.onerror = () => source.close();
  }

  if (!selectedProject) {
    return (
      <div className="rounded-2xl border border-studio-border bg-studio-panel p-8 text-center text-sm text-slate-400">
        Select a project first to trigger and monitor live test runs.
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="rounded-2xl border border-studio-border bg-studio-panel p-5 flex flex-wrap items-end gap-3">
        <div className="min-w-[180px] flex-1">
          <label className="block text-[11px] text-slate-400 mb-1">Test Suite</label>
          <select
            value={suiteId}
            onChange={(e) => setSuiteId(e.target.value)}
            className="w-full rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs text-white"
          >
            {suites.map((s) => (
              <option key={s.id} value={s.id}>
                {s.name}
              </option>
            ))}
          </select>
        </div>
        <div className="min-w-[140px]">
          <label className="block text-[11px] text-slate-400 mb-1">Environment</label>
          <select
            value={envId}
            onChange={(e) => setEnvId(e.target.value)}
            className="w-full rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs text-white"
          >
            {envs.map((env) => (
              <option key={env.id} value={env.id}>
                {env.name}
              </option>
            ))}
          </select>
        </div>
        <div className="min-w-[130px]">
          <label className="block text-[11px] text-slate-400 mb-1">Browser</label>
          <select
            value={browser}
            onChange={(e) => setBrowser(e.target.value)}
            className="w-full rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs text-white"
          >
            <option value="CHROMIUM">Chromium</option>
            <option value="FIREFOX">Firefox</option>
            <option value="WEBKIT">WebKit</option>
          </select>
        </div>
        <div className="min-w-[200px] flex-1">
          <label className="block text-[11px] text-slate-400 mb-1">Dataset Override JSON (optional)</label>
          <input
            value={datasetOverride}
            onChange={(e) => setDatasetOverride(e.target.value)}
            placeholder='{"userEmail":"alt@example.com"}'
            className="w-full rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs font-mono text-emerald-300"
          />
        </div>
        <button
          type="button"
          onClick={() => void handleRunSuite()}
          className="inline-flex items-center gap-2 rounded-lg bg-emerald-600 hover:bg-emerald-500 px-4 py-2 text-xs font-medium text-white"
        >
          <Play className="h-3.5 w-3.5" /> Execute Suite
        </button>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
        {/* Run History */}
        <div className="lg:col-span-5 rounded-2xl border border-studio-border bg-studio-panel p-4 space-y-2">
          <div className="text-sm font-semibold text-white mb-2">Recent Runs ({runs.length})</div>
          {runs.map((r) => (
            <button
              key={r.id}
              type="button"
              onClick={() => void getRunDetail(r.id).then(setActiveDetail)}
              className="w-full text-left rounded-xl border border-slate-800 bg-slate-900/60 hover:border-indigo-500/40 p-3 text-xs space-y-1"
            >
              <div className="flex items-center justify-between">
                <span className="font-mono text-slate-300">{r.id.slice(0, 8)}</span>
                <span
                  className={`rounded-full px-2 py-0.5 text-[10px] font-medium ${
                    r.status === 'PASSED'
                      ? 'bg-emerald-500/15 text-emerald-300'
                      : r.status === 'FAILED'
                        ? 'bg-rose-500/15 text-rose-300'
                        : 'bg-amber-500/15 text-amber-300'
                  }`}
                >
                  {r.status}
                </span>
              </div>
              <div className="text-[11px] text-slate-400">
                {r.browser} • {r.passedCases}/{r.totalCases} passed • {r.healedSteps} healed •{' '}
                {r.durationMs ? `${r.durationMs}ms` : 'running'}
              </div>
            </button>
          ))}
        </div>

        {/* Live SSE Console & Run Inspector */}
        <div className="lg:col-span-7 rounded-2xl border border-studio-border bg-studio-panel p-5 space-y-4">
          <div className="flex items-center gap-2 text-sm font-semibold text-white">
            <Radio className="h-4 w-4 text-emerald-400" /> Live SSE Stream &amp; Run Inspector
          </div>

          {liveEvents.length > 0 && (
            <div className="rounded-xl bg-slate-950 border border-slate-800 p-3 max-h-48 overflow-y-auto space-y-1 font-mono text-[11px]">
              {liveEvents.map((ev, i) => (
                <div key={i} className="flex items-center gap-2">
                  <span className="text-slate-500">{ev.eventType}</span>
                  <span className="text-slate-200">{ev.message}</span>
                </div>
              ))}
            </div>
          )}

          {activeDetail && (
            <div className="space-y-3">
              {activeDetail.results.map((res) => (
                <div key={res.id} className="rounded-xl border border-slate-800 bg-slate-900/60 p-4 space-y-2.5">
                  <div className="flex items-center justify-between text-xs">
                    <span className="font-semibold text-white">Case {res.testCaseId.slice(0, 8)}</span>
                    <span className="text-slate-400">{res.status} • {res.durationMs}ms</span>
                  </div>

                  {res.aiTriageSummary && (
                    <div className="rounded-lg border border-indigo-500/30 bg-indigo-500/10 p-3 text-xs space-y-1">
                      <div className="flex items-center gap-1.5 font-semibold text-indigo-300">
                        <Sparkles className="h-3.5 w-3.5" /> AI Triage: {res.aiTriageCategory}
                      </div>
                      <p className="text-slate-300">{res.aiTriageSummary}</p>
                      {res.aiSuggestedFix && (
                        <p className="text-emerald-300 text-[11px]">Suggested Fix: {res.aiSuggestedFix}</p>
                      )}
                    </div>
                  )}

                  <div className="space-y-1">
                    {res.steps.map((st) => (
                      <div key={st.id} className="flex items-center justify-between text-xs py-1 border-t border-slate-800/70">
                        <span className="flex items-center gap-2">
                          {st.status === 'PASSED' && <CheckCircle2 className="h-3.5 w-3.5 text-emerald-400" />}
                          {st.status === 'HEALED' && <Wrench className="h-3.5 w-3.5 text-amber-400" />}
                          {st.status === 'FAILED' && <XCircle className="h-3.5 w-3.5 text-rose-400" />}
                          <span>Step #{st.stepOrder}</span>
                          {st.effectiveLocator && (
                            <span className="font-mono text-[11px] text-slate-400">{st.effectiveLocator}</span>
                          )}
                        </span>
                        <span className="text-[11px] text-slate-500">{st.durationMs}ms</span>
                      </div>
                    ))}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
