import { apiRequest } from './client';

export interface HealingEventDto {
  id: string;
  projectId: string;
  testStepId: string;
  runResultId: string;
  oldStrategy: string | null;
  oldLocator: string;
  newStrategy: string;
  newLocator: string;
  confidenceScore: number;
  aiReasoning: string;
  retrySucceeded: boolean;
  approvalStatus: 'PENDING_REVIEW' | 'AUTO_PROMOTED' | 'APPROVED' | 'REJECTED' | string;
  createdAt: string;
}

export const listHealingEvents = (projectId: string, status?: string) => {
  const params = new URLSearchParams({ projectId });
  if (status) params.set('status', status);
  return apiRequest<HealingEventDto[]>(`/healing/events?${params.toString()}`);
};

export const decideHealingEvent = (eventId: string, decision: 'APPROVED' | 'REJECTED') =>
  apiRequest<HealingEventDto>(`/healing/events/${eventId}/decision`, {
    method: 'POST',
    body: JSON.stringify({ decision }),
  });
