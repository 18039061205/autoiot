import request, { type Result } from './request'

export interface ProjectVO {
  id: string
  projectName: string
  projectDescription?: string
  projectAddr?: string
  projectStartTime: string
  projectStatus: number
  projectStatusName?: string
  projectUserId: string
  projectUserName: string
  projectRole?: number
  createdTime: string
}

export interface ProjectOptionVO {
  id: string
  projectName: string
  projectRole?: number
}

export interface ProjectQuery {
  projectName?: string
  projectStatus?: number
  pageNum: number
  pageSize: number
}

export interface ProjectSaveDTO {
  projectName: string
  projectDescription?: string
  projectAddr?: string
  projectStartTime: string
  projectStatus: number
  projectUserId: string
}

export interface UserProjectVO {
  userId: string
  nickName: string
  phone: string
  projectRole: number
}

export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
}

export const fetchProjects = (params: ProjectQuery) =>
  request.get('/project/page', { params }) as Promise<Result<PageResult<ProjectVO>>>

export const fetchProjectOptions = (keyword?: string) =>
  request.get('/project/options', { params: { keyword } }) as Promise<Result<ProjectOptionVO[]>>

export const fetchProject = (id: string) =>
  request.get(`/project/${id}`) as Promise<Result<ProjectVO>>

export const createProject = (data: ProjectSaveDTO) =>
  request.post('/project', data) as Promise<Result<void>>

export const updateProject = (id: string, data: ProjectSaveDTO) =>
  request.put(`/project/${id}`, data) as Promise<Result<void>>

export const deleteProject = (id: string) =>
  request.delete(`/project/${id}`) as Promise<Result<void>>

export const fetchProjectUsers = (id: string) =>
  request.get(`/project/${id}/users`) as Promise<Result<UserProjectVO[]>>
