import { useEffect, useState } from 'react';
import {
  Sparkles,
  FolderKanban,
  FlaskConical,
  Shield,
  Play,
  Wrench,
  Eye,
  CalendarClock,
  BarChart3,
  Settings,
  LogOut,
  CheckCircle2,
  AlertTriangle,
} from 'lucide-react';
import { listProjects } from '../api/workspaceApi';
import { ProjectsVaultPage } from '../features/projects/ProjectsVaultPage';
import { RulesStudioPage } from '../features/rules/RulesStudioPage';
import { TestStudioPage } from '../features/studio/TestStudioPage';
import { LiveRunsPage } from '../features/runs/LiveRunsPage';
import { SelfHealingQueuePage } from '../features/healing/SelfHealingQueuePage';
import { MultiModalAuditsPage } from '../features/visual/MultiModalAuditsPage';
import { SchedulesCiPage } from '../features/schedules/SchedulesCiPage';
import { AnalyticsDashboardPage } from '../features/analytics/AnalyticsDashboardPage';
import type { UserProfile } from '../types/auth';
import type { SettingsStatusResponse } from '../types/settings';
import type { ProjectDto } from '../types/workspace';

interface AppShellProps {
  user: UserProfile;
  settingsStatus: SettingsStatusResponse | null;
  onOpenSettings: () => void;
  onLogout: () => void;
}

type ActiveTab = 'projects' | 'rules' | 'studio' | 'runs' | 'healing' | 'visual' | 'schedules' | 'analytics';

const NAV_ITEMS: Array<{
  id: ActiveTab;
  label: string;
  icon: typeof FlaskConical;
  badge?: string;
  ready: boolean;
}> = [
  { id: 'projects', label: 'Projects & Vault', icon: FolderKanban, ready: true },
  { id: 'rules', label: 'Custom Rules', icon: Shield, ready: true },
  { id: 'studio', label: 'Test Studio', icon: FlaskConical, ready: true },
  { id: 'runs', label: 'Live Runs (SSE)', icon: Play, ready: true },
  { id: 'healing', label: 'Self-Healing Queue', icon: Wrench, ready: true },
  { id: 'visual', label: 'Visual & A11y Audits', icon: Eye, ready: true },
  { id: 'schedules', label: 'Schedules & CI/CD', icon: CalendarClock, ready: true },
  { id: 'analytics', label: 'Analytics & Flakes', icon: BarChart3, ready: true },
];

