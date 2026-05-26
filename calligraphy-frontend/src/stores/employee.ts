import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import request from '@/utils/request'
import router from '@/router'

export interface EmployeeInfo {
  id: number
  username: string
  realName: string
  teamId: number
  primaryRoleId: number
  permissions: string[]
  roleCodes: string[]
}

export const useEmployeeStore = defineStore('employee', () => {
  const employee = ref<EmployeeInfo | null>(null)
  const token = ref(localStorage.getItem('satoken') || '')

  const isLoggedIn = computed(() => !!token.value)
  const isAdmin = computed(() => employee.value?.roleCodes?.includes('admin') ?? false)
  const isSupervisor = computed(() => employee.value?.roleCodes?.some(c => c.includes('supervisor')) ?? false)
  const isTeacher = computed(() => employee.value?.roleCodes?.some(c => c.includes('teacher')) ?? false)
  const permCodes = computed(() => new Set(employee.value?.permissions || []))

  function hasPerm(code: string): boolean {
    if (isAdmin.value) return true
    return permCodes.value.has(code)
  }

  async function login(username: string, password: string) {
    const data: any = await request.post('/auth/login', { username, password })
    token.value = data.token
    localStorage.setItem('satoken', data.token)
    await fetchMe()
  }

  async function fetchMe() {
    try {
      const data: any = await request.get('/auth/me')
      employee.value = data
    } catch {
      employee.value = null
    }
  }

  function logout() {
    token.value = ''
    employee.value = null
    localStorage.removeItem('satoken')
    router.push('/login')
  }

  return { employee, token, isLoggedIn, isAdmin, isSupervisor, isTeacher, permCodes, hasPerm, login, fetchMe, logout }
})
