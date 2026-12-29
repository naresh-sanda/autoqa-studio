import { useEffect, useState } from 'react';
import { Wrench, Check, X } from 'lucide-react';
import { decideHealingEvent, listHealingEvents, type HealingEventDto } from '../../api/healingApi';
import type { ProjectDto } from '../../types/workspace';

interface SelfHealingQueuePageProps {
  selectedProject: ProjectDto | null;
}

export function SelfHealingQueuePage({ selectedProject }: SelfHealingQueuePageProps) {
  const [events, setEvents] = useState<HealingEventDto[]>([]);

  async function load() {
    if (!selectedProject) return;
    const data = await listHealingEvents(selectedProject.id);
    setEvents(data);
  }

  useEffect(() => {
    void load().catch(() => {});
  }, [selectedProject?.id]);

  async function handleDecision(id: string, decision: 'APPROVED' | 'REJECTED') {
    const updated = await decideHealingEvent(id, decision);
    setEvents((prev) => prev.map((e) => (e.id === id ? updated : e)));
  }

  if (!selectedProject) {
    return (
      <div className="rounded-2xl border border-studio-border bg-studio-panel p-8 text-center text-sm text-slate-400">
        Select a project to review self-healed locators.
      </div>
    );
  }

  return (
    <div className="space-y-5">
      <div>
        <h1 className="text-xl font-semibold text-white">Self-Healing Locator Governance Queue</h1>
        <p className="text-xs text-slate-400 mt-1">
          Inspect AI-proposed replacement locators side-by-side and approve to promote into canonical test steps.
        </p>
      </div>

      {events.length === 0 ? (
        <div className="rounded-2xl border border-studio-border bg-studio-panel p-8 text-center text-xs text-slate-400">
          No self-healing events recorded yet for {selectedProject.name}.
        </div>
      ) : (
        <div className="space-y-3">
          {events.map((ev) => (
            <div key={ev.id} className="rounded-2xl border border-studio-border bg-studio-panel p-5 space-y-3">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2 text-xs">
                  <Wrench className="h-4 w-4 text-amber-400" />
                  <span className="font-semibold text-white">
                    Confidence {(Number(ev.confidenceScore) * 100).toFixed(0)}%
                  </span>
                  <span className="rounded-full bg-slate-800 px-2 py-0.5 text-[10px] text-slate-300">
                    {ev.approvalStatus}
                  </span>
                </div>
                {ev.approvalStatus === 'PENDING_REVIEW' && (
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => void handleDecision(ev.id, 'APPROVED')}
                      className="inline-flex items-center gap-1 rounded-lg bg-emerald-600 hover:bg-emerald-500 px-3 py-1.5 text-xs text-white"
                    >
                      <Check className="h-3.5 w-3.5" /> Approve &amp; Promote
                    </button>
                    <button
                      type="button"
                      onClick={() => void handleDecision(ev.id, 'REJECTED')}
                      className="inline-flex items-center gap-1 rounded-lg border border-rose-500/40 bg-rose-500/10 px-3 py-1.5 text-xs text-rose-300"
                    >
                      <X className="h-3.5 w-3.5" /> Reject
                    </button>
                  </div>
                )}
              </div>

              <div className="grid grid-cols-1 md:grid-cols-2 gap-3 text-xs font-mono">
                <div className="rounded-lg border border-rose-500/30 bg-rose-500/5 p-3">
                  <div className="text-[10px] text-rose-400 mb-1">OLD ({ev.oldStrategy || 'CSS'})</div>
                  <div className="text-rose-200 break-all">{ev.oldLocator}</div>
                </div>
                <div className="rounded-lg border border-emerald-500/30 bg-emerald-500/5 p-3">
                  <div className="text-[10px] text-emerald-400 mb-1">HEALED ({ev.newStrategy})</div>
                  <div className="text-emerald-200 break-all">{ev.newLocator}</div>
                </div>
              </div>

              <p className="text-xs text-slate-400">{ev.aiReasoning}</p>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
