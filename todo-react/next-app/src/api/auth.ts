import { api, setAccessToken } from './client'

type TokenResponse = {
  accessToken: string
  tokenType: string
  expiresIn: number
}

export type UserResponse = {
  id: number
  email: string
  nickname: string
  createdAt: string
}

export async function login(email: string, password: string) {
  const response = await api<TokenResponse>('POST', '/api/auth/login', { email, password })
  setAccessToken(response.accessToken)
}

export async function signup(email: string, password: string, nickname: string) {
  return await api<UserResponse>('POST', '/api/auth/signup', { email, password, nickname })
}

export async function logout() {
  try {
    await api<void>('POST', '/api/auth/logout')
  } finally {
    setAccessToken(null)
  }
}
