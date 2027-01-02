export type DealerRole =
  | 'DEALER_OPS'
  | 'CREDIT_UNDERWRITER'
  | 'RISK_MANAGER'
  | 'SETTLEMENT_FINANCE'
  | 'ADMIN';

export const DEALER_ROLES: Record<DealerRole, DealerRole> = {
  DEALER_OPS: 'DEALER_OPS',
  CREDIT_UNDERWRITER: 'CREDIT_UNDERWRITER',
  RISK_MANAGER: 'RISK_MANAGER',
  SETTLEMENT_FINANCE: 'SETTLEMENT_FINANCE',
  ADMIN: 'ADMIN',
};

export interface UserPrincipalSummary {
  userId: string;
  email: string;
  fullName: string;
  roles: string[];
  dealerId: string | null;
  rooftopId: string | null;
  scopedApplicationId: string | null;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RefreshTokenRequest {
  refreshToken: string;
}

export interface TokenResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: UserPrincipalSummary;
}
