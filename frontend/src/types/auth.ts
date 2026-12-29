export interface UserProfile {
  userId: string;
  tenantId: string;
  tenantName: string;
  email: string;
  fullName: string;
  role: 'ADMIN' | 'QA_ENGINEER' | 'VIEWER' | string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface LoginResponse {
  accessToken: string;
  tokenType: string;
  user: UserProfile;
}
