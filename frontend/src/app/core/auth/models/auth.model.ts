export type Role = 'USER' | 'ADMIN';

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest {
  firstName: string;
  lastName: string;
  email: string;
  password: string;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: 'Bearer';
  expiresIn: number;
  email: string;
  roles: Role[];
}

export interface UserResponse {
  id: number;
  firstName: string;
  lastName: string;
  email: string;
  phone: string | null;
  whatsapp: string | null;
  active: boolean;
  emailVerified: boolean;
  roles: Role[];
  createdAt: string;
}

export interface ApiError {
  timestamp: string;
  status: number;
  message: string;
  path: string;
  errors: Record<string, string>;
}

export interface AuthSession {
  accessToken: string;
  email: string;
  roles: Role[];
  expiresAt: number;
}
