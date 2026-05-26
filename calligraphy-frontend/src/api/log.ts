import request from '@/utils/request'

export interface LogOperationVO {
  id: number
  requestId: string
  operatorId: number
  operatorName: string
  targetType: string
  targetId: number
  action: string
  beforeData: string
  afterData: string
  ip: string
  userAgent: string
  success: boolean
  failReason: string
  remark: string
  createdAt: string
}

export interface LogOperationQueryDTO {
  operatorId?: number
  operatorName?: string
  targetType?: string
  targetId?: number
  action?: string
  startTime?: string
  endTime?: string
  keyword?: string
  success?: boolean | null
  pageNum: number
  pageSize: number
}

export interface LogLoginVO {
  id: number
  employeeId: number
  username: string
  loginAt: string
  loginIp: string
  userAgent: string
  success: boolean
  failReason: string
}

export interface LogLoginQueryDTO {
  username?: string
  loginIp?: string
  success?: boolean | null
  startTime?: string
  endTime?: string
  pageNum: number
  pageSize: number
}

export function getOperationLogList(data: LogOperationQueryDTO) {
  return request({ url: '/log/operation/list', method: 'post', data })
}

export function getOperationLogDetail(id: number) {
  return request({ url: `/log/operation/${id}`, method: 'get' })
}

export function getOperationLogByStudent(studentId: number) {
  return request({ url: `/log/operation/by-student/${studentId}`, method: 'post' })
}

export function getLoginLogList(data: LogLoginQueryDTO) {
  return request({ url: '/log/login/list', method: 'post', data })
}
