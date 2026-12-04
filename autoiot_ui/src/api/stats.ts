import request, { type Result } from './request'

export interface ProjectStats {
  projectCount: number
  deviceCount: number
  onlineCount: number
}

export const fetchUserCount = () =>
  request.get('/system/user/stats') as Promise<Result<number>>

export const fetchProjectStats = () =>
  request.get('/project/stats') as Promise<Result<ProjectStats>>
