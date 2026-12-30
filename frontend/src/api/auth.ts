import { http } from './client'
import type { ApiEnvelope, AuthResponse, MessageResponse, User } from '../types/api'

export interface LoginPayload {
  email: string
  password: string
}

export interface RegisterPayload {
  fullName: string
  email: string
  password: string
  phone?: string
}

export interface UpdateProfilePayload {
  fullName: string
  phone?: string
}

export interface ChangePasswordPayload {
  currentPassword: string
  newPassword: string
}

export const authApi = {
  login: (payload: LoginPayload) =>
    http<AuthResponse>('/auth/login', { method: 'POST', body: payload, auth: false, retryOnUnauthorized: false }),

  register: (payload: RegisterPayload) =>
    http<AuthResponse>('/auth/register', { method: 'POST', body: payload, auth: false, retryOnUnauthorized: false }),

  refresh: (refreshToken: string) =>
    http<AuthResponse>('/auth/refresh', {
      method: 'POST',
      body: { refreshToken },
      auth: false,
      retryOnUnauthorized: false,
    }),

  me: () => http<User>('/auth/me'),

  updateProfile: (payload: UpdateProfilePayload) => http<User>('/auth/me', { method: 'PUT', body: payload }),

  changePassword: (payload: ChangePasswordPayload) =>
    http<ApiEnvelope<MessageResponse>>('/auth/change-password', { method: 'POST', body: payload }),

  logout: (refreshToken: string) =>
    http<ApiEnvelope<MessageResponse>>('/auth/logout', {
      method: 'POST',
      body: { refreshToken },
      retryOnUnauthorized: false,
    }),
}
