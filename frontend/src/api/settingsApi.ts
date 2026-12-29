import { apiRequest } from './client';
import type {
  SettingsStatusResponse,
  StudioSettingsResponse,
  UpdateSettingsRequest,
} from '../types/settings';

export function fetchSettingsStatus(): Promise<SettingsStatusResponse> {
  return apiRequest<SettingsStatusResponse>('/settings/status');
}

export function fetchStudioSettings(): Promise<StudioSettingsResponse> {
  return apiRequest<StudioSettingsResponse>('/settings');
}

export function updateStudioSettings(
  payload: UpdateSettingsRequest
): Promise<StudioSettingsResponse> {
  return apiRequest<StudioSettingsResponse>('/settings', {
    method: 'PUT',
    body: JSON.stringify(payload),
  });
}
