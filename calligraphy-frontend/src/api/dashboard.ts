import request from '@/utils/request'

export interface TeamDistribution {
  stage: string
  total: number
  active: number
}

export interface TransferFunnel {
  initiated: number
  submitted: number
  accepted: number
  rejected: number
  cancelled: number
  acceptRate: number
  rejectRate: number
}

export interface RecentActivity {
  time: string
  title: string
  desc: string
  type: string
}

export interface DashboardVO {
  activeStudents: number
  weeklyNew: number
  pendingTransfers: number
  weeklyDeals: number
  weeklyDealDetail: string
  teamDistribution: TeamDistribution[]
  transferFunnel: TransferFunnel
  recentActivities: RecentActivity[]
}

export function getDashboard() {
  return request({ url: '/dashboard', method: 'get' })
}

export function getBadges() {
  return request({ url: '/dashboard/badges', method: 'get' })
}
