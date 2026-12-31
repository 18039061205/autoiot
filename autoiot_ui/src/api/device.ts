import request, { type Result } from './request'

export interface DeviceVO {
  id: string
  deviceTypeId: string
  deviceTypeName: string
  deviceSn: string
  deviceMac: string
  deviceStatus: number
  deviceStatusName?: string
  deviceProjectId?: string
  deviceProjectName?: string
  projectRemark?: string
  agentVersion?: string
  onlineStatus?: number
  privateIp?: string
  publicIp?: string
  lastOnlineTime?: string
  createdTime: string
}

export interface DeviceOptionVO {
  id: string
  deviceSn: string
  deviceMac: string
}

export interface DeviceTypeVO {
  id: string
  deviceTypeName: string
}

export interface DeviceQuery {
  projectId?: string
  deviceTypeId?: string
  deviceStatus?: number
  deviceSn?: string
  pageNum: number
  pageSize: number
}

export interface DeviceSaveDTO {
  deviceTypeId: string
  deviceMac: string
  deviceStatus: number
  deviceProjectId?: string
  projectRemark?: string
}

export interface DeviceUpdateDTO {
  deviceTypeId: string
  deviceStatus: number
  deviceProjectId?: string
  projectRemark?: string
}

export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
}

export const fetchDevices = (params: DeviceQuery) =>
  request.get('/project/device/page', { params }) as Promise<Result<PageResult<DeviceVO>>>

export interface DeviceBandwidthVO {
  collectTime: string
  uploadSpeed: number
}
export const fetchDeviceBandwidth = (id: string, date: string) =>
  request.get('/project/device/' + id + '/bandwidth', { params: { date } }) as Promise<Result<DeviceBandwidthVO[]>>

export const fetchDevice = (id: string) =>
  request.get(`/project/device/${id}`) as Promise<Result<DeviceVO>>

export const createDevice = (data: DeviceSaveDTO) =>
  request.post('/project/device', data) as Promise<Result<void>>

export const updateDevice = (id: string, data: DeviceUpdateDTO) =>
  request.put(`/project/device/${id}`, data) as Promise<Result<void>>

export const deleteDevice = (id: string) =>
  request.delete(`/project/device/${id}`) as Promise<Result<void>>

export const changeDeviceStatus = (id: string, deviceStatus: number) =>
  request.put(`/project/device/${id}/status`, { deviceStatus }) as Promise<Result<void>>

export const bindDevice = (id: string, projectId: string) =>
  request.put(`/project/device/${id}/bind`, { projectId }) as Promise<Result<void>>

export const unbindDevice = (id: string) =>
  request.put(`/project/device/${id}/unbind`) as Promise<Result<void>>

export const fetchDeviceTypes = () =>
  request.get('/project/device-type/options') as Promise<Result<DeviceTypeVO[]>>

export const createDeviceType = (deviceTypeName: string) =>
  request.post('/project/device-type', { deviceTypeName }) as Promise<Result<void>>

export const updateDeviceType = (id: string, deviceTypeName: string) =>
  request.put(`/project/device-type/${id}`, { deviceTypeName }) as Promise<Result<void>>

export const deleteDeviceType = (id: string) =>
  request.delete(`/project/device-type/${id}`) as Promise<Result<void>>

export const fetchUnboundDevices = () =>
  request.get('/project/device/unbound/options') as Promise<Result<DeviceOptionVO[]>>
