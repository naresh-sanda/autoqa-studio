import { apiRequest } from './client';
import type { RunDetailResponse, TestRunDto } from '../types/runs';

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL?.replace(/\/$/, '') || 'http://localhost:8080/api/v1';

export const triggerRun = (payload: {
  projectId: string;
  suiteId?: string;
  testCaseId?: string;
  environmentId: string;
  browser?: string;
  datasetOverrideJson?: string;
}) =>
  apiRequest<TestRunDto>('/runs', {
    method: 'POST',
    body: JSON.stringify(payload),
  });

export const listRuns = (projectId: string) =>
  apiRequest<TestRunDto[]>(`/runs?projectId=${encodeURIComponent(projectId)}`);

export const getRunDetail = (runId: string) => apiRequest<RunDetailResponse>(`/runs/${runId}`);

export function getRunStreamUrl(runId: string): string {
  return `${API_BASE_URL}/runs/${encodeURIComponent(runId)}/stream`;
}
