import { useEffect, useState } from 'react';
import { BarChart3, CheckCircle2, Wrench, Cpu } from 'lucide-react';
import { apiRequest } from '../../api/client';
import type { ProjectDto } from '../../types/workspace';

interface ProjectAnalyticsDto {
  totalRuns: number;
  passedRuns: number;
  failedRuns: number;
  passRatePercent: number;
  totalHealedSteps: number;
  pendingHealingReviews: number;
  recentLlmCalls: number;
  avgLlmLatencyMs: number;
}

interface AnalyticsDashboardPageProps {
  selectedProject: ProjectDto | null;
}

export function AnalyticsDashboardPage({ selectedProject }: AnalyticsDashboardPageProps) {
  const [stats, setStats] = useState<ProjectAnalyticsDto | null>(null);

  useEffect(() => {
    if (!selectedProject) return;
    void apiRequest<ProjectAnalyticsDto>(`/projects/${selectedProject.id}/analytics`)
      .then(setStats)
      .catch(() => {});
  }, [selectedProject?.id]);

  if (!selectedProject) {
    return (
      <div className="rounded-2xl border border-studio-border bg-studio-panel p-8 text-center text-sm text-slate-400">
        Select a project to inspect quality analytics, self-healing savings, and LLM cost telemetry.
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-white">Quality, Flakiness &amp; LLM Cost Analytics</h1>
        <p className="text-xs text-slate-400 mt-1">
          Real-time execution health, self-healing ROI, and LLM call telemetry for {selectedProject.name}.
        </p>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="rounded-2xl border border-studio-border bg-studio-panel p-5">
          <div className="flex items-center justify-between text-xs text-slate-400">
            <span>Pass Rate</span>
            <CheckCircle2 className="h-4 w-4 text-emerald-400" />
          </div>
          <div className="text-2xl font-bold text-white mt-2">
            {stats ? `${stats.passRatePercent}%` : '—'}
          </div>
          <div className="text-[11px] text-slate-500 mt-1">
            {stats ? `${stats.passedRuns} passed / ${stats.totalRuns} total runs` : 'Loading...'}
          </div>
        </div>

        <div className="rounded-2xl border border-studio-border bg-studio-panel p-5">
          <div className="flex items-center justify-between text-xs text-slate-400">
            <span>Self-Healed Steps</span>
            <Wrench className="h-4 w-4 text-amber-400" />
          </div>
          <div className="text-2xl font-bold text-white mt-2">
            {stats ? stats.totalHealedSteps : '—'}
          </div>
          <div className="text-[11px] text-slate-500 mt-1">
            {stats ? `${stats.pendingHealingReviews} pending review` : ''}
          </div>
        </div>

        <div className="rounded-2xl border border-studio-border bg-studio-panel p-5">
          <div className="flex items-center justify-between text-xs text-slate-400">
            <span>Recent LLM Calls</span>
            <Cpu className="h-4 w-4 text-indigo-400" />
          </div>
          <div className="text-2xl font-bold text-white mt-2">
            {stats ? stats.recentLlmCalls : '—'}
          </div>
          <div className="text-[11px] text-slate-500 mt-1">
            Cached runs execute at $0 LLM cost
          </div>
        </div>

        <div className="rounded-2xl border border-studio-border bg-studio-panel p-5">
          <div className="flex items-center justify-between text-xs text-slate-400">
            <span>Avg LLM Latency</span>
            <BarChart3 className="h-4 w-4 text-sky-400" />
          </div>
          <div className="text-2xl font-bold text-white mt-2">
            {stats ? `${stats.avgLlmLatencyMs}ms` : '—'}
          </div>
          <div className="text-[11px] text-slate-500 mt-1">Audited in llm_audit_logs</div>
        </div>
      </div>
    </div>
  );
}
