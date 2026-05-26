import { createRouter, createWebHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录', blank: true }
  },
  {
    path: '/',
    component: () => import('@/layouts/AdminLayout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'Dashboard', component: () => import('@/views/dashboard/index.vue'), meta: { title: '工作台', icon: '📊', key: 'dashboard' } },
      // 学员
      { path: 'student', name: 'StudentList', component: () => import('@/views/student/index.vue'), meta: { title: '学员列表', icon: '👥', key: 'student-list' } },
      { path: 'student/create', name: 'StudentCreate', component: () => import('@/views/student/create.vue'), meta: { title: '新增学员', key: 'student-create' } },
      { path: 'student/:id', name: 'StudentDetail', component: () => import('@/views/student/detail.vue'), meta: { title: '学员详情', key: 'student-detail' } },
      { path: 'student/import', name: 'StudentImport', component: () => import('@/views/student/import.vue'), meta: { title: '学员导入', icon: '📥', key: 'student-import' } },
      { path: 'student/unassigned', name: 'StudentUnassigned', component: () => import('@/views/student/unassigned.vue'), meta: { title: '待分配池', icon: '📦', key: 'student-unassigned' } },
      // 流转
      { path: 'transfer/create', name: 'TransferCreate', component: () => import('@/views/transfer/create.vue'), meta: { title: '发起流转', key: 'transfer-create' } },
      { path: 'transfer/pending', name: 'TransferPending', component: () => import('@/views/transfer/pending.vue'), meta: { title: '待我接收', icon: '📨', key: 'transfer-pending' } },
      { path: 'transfer/initiated', name: 'TransferInitiated', component: () => import('@/views/transfer/initiated.vue'), meta: { title: '我发起的', icon: '📤', key: 'transfer-initiated' } },
      { path: 'transfer/:id', name: 'TransferDetail', component: () => import('@/views/transfer/detail.vue'), meta: { title: '流转详情', key: 'transfer-detail' } },
      { path: 'transfer', name: 'TransferList', component: () => import('@/views/transfer/index.vue'), meta: { title: '流转列表', icon: '📋', key: 'transfer-list' } },
      // 聊天
      { path: 'chat/import', name: 'ChatImport', component: () => import('@/views/chat/import.vue'), meta: { title: '聊天记录导入', icon: '💬', key: 'chat-import' } },
      { path: 'chat/viewer/:studentId', name: 'ChatViewerPage', component: () => import('@/views/chat/viewer.vue'), meta: { title: '聊天查看', key: 'chat-viewer' } },
      // 业务
      { path: 'order', name: 'OrderList', component: () => import('@/views/order/index.vue'), meta: { title: '订单', icon: '💰', key: 'order-list' } },
      { path: 'opportunity', name: 'OpportunityList', component: () => import('@/views/opportunity/index.vue'), meta: { title: '商机', icon: '🎯', key: 'opportunity-list' } },
      // 组织
      { path: 'system/team', name: 'SystemTeam', component: () => import('@/views/system/team.vue'), meta: { title: '团队管理', icon: '🏢', key: 'system-team' } },
      { path: 'system/supervisor', name: 'SystemSupervisor', component: () => import('@/views/system/supervisor.vue'), meta: { title: '主管成员关系', icon: '🔗', key: 'system-supervisor' } },
      { path: 'system/grant', name: 'SystemGrant', component: () => import('@/views/system/grant.vue'), meta: { title: '数据授权', icon: '🔐', key: 'system-grant' } },
      // 系统
      { path: 'system/employee', name: 'SystemEmployee', component: () => import('@/views/system/employee.vue'), meta: { title: '员工管理', icon: '👤', key: 'system-employee' } },
      { path: 'system/role', name: 'SystemRole', component: () => import('@/views/system/role.vue'), meta: { title: '角色管理', icon: '🎭', key: 'system-role' } },
      { path: 'system/permission', name: 'SystemPermission', component: () => import('@/views/system/permission.vue'), meta: { title: '权限分配', icon: '🛡️', key: 'system-permission' } },
      // 个人
      { path: 'profile', name: 'Profile', component: () => import('@/views/profile/index.vue'), meta: { title: '个人中心', key: 'profile' } },
      // 审计
      { path: 'log', name: 'LogOperation', component: () => import('@/views/log/index.vue'), meta: { title: '操作日志', icon: '📜', key: 'log-operation' } },
      { path: 'log/login', name: 'LogLogin', component: () => import('@/views/log/index.vue'), meta: { title: '登录日志', key: 'log-login' } },
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, _from, next) => {
  const token = localStorage.getItem('satoken')
  if (to.name !== 'Login' && !token) {
    next({ name: 'Login' })
  } else {
    next()
  }
})

export default router
