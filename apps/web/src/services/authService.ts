import { http } from '@/lib/http'
import type { LoginResponse, Usuario } from '@/types'

export interface LoginRequest {
  email: string
  password: string
}

export const authService = {
  async login(body: LoginRequest): Promise<LoginResponse> {
    const { data } = await http.post<LoginResponse>('/auth/login', body)
    return data
  },
  async me(): Promise<Usuario> {
    const { data } = await http.get<Usuario>('/auth/me')
    return data
  },
  async logout(): Promise<void> {
    await http.post('/auth/logout')
  },
}
