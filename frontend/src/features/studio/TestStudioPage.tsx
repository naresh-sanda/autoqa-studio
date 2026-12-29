import { useEffect, useState, type FormEvent } from 'react';
import { FlaskConical, Plus, Save, ArrowUp, ArrowDown, Trash2, Zap, Sparkles } from 'lucide-react';
import { compileTestCase } from '../../api/aiApi';
import {
  createCase,
  createSuite,
  listCases,
  listSteps,
  listSuites,
  replaceSteps,
  updateCase,
} from '../../api/workspaceApi';
import type {
  ProjectDto,
  SaveStepItem,
  TestCaseDto,
  TestSuiteDto,
} from '../../types/workspace';

interface TestStudioPageProps {
  selectedProject: ProjectDto | null;
}

const ACTION_TYPES = [
  'NAVIGATE',
  'CLICK',
  'FILL',
  'SELECT_OPTION',
  'PRESS_KEY',
  'WAIT_FOR_SELECTOR',
  'ASSERT_VISIBLE',
  'ASSERT_TEXT',
  'ASSERT_URL',
  'API_REQUEST',
  'ASSERT_STATUS',
  'ASSERT_JSON_PATH',
  'SCREENSHOT',
];

export function TestStudioPage({ selectedProject }: TestStudioPageProps) {
  const [suites, setSuites] = useState<TestSuiteDto[]>([]);
  const [selectedSuite, setSelectedSuite] = useState<TestSuiteDto | null>(null);
  const [cases, setCases] = useState<TestCaseDto[]>([]);
  const [selectedCase, setSelectedCase] = useState<TestCaseDto | null>(null);

  const [newSuiteName, setNewSuiteName] = useState('');
  const [newCaseTitle, setNewCaseTitle] = useState('');

  const [nlPrompt, setNlPrompt] = useState('');
  const [datasetJson, setDatasetJson] = useState('{\n  "userEmail": "qa@example.com"\n}');
  const [jsonValid, setJsonValid] = useState(true);
  const [steps, setSteps] = useState<SaveStepItem[]>([]);
  const [statusMsg, setStatusMsg] = useState<string | null>(null);

  useEffect(() => {
    if (!selectedProject) return;
    void listSuites(selectedProject.id).then((data) => {
      setSuites(data);
      setSelectedSuite(data[0] ?? null);
    });
  }, [selectedProject?.id]);

  useEffect(() => {
    if (!selectedSuite) {
      setCases([]);
      setSelectedCase(null);
      return;
    }
    void listCases(selectedSuite.id).then((data) => {
      setCases(data);
      setSelectedCase(data[0] ?? null);
    });
  }, [selectedSuite?.id]);

  useEffect(() => {
    if (!selectedCase) {
      setSteps([]);
      return;
    }
    setNlPrompt(selectedCase.naturalLangPrompt ?? '');
    setDatasetJson(selectedCase.inputPayloadJson ?? '{\n  "userEmail": "qa@example.com"\n}');
    setJsonValid(true);
    void listSteps(selectedCase.id).then((loaded) =>
      setSteps(
        loaded.map((s) => ({
          actionType: s.actionType,
          intentDescription: s.intentDescription,
          locatorStrategy: s.locatorStrategy,
          locatorValue: s.locatorValue,
          inputKey: s.inputKey,
          inputValue: s.inputValue,
          configJson: s.configJson,
          continueOnFailure: s.continueOnFailure,
        }))
      )
    );
  }, [selectedCase?.id]);

  function handleDatasetChange(val: string) {
    setDatasetJson(val);
    try {
      JSON.parse(val);
      setJsonValid(true);
    } catch {
      setJsonValid(false);
    }
  }

  async function handleCreateSuite(e: FormEvent) {
    e.preventDefault();
    if (!selectedProject || !newSuiteName.trim()) return;
    const created = await createSuite(selectedProject.id, { name: newSuiteName });
    setSuites((prev) => [created, ...prev]);
    setSelectedSuite(created);
    setNewSuiteName('');
  }

  async function handleCreateCase(e: FormEvent) {
    e.preventDefault();
    if (!selectedSuite || !newCaseTitle.trim()) return;
    const created = await createCase(selectedSuite.id, {
      title: newCaseTitle,
      naturalLangPrompt: 'Navigate to login page, enter userEmail and password, verify dashboard.',
      inputPayloadJson: '{"userEmail":"qa@example.com"}',
      testType: 'UI',
      priority: 'P1',
    });
    setCases((prev) => [created, ...prev]);
    setSelectedCase(created);
    setNewCaseTitle('');
  }

  async function handleSaveCaseAndSteps() {
    if (!selectedCase || !jsonValid) return;
    const updated = await updateCase(selectedCase.id, {
      title: selectedCase.title,
      naturalLangPrompt: nlPrompt,
      inputPayloadJson: datasetJson,
      testType: selectedCase.testType,
      priority: selectedCase.priority,
    });
    await replaceSteps(selectedCase.id, steps);
    setSelectedCase(updated);
    setStatusMsg(`Saved v${updated.version} with ${steps.length} ordered steps`);
  }

  async function handleCompileWithAi(force = false) {
    if (!selectedCase) return;
    const res = await compileTestCase(selectedCase.id, force);
    const reloaded = await listSteps(selectedCase.id);
    setSteps(
      reloaded.map((s) => ({
        actionType: s.actionType,
        intentDescription: s.intentDescription,
        locatorStrategy: s.locatorStrategy,
        locatorValue: s.locatorValue,
        inputKey: s.inputKey,
        inputValue: s.inputValue,
        configJson: s.configJson,
        continueOnFailure: s.continueOnFailure,
      }))
    );
    setSelectedCase({ ...selectedCase, hasCachedActionPlan: true, planCacheHash: res.planCacheHash });
    setStatusMsg(
      res.cacheHit
        ? `Cache Hit ($0 LLM) • ${res.stepCount} steps ready`
        : `Compiled & Cached ${res.stepCount} steps`
    );
  }

  function addStep() {
    setSteps((prev) => [
      ...prev,
      {
        actionType: 'CLICK',
        intentDescription: 'Click target button',
        locatorStrategy: 'ROLE',
        locatorValue: "button[name='Submit']",
        inputKey: '',
        inputValue: '',
      },
    ]);
  }

  function moveStep(index: number, delta: number) {
    const target = index + delta;
    if (target < 0 || target >= steps.length) return;
    const next = [...steps];
    const [item] = next.splice(index, 1);
    next.splice(target, 0, item);
    setSteps(next);
  }

  if (!selectedProject) {
    return (
      <div className="rounded-2xl border border-studio-border bg-studio-panel p-8 text-center text-sm text-slate-400">
        Create or select a project in <strong>Projects &amp; Vault</strong> first to author tests.
      </div>
    );
  }

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
      {/* Left Explorer */}
      <div className="lg:col-span-4 rounded-2xl border border-studio-border bg-studio-panel p-4 space-y-4">
        <div className="flex items-center gap-2 text-sm font-semibold text-white">
          <FlaskConical className="h-4 w-4 text-indigo-400" />
          Suites &amp; Cases — {selectedProject.name}
        </div>

        <form onSubmit={handleCreateSuite} className="flex gap-2">
          <input
            value={newSuiteName}
            onChange={(e) => setNewSuiteName(e.target.value)}
            placeholder="New test suite..."
            className="flex-1 rounded-lg bg-slate-900 border border-slate-700 px-2.5 py-1.5 text-xs text-white"
          />
          <button
            type="submit"
            className="rounded-lg bg-indigo-600 px-2.5 py-1.5 text-xs text-white"
          >
            <Plus className="h-3.5 w-3.5" />
          </button>
        </form>

        <div className="space-y-1">
          {suites.map((s) => (
            <button
              key={s.id}
              type="button"
              onClick={() => setSelectedSuite(s)}
              className={`w-full text-left rounded-lg px-3 py-2 text-xs border ${
                selectedSuite?.id === s.id
                  ? 'border-indigo-500 bg-indigo-500/15 text-white'
                  : 'border-slate-800 bg-slate-900/50 text-slate-300'
              }`}
            >
              {s.name}
            </button>
          ))}
        </div>

        {selectedSuite && (
          <div className="pt-3 border-t border-slate-800 space-y-2">
            <form onSubmit={handleCreateCase} className="flex gap-2">
              <input
                value={newCaseTitle}
                onChange={(e) => setNewCaseTitle(e.target.value)}
                placeholder="New test case title..."
                className="flex-1 rounded-lg bg-slate-900 border border-slate-700 px-2.5 py-1.5 text-xs text-white"
              />
              <button
                type="submit"
                className="rounded-lg bg-emerald-600 px-2.5 py-1.5 text-xs text-white"
              >
                <Plus className="h-3.5 w-3.5" />
              </button>
            </form>
            <div className="space-y-1">
              {cases.map((c) => (
                <button
                  key={c.id}
                  type="button"
                  onClick={() => setSelectedCase(c)}
                  className={`w-full text-left rounded-lg px-3 py-2 text-xs border ${
                    selectedCase?.id === c.id
                      ? 'border-emerald-500 bg-emerald-500/15 text-white'
                      : 'border-slate-800 bg-slate-900/40 text-slate-300'
                  }`}
                >
                  <div className="font-medium">{c.title}</div>
                  <div className="text-[10px] text-slate-400 mt-0.5">
                    {c.testType} • {c.priority} • v{c.version}
                  </div>
                </button>
              ))}
            </div>
          </div>
        )}
      </div>

      {/* Right Editor */}
      <div className="lg:col-span-8 rounded-2xl border border-studio-border bg-studio-panel p-5 space-y-4">
        {selectedCase ? (
          <>
            <div className="flex items-center justify-between gap-3">
              <div>
                <h2 className="text-base font-semibold text-white">{selectedCase.title}</h2>
                <div className="flex items-center gap-2 mt-1">
                  <span
                    className={`inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-[10px] font-medium ${
                      selectedCase.hasCachedActionPlan
                        ? 'bg-emerald-500/15 text-emerald-300 border border-emerald-500/30'
                        : 'bg-amber-500/15 text-amber-300 border border-amber-500/30'
                    }`}
                  >
                    <Zap className="h-3 w-3" />
                    {selectedCase.hasCachedActionPlan
                      ? 'Cached Action Plan • $0 LLM Run'
                      : 'Uncached • Compiles in Sprint 4'}
                  </span>
                  {statusMsg && <span className="text-xs text-emerald-300">{statusMsg}</span>}
                </div>
              </div>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => void handleCompileWithAi(false)}
                  className="inline-flex items-center gap-1.5 rounded-lg border border-emerald-500/40 bg-emerald-500/10 hover:bg-emerald-500/20 px-3 py-2 text-xs font-medium text-emerald-300"
                >
                  <Sparkles className="h-3.5 w-3.5" /> Compile Action Plan
                </button>
                <button
                  type="button"
                  disabled={!jsonValid}
                  onClick={() => void handleSaveCaseAndSteps()}
                  className="inline-flex items-center gap-1.5 rounded-lg bg-indigo-600 hover:bg-indigo-500 disabled:opacity-50 px-4 py-2 text-xs font-medium text-white"
                >
                  <Save className="h-3.5 w-3.5" /> Save Case &amp; Steps
                </button>
              </div>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-medium text-slate-300 mb-1">
                  Natural-Language Scenario (AI Input)
                </label>
                <textarea
                  rows={4}
                  value={nlPrompt}
                  onChange={(e) => setNlPrompt(e.target.value)}
                  className="w-full rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs text-white"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-300 mb-1">
                  Data-Driven Input Dataset (JSON){' '}
                  {!jsonValid && <span className="text-rose-400">• Invalid JSON</span>}
                </label>
                <textarea
                  rows={4}
                  value={datasetJson}
                  onChange={(e) => handleDatasetChange(e.target.value)}
                  className={`w-full rounded-lg bg-slate-900 border px-3 py-2 text-xs font-mono text-emerald-300 ${
                    jsonValid ? 'border-slate-700' : 'border-rose-500'
                  }`}
                />
              </div>
            </div>

            {/* Visual Step Editor */}
            <div className="space-y-2">
              <div className="flex items-center justify-between">
                <span className="text-xs font-semibold text-slate-200">
                  Ordered Test Steps ({steps.length})
                </span>
                <button
                  type="button"
                  onClick={addStep}
                  className="inline-flex items-center gap-1 rounded-lg border border-slate-700 px-2.5 py-1 text-xs text-slate-200 hover:bg-slate-800"
                >
                  <Plus className="h-3.5 w-3.5" /> Add Step
                </button>
              </div>

              <div className="space-y-2">
                {steps.map((step, idx) => (
                  <div
                    key={idx}
                    className="rounded-xl border border-slate-800 bg-slate-900/70 p-3 grid grid-cols-12 gap-2 items-center"
                  >
                    <select
                      value={step.actionType}
                      onChange={(e) =>
                        setSteps((prev) =>
                          prev.map((s, i) => (i === idx ? { ...s, actionType: e.target.value } : s))
                        )
                      }
                      className="col-span-3 rounded bg-slate-950 border border-slate-700 px-2 py-1.5 text-xs text-indigo-300"
                    >
                      {ACTION_TYPES.map((a) => (
                        <option key={a} value={a}>
                          {a}
                        </option>
                      ))}
                    </select>
                    <input
                      value={step.intentDescription}
                      onChange={(e) =>
                        setSteps((prev) =>
                          prev.map((s, i) =>
                            i === idx ? { ...s, intentDescription: e.target.value } : s
                          )
                        )
                      }
                      placeholder="Step intent (used by Self-Healer)"
                      className="col-span-4 rounded bg-slate-950 border border-slate-700 px-2 py-1.5 text-xs text-white"
                    />
                    <input
                      value={step.locatorValue ?? ''}
                      onChange={(e) =>
                        setSteps((prev) =>
                          prev.map((s, i) =>
                            i === idx ? { ...s, locatorValue: e.target.value } : s
                          )
                        )
                      }
                      placeholder="Locator (e.g. textbox[name='Email'])"
                      className="col-span-2 rounded bg-slate-950 border border-slate-700 px-2 py-1.5 text-xs font-mono text-slate-300"
                    />
                    <input
                      value={step.inputKey ?? ''}
                      onChange={(e) =>
                        setSteps((prev) =>
                          prev.map((s, i) => (i === idx ? { ...s, inputKey: e.target.value } : s))
                        )
                      }
                      placeholder="inputKey"
                      className="col-span-2 rounded bg-slate-950 border border-slate-700 px-2 py-1.5 text-xs font-mono text-emerald-300"
                    />
                    <div className="col-span-1 flex items-center justify-end gap-1">
                      <button
                        type="button"
                        onClick={() => moveStep(idx, -1)}
                        className="p-1 text-slate-400 hover:text-white"
                      >
                        <ArrowUp className="h-3.5 w-3.5" />
                      </button>
                      <button
                        type="button"
                        onClick={() => moveStep(idx, 1)}
                        className="p-1 text-slate-400 hover:text-white"
                      >
                        <ArrowDown className="h-3.5 w-3.5" />
                      </button>
                      <button
                        type="button"
                        onClick={() => setSteps((prev) => prev.filter((_, i) => i !== idx))}
                        className="p-1 text-rose-400 hover:text-rose-300"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          </>
        ) : (
          <div className="py-12 text-center text-sm text-slate-400">
            Select or create a test suite and test case to start authoring.
          </div>
        )}
      </div>
    </div>
  );
}
