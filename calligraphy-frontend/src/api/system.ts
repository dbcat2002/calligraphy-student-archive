import request from '@/utils/request'

// ===== Employee =====

export interface EmployeeVO {
  id: number
  username: string
  realName: string
  phone: string
  email: string
  status: number
  teamId: number
  teamName: string
  primaryRoleId: number
  primaryRoleName: string
  currentSupervisorName: string
  currentStudentCount: number
  historyStudentCount: number
  lastLoginAt: string
  lastLoginIp: string
  remark: string
  createdAt: string
  updatedAt: string
}

export interface EmployeeQuery {
  keyword?: string
  teamId?: number
  primaryRoleId?: number
  status?: number
  pageNum: number
  pageSize: number
}

export function getEmployeeList(params: EmployeeQuery) {
  return request.get('/system/employee/list', { params })
}

export function getEmployeeDetail(id: number) {
  return request.get(`/system/employee/${id}`)
}

export function createEmployee(data: { username: string; realName: string; phone?: string; email?: string; teamId: number; primaryRoleId: number; remark?: string }) {
  return request.post('/system/employee', data)
}

export function updateEmployee(id: number, data: { realName?: string; phone?: string; email?: string; teamId?: number; primaryRoleId?: number; remark?: string }) {
  return request.put(`/system/employee/${id}`, data)
}

export function toggleEmployeeStatus(id: number, status: number) {
  return request.put(`/system/employee/${id}/status`, null, { params: { status } })
}

export function resetEmployeePassword(id: number) {
  return request.put(`/system/employee/${id}/reset-password`)
}

// ===== Role =====

export interface RoleVO {
  id: number
  roleCode: string
  roleName: string
  description: string
  isBuiltin: number
  sortOrder: number
  status: number
  permCount: number
  userCount: number
  createdAt: string
  updatedAt: string
}

export function getRoleList() {
  return request.get('/system/role/list')
}

export function getRoleDetail(id: number) {
  return request.get(`/system/role/${id}`)
}

export function createRole(data: { roleCode: string; roleName: string; description?: string; sortOrder?: number }) {
  return request.post('/system/role', data)
}

export function updateRole(id: number, data: { roleName?: string; description?: string; sortOrder?: number; status?: number }) {
  return request.put(`/system/role/${id}`, data)
}

export function deleteRole(id: number) {
  return request.delete(`/system/role/${id}`)
}

// ===== Permission =====

export interface PermTreeNode {
  id?: number
  permCode: string
  permName: string
  module: string
  action?: string
  type: string
  parentId?: number
  sortOrder?: number
  description?: string
  children?: PermTreeNode[]
}

export function getPermTree() {
  return request.get('/system/permission/tree')
}

export function getRolePerms(roleId: number) {
  return request.get(`/system/permission/role/${roleId}`)
}

export function assignRolePerms(roleId: number, permIds: number[]) {
  return request.post('/system/permission/assign', { roleId, permIds })
}

// ===== Team =====

export interface TeamVO {
  id: number
  teamCode: string
  teamName: string
  teamType: string
  description: string
  sortOrder: number
  status: number
  supervisorName: string
  teacherCount: number
  studentCount: number
  monthNewCount: number
  createdAt: string
  updatedAt: string
}

export function getTeamList() {
  return request.get('/org/team/list')
}

export function getTeamDetail(id: number) {
  return request.get(`/org/team/${id}`)
}

export function createTeam(data: { teamCode: string; teamName: string; teamType: string; description?: string; sortOrder?: number }) {
  return request.post('/org/team', data)
}

export function updateTeam(id: number, data: { teamName?: string; teamType?: string; description?: string; sortOrder?: number; status?: number }) {
  return request.put(`/org/team/${id}`, data)
}

export function toggleTeamStatus(id: number, status: number) {
  return request.put(`/org/team/${id}/status`, null, { params: { status } })
}

export function getTeamMembers(id: number) {
  return request.get(`/org/team/${id}/members`)
}

// ===== Supervisor =====

export interface SupervisorTreeVO {
  teamId: number
  teamName: string
  teamType: string
  supervisors: {
    supervisorId: number
    supervisorName: string
    supervisorCode: string
    members: {
      memberId: number
      memberName: string
      memberCode: string
      studentCount: number
      startedAt: string
    }[]
  }[]
}

export interface SupervisorRelationVO {
  id: number
  supervisorId: number
  supervisorName: string
  memberId: number
  memberName: string
  teamId: number
  teamName: string
  startedAt: string
  status: string
}

export interface SupervisorHistoryVO {
  id: number
  supervisorId: number
  supervisorName: string
  memberId: number
  memberName: string
  teamId: number
  teamName: string
  startedAt: string
  endedAt: string
  changeReason: string
  operatorId: number
  operatorName: string
  createdAt: string
}

export function getSupervisorTree() {
  return request.get('/org/supervisor/tree')
}

export function getSupervisorList(params?: { status?: string }) {
  return request.get('/org/supervisor/list', { params })
}

export function getSupervisorHistory() {
  return request.get('/org/supervisor/history')
}

export function assignSupervisor(data: { memberId: number; supervisorId: number; teamId: number; reason?: string }) {
  return request.post('/org/supervisor/assign', data)
}

export function changeSupervisor(data: { memberId: number; newSupervisorId: number; reason: string }) {
  return request.put('/org/supervisor/change', data)
}

export function closeSupervisorRelation(id: number) {
  return request.put(`/org/supervisor/${id}/close`)
}

// ===== DataGrant =====

export interface DataGrantVO {
  id: number
  granteeEmployeeId: number
  granteeEmployeeName: string
  targetType: string
  targetId: number
  targetName: string
  grantType: string
  validUntil: string
  grantedBy: number
  grantedByName: string
  reason: string
  status: string
  createdAt: string
}

export interface DataGrantQuery {
  granteeName?: string
  targetType?: string
  grantType?: string
  status?: string
  pageNum: number
  pageSize: number
}

export function getGrantList(params: DataGrantQuery) {
  return request.get('/org/grant/list', { params })
}

export function getGrantDetail(id: number) {
  return request.get(`/org/grant/${id}`)
}

export function createGrant(data: { granteeEmployeeId: number; targetType: string; targetId: number; grantType?: string; validUntil?: string; reason?: string }) {
  return request.post('/org/grant', data)
}

export function revokeGrant(id: number) {
  return request.put(`/org/grant/${id}/revoke`)
}
