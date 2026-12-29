import { apiRequest } from './client';

export interface CompileCaseResponse {
  caseId: string;
  cacheHit: boolean;
  planCacheHash: string;
  stepCount: number;
}

export const compileTestCase = (caseId: string, force = false) =>
  apiRequest<CompileCaseResponse>(`/cases/${caseId}/compile?force=${force}`, {
    method: 'POST',
  });