export function AppShell({ user, settingsStatus, onOpenSettings, onLogout }: AppShellProps) {
  const [activeTab, setActiveTab] = useState<ActiveTab>('projects');
  const [projects, setProjects] = useState<ProjectDto[]>([]);
  const [selectedProject, setSelectedProject] = useState<ProjectDto | null>(null);

  useEffect(() => {
    void listProjects()
      .then((items) => {
        setProjects(items);
        if (items.length > 0) setSelectedProject(items[0]);
      })
      .catch(() => {});
  }, []);

  return (
    <div className="min-h-screen flex bg-studio-bg text-slate-100">
      {/* Sidebar */}
      <aside className="w-64 border-r border-studio-border bg-studio-panel flex flex-col">
        <div className="px-5 py-4 border-b border-studio-border flex items-center gap-3">
          <div className="h-8 w-8 rounded-lg bg-indigo-500/20 border border-indigo-400/30 flex items-center justify-center text-indigo-400">
            <Sparkles className="h-4 w-4" />
          </div>
          <div>
            <div className="text-sm font-semibold text-white">AutoQA Studio</div>
            <div className="text-[11px] text-slate-400 truncate max-w-[160px]">
              {user.tenantName}
            </div>
          </div>
        </div>

        <nav className="flex-1 p-3 space-y-1">
          {NAV_ITEMS.map((item) => {
            const Icon = item.icon;
            const isActive = activeTab === item.id;
            return (
              <button
                key={item.id}
                type="button"
                disabled={!item.ready}
                onClick={() => setActiveTab(item.id)}
                className={`w-full flex items-center justify-between rounded-lg px-3 py-2 text-sm transition ${
                  isActive
                    ? 'bg-indigo-600/20 text-white border border-indigo-500/40'
                    : item.ready
                      ? 'text-slate-300 hover:bg-slate-800/70'
                      : 'text-slate-500 cursor-not-allowed'
                }`}
              >
                <span className="flex items-center gap-2.5">
                  <Icon className="h-4 w-4" />
                  {item.label}
                </span>
                {item.badge && (
                  <span className="text-[10px] rounded bg-slate-800 px-1.5 py-0.5 text-slate-400">
                    {item.badge}
                  </span>
                )}
              </button>
            );
          })}
        </nav>

        <div className="p-3 border-t border-studio-border space-y-1">
          <button
            type="button"
            onClick={onOpenSettings}
            className="w-full flex items-center gap-2.5 rounded-lg px-3 py-2 text-sm text-slate-300 hover:bg-slate-800"
          >
            <Settings className="h-4 w-4 text-slate-400" />
            Studio Settings
          </button>
          <button
            type="button"
            onClick={onLogout}
            className="w-full flex items-center gap-2.5 rounded-lg px-3 py-2 text-sm text-rose-300 hover:bg-rose-500/10"
          >
            <LogOut className="h-4 w-4" />
            Sign Out
          </button>
        </div>
      </aside>

      {/* Main Content */}
      <div className="flex-1 flex flex-col min-w-0">
        <header className="h-14 border-b border-studio-border px-6 flex items-center justify-between bg-studio-panel/60">
          <div className="flex items-center gap-3 text-sm font-medium text-slate-200">
            <span>Workspace:</span>
            <span className="rounded-md bg-slate-800 px-2.5 py-1 text-xs text-indigo-300">
              {selectedProject ? selectedProject.name : 'No project selected'}
            </span>
          </div>
          <div className="flex items-center gap-3 text-xs">
            {settingsStatus?.configured ? (
              <span className="inline-flex items-center gap-1.5 rounded-full border border-emerald-500/30 bg-emerald-500/10 px-2.5 py-1 text-emerald-300">
                <CheckCircle2 className="h-3.5 w-3.5" />
                {settingsStatus.llmProvider}
              </span>
            ) : (
              <button
                type="button"
                onClick={onOpenSettings}
                className="inline-flex items-center gap-1.5 rounded-full border border-amber-500/30 bg-amber-500/10 px-2.5 py-1 text-amber-300"
              >
                <AlertTriangle className="h-3.5 w-3.5" />
                Setup LLM
              </button>
            )}
            <span className="rounded-full bg-indigo-500/15 border border-indigo-400/30 px-2.5 py-1 text-indigo-300 font-medium">
              {user.role}
            </span>
            <span className="text-slate-400">{user.email}</span>
          </div>
        </header>

        <main className="p-6 max-w-7xl w-full mx-auto">
          {activeTab === 'projects' && (
            <ProjectsVaultPage
              projects={projects}
              selectedProject={selectedProject}
              onSelectProject={setSelectedProject}
              onProjectCreated={(created) => {
                setProjects((prev) => [created, ...prev]);
                setSelectedProject(created);
              }}
            />
          )}
          {activeTab === 'rules' && <RulesStudioPage selectedProject={selectedProject} />}
          {activeTab === 'studio' && <TestStudioPage selectedProject={selectedProject} />}
          {activeTab === 'runs' && <LiveRunsPage selectedProject={selectedProject} />}
          {activeTab === 'healing' && <SelfHealingQueuePage selectedProject={selectedProject} />}
          {activeTab === 'visual' && <MultiModalAuditsPage selectedProject={selectedProject} />}
          {activeTab === 'schedules' && <SchedulesCiPage selectedProject={selectedProject} />}
          {activeTab === 'analytics' && <AnalyticsDashboardPage selectedProject={selectedProject} />}
        </main>
      </div>
    </div>
  );
}
