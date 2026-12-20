import request, { type Result } from './request'

export interface LoginPayload {
  userName: string
  password: string
}

export interface UserInfo {
  token?: string
  userId: string
  userName: string
  isAdmin?: boolean
  admin?: boolean
}

export const login = (data: LoginPayload) =>
  request.post('/auth/login', data) as Promise<Result<UserInfo>>

export const logout = () =>
  request.post('/auth/logout') as Promise<Result<void>>

export const getInfo = () =>
  request.get('/auth/info') as Promise<Result<UserInfo>>
