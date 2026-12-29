export interface ProjectDto {
  id: string;
  name: string;
  description: string | null;
  globalRules: string | null;
  appType: string;
  autoHealEnabled: boolean;
  autoPromoteThreshold: number;
  defaultBrowser: string;
  defaultTimeoutMs: number;
  createdAt: string;
  updatedAt: string;
}

export interface SaveProjectRequest {
  name: string;
  description?: string;
  globalRules?: string;
  appType?: string;
  autoHealEnabled?: boolean;
  autoPromoteThreshold?: number;
  defaultBrowser?: string;
  defaultTimeoutMs?: number;
}

export interface EnvironmentDto {
  id: string;
  projectId: string;
  name: string;
  baseUrl: string;
  apiBaseUrl: string | null;
  variablesJson: string | null;
  isDefault: boolean;
  createdAt: string;
}

export interface SecretMetadataDto {
  id: string;
  projectId: string;
  environmentId: string | null;
  secretKey: string;
  maskedValue: string;
  keyVersion: number;
  updatedAt: string;
}

export type RuleScopeLevel = 'WORKSPACE' | 'PROJECT' | 'SUITE' | 'CASE';
export type RuleType = 'AI_INSTRUCTION' | 'EXECUTABLE_GUARDRAIL';

export interface TestingRuleDto {
  id: string;
  scopeLevel: RuleScopeLevel;
  scopeId: string;
  ruleKey: string;
  name: string;
  ruleType: RuleType;
  instructionText: string | null;
  ruleConfigJson: string | null;
  priority: number;
  enabled: boolean;
  updatedAt: string;
}

export interface RulePackDto {
  id: string;
  code: string;
  name: string;
  description: string | null;
  category: string;
  rulesJson: string;
  systemPack: boolean;
}

export interface EffectiveRuleSetDto {
  aiInstructions: TestingRuleDto[];
  executableGuardrails: TestingRuleDto[];
  aiRulesFingerprint: string;
}

export interface TestSuiteDto {
  id: string;
  projectId: string;
  name: string;
  description: string | null;
  tagsJson: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface TestCaseDto {
  id: string;
  suiteId: string;
  title: string;
  description: string | null;
  naturalLangPrompt: string | null;
  inputPayloadJson: string | null;
  hasCachedActionPlan: boolean;
  planCacheHash: string | null;
  testType: string;
  priority: string;
  status: string;
  tagsJson: string | null;
  version: number;
  updatedAt: string;
}

export interface TestStepDto {
  id: string;
  testCaseId: string;
  stepOrder: number;
  actionType: string;
  intentDescription: string;
  locatorStrategy: string | null;
  locatorValue: string | null;
  inputKey: string | null;
  inputValue: string | null;
  configJson: string | null;
  continueOnFailure: boolean;
}

export interface SaveStepItem {
  actionType: string;
  intentDescription: string;
  locatorStrategy?: string | null;
  locatorValue?: string | null;
  inputKey?: string | null;
  inputValue?: string | null;
  configJson?: string | null;
  continueOnFailure?: boolean;
}
