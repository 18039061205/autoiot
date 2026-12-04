import request, { type Result } from './request'

export interface UserVO {
  id: string
  userName: string
  nickName?: string
  phone?: string
  birthday?: string
  isAdmin: number
  status: number
  createdTime: string
}

export interface UserQuery {
  userName?: string
  nickName?: string
  phone?: string
  pageNum: number
  pageSize: number
}

export interface UserSaveDTO {
  id?: string
  userName?: string
  password?: string
  nickName?: string
  phone?: string
  birthday?: string
  isAdmin?: number
  status?: number
}

export interface ProjectGrantDTO {
  projectId: string
  projectRole: number
}

export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
}

export const fetchUsers = (params: UserQuery) =>
  request.get('/system/user/page', { params }) as Promise<Result<PageResult<UserVO>>>

export const createUser = (data: UserSaveDTO) =>
  request.post('/system/user', data) as Promise<Result<void>>

export const updateUser = (data: UserSaveDTO) =>
  request.put('/system/user', data) as Promise<Result<void>>

export const deleteUser = (id: string) =>
  request.delete(`/system/user/${id}`) as Promise<Result<void>>

export const changeUserStatus = (id: string, status: number) =>
  request.put(`/system/user/${id}/status`, null, { params: { status } }) as Promise<Result<void>>

export const fetchGrants = (id: string) =>
  request.get(`/system/user/${id}/projects`) as Promise<Result<ProjectGrantDTO[]>>

export const saveGrants = (id: string, projects: ProjectGrantDTO[]) =>
  request.put(`/system/user/${id}/projects`, { projects }) as Promise<Result<void>>
