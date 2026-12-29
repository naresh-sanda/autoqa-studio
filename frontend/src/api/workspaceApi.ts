import { apiRequest } from './client';
import type {
  EffectiveRuleSetDto,
  EnvironmentDto,
  ProjectDto,
  RulePackDto,
  RuleScopeLevel,
  RuleType,
  SaveProjectRequest,
  SaveStepItem,
  SecretMetadataDto,
  TestCaseDto,
  TestStepDto,
  TestSuiteDto,
  TestingRuleDto,
} from '../types/workspace';

// Projects, Environments & Encrypted Secrets
export const listProjects = () => apiRequest<ProjectDto[]>('/projects');

export const createProject = (payload: SaveProjectRequest) =>
  apiRequest<ProjectDto>('/projects', { method: 'POST', body: JSON.stringify(payload) });

export const updateProject = (projectId: string, payload: SaveProjectRequest) =>
  apiRequest<ProjectDto>(`/projects/${projectId}`, { method: 'PUT', body: JSON.stringify(payload) });

export const listEnvironments = (projectId: string) =>
  apiRequest<EnvironmentDto[]>(`/projects/${projectId}/environments`);

export const createEnvironment = (
  projectId: string,
  payload: { name: string; baseUrl: string; apiBaseUrl?: string; isDefault?: boolean }
) =>
  apiRequest<EnvironmentDto>(`/projects/${projectId}/environments`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });

export const listSecrets = (projectId: string) =>
  apiRequest<SecretMetadataDto[]>(`/projects/${projectId}/secrets`);

export const upsertSecret = (
  projectId: string,
  payload: { secretKey: string; secretValue: string; environmentId?: string }
) =>
  apiRequest<SecretMetadataDto>(`/projects/${projectId}/secrets`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });

export const deleteSecret = (projectId: string, secretId: string) =>
  apiRequest<void>(`/projects/${projectId}/secrets/${secretId}`, { method: 'DELETE' });

// 4-Tier Custom Testing Rules & Rule Packs
export const listRulePacks = () => apiRequest<RulePackDto[]>('/rule-packs');

export const applyRulePack = (
  code: string,
  payload: { scopeLevel: RuleScopeLevel; scopeId?: string }
) =>
  apiRequest<TestingRuleDto[]>(`/rule-packs/${encodeURIComponent(code)}/apply`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });

export const listRules = (scopeLevel?: RuleScopeLevel, scopeId?: string) => {
  const params = new URLSearchParams();
  if (scopeLevel) params.set('scopeLevel', scopeLevel);
  if (scopeId) params.set('scopeId', scopeId);
  const qs = params.toString();
  return apiRequest<TestingRuleDto[]>(`/rules${qs ? `?${qs}` : ''}`);
};

export const upsertRule = (payload: {
  scopeLevel: RuleScopeLevel;
  scopeId?: string;
  ruleKey: string;
  name: string;
  ruleType: RuleType;
  instructionText?: string;
  ruleConfigJson?: string;
  priority?: number;
  enabled?: boolean;
}) => apiRequest<TestingRuleDto>('/rules', { method: 'POST', body: JSON.stringify(payload) });

export const resolveEffectiveRules = (projectId?: string, suiteId?: string, caseId?: string) => {
  const params = new URLSearchParams();
  if (projectId) params.set('projectId', projectId);
  if (suiteId) params.set('suiteId', suiteId);
  if (caseId) params.set('caseId', caseId);
  return apiRequest<EffectiveRuleSetDto>(`/rules/effective?${params.toString()}`);
};

// Test Suites, Cases & Ordered Steps
export const listSuites = (projectId: string) =>
  apiRequest<TestSuiteDto[]>(`/projects/${projectId}/suites`);

export const createSuite = (projectId: string, payload: { name: string; description?: string }) =>
  apiRequest<TestSuiteDto>(`/projects/${projectId}/suites`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });

export const listCases = (suiteId: string) =>
  apiRequest<TestCaseDto[]>(`/suites/${suiteId}/cases`);

export const createCase = (
  suiteId: string,
  payload: {
    title: string;
    naturalLangPrompt?: string;
    inputPayloadJson?: string;
    testType?: string;
    priority?: string;
  }
) =>
  apiRequest<TestCaseDto>(`/suites/${suiteId}/cases`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });

export const updateCase = (
  caseId: string,
  payload: {
    title: string;
    naturalLangPrompt?: string;
    inputPayloadJson?: string;
    testType?: string;
    priority?: string;
  }
) =>
  apiRequest<TestCaseDto>(`/cases/${caseId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  });

export const listSteps = (caseId: string) =>
  apiRequest<TestStepDto[]>(`/cases/${caseId}/steps`);

export const replaceSteps = (caseId: string, steps: SaveStepItem[]) =>
  apiRequest<TestStepDto[]>(`/cases/${caseId}/steps`, {
    method: 'PUT',
    body: JSON.stringify({ steps }),
  });
