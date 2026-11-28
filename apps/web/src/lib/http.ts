import axios from 'axios'
import { mockAdapter } from '@/mocks/mockAdapter'

export const TOKEN_STORAGE_KEY = 'repairsystem.token'
export const UNAUTHORIZED_EVENT = 'auth:unauthorized'

// VITE_API_URL es SOLO el origen (sin "/api" y sin barra final).
// En dev va vacío: el proxy de Vite reenvía /api → http://localhost:8080.
export const http = axios.create({
  baseURL: `${import.meta.env.VITE_API_URL ?? ''}/api`,
})

if (import.meta.env.VITE_USE_MOCKS !== 'false') {
  http.defaults.adapter = mockAdapter
}

http.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_STORAGE_KEY)
  if (token) {
    config.headers.set('Authorization', `Bearer ${token}`)
  }
  return config
})

http.interceptors.response.use(
  (response) => response,
  (error: unknown) => {
    if (axios.isAxiosError(error) && error.response?.status === 401) {
      const url = error.config?.url ?? ''
      if (!url.startsWith('/auth/')) {
        localStorage.removeItem(TOKEN_STORAGE_KEY)
        window.dispatchEvent(new CustomEvent(UNAUTHORIZED_EVENT))
      }
    }
    return Promise.reject(error)
  },
)
