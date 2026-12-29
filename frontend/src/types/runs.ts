export interface TestRunDto {
  id: string;
  projectId: string;
  suiteId: string | null;
  environmentId: string;
  triggerSource: string;
  browser: string;
  status: 'QUEUED' | 'RUNNING' | 'PASSED' | 'FAILED' | 'PARTIAL' | 'CANCELLED' | string;
  totalCases: number;
  passedCases: number;
  failedCases: number;
  healedSteps: number;
  durationMs: number | null;
  startedAt: string | null;
  finishedAt: string | null;
  createdAt: string;
}

export interface StepLogDto {
  id: string;
  testStepId: string;
  stepOrder: number;
  status: string;
  durationMs: number | null;
  effectiveLocator: string | null;
  screenshotPath: string | null;
  errorMessage: string | null;
}

export interface RunResultDetailDto {
  id: string;
  testCaseId: string;
  status: string;
  durationMs: number | null;
  errorMessage: string | null;
  tracePath: string | null;
  aiTriageCategory: string | null;
  aiTriageSummary: string | null;
  aiSuggestedFix: string | null;
  steps: StepLogDto[];
}

export interface RunDetailResponse {
  run: TestRunDto;
  results: RunResultDetailDto[];
}

export interface LiveRunEvent {
  runId: string;
  eventType: string;
  testCaseId: string | null;
  stepOrder: number | null;
  status: string;
  message: string;
  timestamp: string;
}
