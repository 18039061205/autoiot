import request, { type Result } from './request'
import type { PageResult } from './device'

export interface AgentVersionSave {
  version: string
  deviceTypeIds: string[]
  url: string
  remark: string
}
export interface AgentVersionVO extends AgentVersionSave {
  id: string
  deviceTypeNames: string[]
  createdTime: string
}
export const fetchAgentVersions = (params: { version?: string, pageNum: number, pageSize: number }) =>
  request.get('/project/agent-version/page', { params }) as Promise<Result<PageResult<AgentVersionVO>>>
export const createAgentVersion = (data: AgentVersionSave) =>
  request.post('/project/agent-version', data) as Promise<Result<void>>
export const updateAgentVersion = (id: string, data: AgentVersionSave) =>
  request.put('/project/agent-version/' + id, data) as Promise<Result<void>>
export const deleteAgentVersion = (id: string) =>
  request.delete('/project/agent-version/' + id) as Promise<Result<void>>
