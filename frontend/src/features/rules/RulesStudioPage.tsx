import { useEffect, useState, type FormEvent } from 'react';
import { Shield, Sparkles, Layers, Plus } from 'lucide-react';
import {
  applyRulePack,
  listRulePacks,
  resolveEffectiveRules,
  upsertRule,
} from '../../api/workspaceApi';
import type {
  EffectiveRuleSetDto,
  ProjectDto,
  RulePackDto,
  RuleScopeLevel,
  RuleType,
} from '../../types/workspace';

interface RulesStudioPageProps {
  selectedProject: ProjectDto | null;
}

export function RulesStudioPage({ selectedProject }: RulesStudioPageProps) {
  const [packs, setPacks] = useState<RulePackDto[]>([]);
  const [effective, setEffective] = useState<EffectiveRuleSetDto | null>(null);
  const [scopeLevel, setScopeLevel] = useState<RuleScopeLevel>('PROJECT');
  const [ruleKey, setRuleKey] = useState('custom.toastCheck');
  const [name, setName] = useState('Assert Success Toast');
  const [ruleType, setRuleType] = useState<RuleType>('AI_INSTRUCTION');
  const [instructionText, setInstructionText] = useState(
    'After every form submission, assert a visible confirmation toast message.'
  );
  const [ruleConfigJson, setRuleConfigJson] = useState(
    '{"hook":"POST_STEP","kind":"FAIL_ON_CONSOLE_ERROR","allowlistPatterns":[]}'
  );
  const [notice, setNotice] = useState<string | null>(null);

  async function refresh() {
    const [p, eff] = await Promise.all([
      listRulePacks(),
      resolveEffectiveRules(selectedProject?.id),
    ]);
    setPacks(p);
    setEffective(eff);
  }

  useEffect(() => {
    void refresh().catch(() => {});
  }, [selectedProject?.id]);

  async function handleApplyPack(code: string) {
    const targetScope: RuleScopeLevel = selectedProject ? 'PROJECT' : 'WORKSPACE';
    await applyRulePack(code, {
      scopeLevel: targetScope,
      scopeId: selectedProject?.id,
    });
    await refresh();
    setNotice(`Applied rule pack ${code} to ${targetScope}`);
  }

  async function handleCreateRule(e: FormEvent) {
    e.preventDefault();
    await upsertRule({
      scopeLevel,
      scopeId: scopeLevel === 'PROJECT' ? selectedProject?.id : undefined,
      ruleKey,
      name,
      ruleType,
      instructionText: ruleType === 'AI_INSTRUCTION' ? instructionText : undefined,
      ruleConfigJson: ruleType === 'EXECUTABLE_GUARDRAIL' ? ruleConfigJson : undefined,
    });
    await refresh();
    setNotice(`Saved custom rule "${ruleKey}"`);
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-xl font-semibold text-white">4-Tier Custom Testing Rules Studio</h1>
          <p className="text-xs text-slate-400 mt-1">
            Combine AI natural-language instructions with zero-LLM deterministic guardrails inherited across Workspace → Project → Suite → Case.
          </p>
        </div>
        {notice && (
          <span className="rounded-lg border border-indigo-400/30 bg-indigo-500/15 px-3 py-1.5 text-xs text-indigo-300">
            {notice}
          </span>
        )}
      </div>

      {/* Built-in Rule Packs */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-3">
        {packs.map((pack) => (
          <div
            key={pack.id}
            className="rounded-xl border border-studio-border bg-studio-panel p-4 flex flex-col justify-between gap-3"
          >
            <div>
              <span className="text-[10px] font-semibold uppercase tracking-wider text-indigo-400">
                {pack.category}
              </span>
              <h3 className="text-sm font-semibold text-white mt-1">{pack.name}</h3>
              <p className="text-xs text-slate-400 mt-1">{pack.description}</p>
            </div>
            <button
              type="button"
              onClick={() => void handleApplyPack(pack.code)}
              className="rounded-lg border border-indigo-500/40 bg-indigo-500/10 hover:bg-indigo-500/20 py-1.5 text-xs font-medium text-indigo-300"
            >
              Apply to {selectedProject ? selectedProject.name : 'Workspace'}
            </button>
          </div>
        ))}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
        {/* Custom Rule Builder */}
        <form
          onSubmit={handleCreateRule}
          className="rounded-2xl border border-studio-border bg-studio-panel p-5 space-y-3"
        >
          <div className="flex items-center gap-2 text-sm font-semibold text-white">
            <Plus className="h-4 w-4 text-indigo-400" /> Add Custom Testing Rule
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-[11px] text-slate-400 mb-1">Scope Tier</label>
              <select
                value={scopeLevel}
                onChange={(e) => setScopeLevel(e.target.value as RuleScopeLevel)}
                className="w-full rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs text-white"
              >
                <option value="WORKSPACE">Workspace (Global)</option>
                <option value="PROJECT" disabled={!selectedProject}>
                  Project ({selectedProject?.name || 'Select a project'})
                </option>
              </select>
            </div>
            <div>
              <label className="block text-[11px] text-slate-400 mb-1">Rule Mode</label>
              <select
                value={ruleType}
                onChange={(e) => setRuleType(e.target.value as RuleType)}
                className="w-full rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs text-white"
              >
                <option value="AI_INSTRUCTION">AI Instruction (Prompt Rule)</option>
                <option value="EXECUTABLE_GUARDRAIL">Executable Guardrail ($0 LLM)</option>
              </select>
            </div>
          </div>

          <div className="grid grid-cols-2 gap-3">
            <input
              value={ruleKey}
              onChange={(e) => setRuleKey(e.target.value)}
              placeholder="rule.key"
              className="rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs font-mono text-white"
              required
            />
            <input
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="Rule display name"
              className="rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs text-white"
              required
            />
          </div>

          {ruleType === 'AI_INSTRUCTION' ? (
            <textarea
              rows={3}
              value={instructionText}
              onChange={(e) => setInstructionText(e.target.value)}
              className="w-full rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs text-white"
              placeholder="Natural-language rule injected into LLM generation & self-healing..."
            />
          ) : (
            <textarea
              rows={3}
              value={ruleConfigJson}
              onChange={(e) => setRuleConfigJson(e.target.value)}
              className="w-full rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs font-mono text-emerald-300"
              placeholder='{"hook":"PRE_STEP","kind":"WAIT_FOR_HIDDEN","selectors":[".spinner"]}'
            />
          )}

          <button
            type="submit"
            className="w-full rounded-lg bg-indigo-600 hover:bg-indigo-500 py-2 text-xs font-medium text-white"
          >
            Save Custom Rule
          </button>
        </form>

        {/* Effective Merged Rules Preview */}
        <div className="rounded-2xl border border-studio-border bg-studio-panel p-5 space-y-4">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2 text-sm font-semibold text-white">
              <Layers className="h-4 w-4 text-emerald-400" /> Effective Active Rules
            </div>
            {effective && (
              <span className="font-mono text-[10px] text-slate-500">
                hash: {effective.aiRulesFingerprint.slice(0, 12)}
              </span>
            )}
          </div>

          <div className="space-y-3">
            <div>
              <div className="flex items-center gap-1.5 text-xs font-medium text-indigo-300 mb-1.5">
                <Sparkles className="h-3.5 w-3.5" /> AI Prompt Instructions (
                {effective?.aiInstructions.length ?? 0})
              </div>
              <div className="space-y-1.5">
                {effective?.aiInstructions.map((r) => (
                  <div
                    key={r.id}
                    className="rounded-lg border border-slate-800 bg-slate-900/70 px-3 py-2 text-xs"
                  >
                    <div className="flex justify-between">
                      <span className="font-medium text-white">{r.name}</span>
                      <span className="text-[10px] text-slate-500">{r.scopeLevel}</span>
                    </div>
                    <p className="text-[11px] text-slate-400 mt-0.5">{r.instructionText}</p>
                  </div>
                ))}
              </div>
            </div>

            <div>
              <div className="flex items-center gap-1.5 text-xs font-medium text-emerald-300 mb-1.5">
                <Shield className="h-3.5 w-3.5" /> Deterministic Guardrails — $0 LLM (
                {effective?.executableGuardrails.length ?? 0})
              </div>
              <div className="space-y-1.5">
                {effective?.executableGuardrails.map((r) => (
                  <div
                    key={r.id}
                    className="rounded-lg border border-slate-800 bg-slate-900/70 px-3 py-2 text-xs"
                  >
                    <div className="flex justify-between">
                      <span className="font-medium text-white">{r.name}</span>
                      <span className="text-[10px] text-slate-500">{r.scopeLevel}</span>
                    </div>
                    <pre className="text-[10px] font-mono text-emerald-300/80 mt-1 overflow-x-auto">
                      {r.ruleConfigJson}
                    </pre>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
