import request from 'supertest'
import { describe, expect, it } from 'vitest'
import { createApp } from './app'

describe('API', () => {
  it('GET /api/health responde ok', async () => {
    const res = await request(createApp()).get('/api/health')
    expect(res.status).toBe(200)
    expect(res.body.status).toBe('ok')
  })

  it('una ruta inexistente responde 404 con el formato estándar', async () => {
    const res = await request(createApp()).get('/api/no-existe')
    expect(res.status).toBe(404)
    expect(res.body.error).toBe('Not Found')
  })
})
