export interface CreateUserRequest {
  email: string;
  temporaryPassword: string;
  fullName: string;
  roles: string[];
  dealerId?: string | null;
  rooftopId?: string | null;
}

export interface UpdateUserAccessRequest {
  roles: string[];
  dealerId?: string | null;
  rooftopId?: string | null;
  active: boolean;
}

export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword: string;
}

export const IAM_USER_VALIDATION = {
  MIN_PASSWORD_LENGTH: 8,
} as const;
