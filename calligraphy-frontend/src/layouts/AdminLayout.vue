<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useEmployeeStore } from '@/stores/employee'
import { getBadges } from '@/api/dashboard'

const router = useRouter()
const route = useRoute()
const store = useEmployeeStore()

onMounted(() => {
  if (store.isLoggedIn && !store.employee) {
    store.fetchMe()
  }
  fetchBadges()
  setInterval(fetchBadges, 60000)
})

const roleCode = computed(() => {
  const codes = store.employee?.roleCodes || []
  if (codes.includes('admin')) return 'admin'
  if (codes.some(c => c.includes('supervisor'))) return 'supervisor'
  return 'teacher'
})

const isAdmin = computed(() => roleCode.value === 'admin')
const isSupervisor = computed(() => roleCode.value === 'supervisor')

const roleName = computed(() => {
  if (isAdmin.value) return '管理员'
  if (isSupervisor.value) return '主管'
  return '班主任'
})

const roleAvatar = computed(() => store.employee?.realName?.charAt(0) || '?')

const showUserMenu = ref(false)

const pendingCount = ref(0)
const unassignedCount = ref(0)

async function fetchBadges() {
  try {
    const res = await getBadges() as any
    const d = res.data || res
    pendingCount.value = d.pendingTransfers || 0
    unassignedCount.value = d.unassignedStudents || 0
  } catch {}
}

// 侧边栏菜单 - 与原型 app.js renderSidebar 完全一致
interface MenuItem {
  key: string
  icon: string
  label: string
  href: string
  badge?: string
  hidden?: boolean
}

interface MenuGroup {
  group: string
  items: MenuItem[]
}

const menus = computed<MenuGroup[]>(() => {
  const admin = isAdmin.value
  const sup = isSupervisor.value
  return [
    { group: '工作台', items: [
      { key: 'dashboard', icon: '📊', label: '工作台', href: '/dashboard' }
    ]},
    { group: '学员', items: [
      { key: 'student-list', icon: '👥', label: '学员列表', href: '/student' },
      { key: 'student-import', icon: '📥', label: '学员导入', href: '/student/import' },
      { key: 'student-unassigned', icon: '📦', label: '待分配池', href: '/student/unassigned', badge: unassignedCount.value > 0 ? String(unassignedCount.value) : undefined, hidden: !(admin || sup) },
    ]},
    { group: '流转', items: [
      { key: 'transfer-pending', icon: '📨', label: '待我接收', href: '/transfer/pending', badge: pendingCount.value > 0 ? String(pendingCount.value) : undefined },
      { key: 'transfer-initiated', icon: '📤', label: '我发起的', href: '/transfer/initiated' },
      { key: 'transfer-list', icon: '📋', label: '流转列表', href: '/transfer' },
    ]},
    { group: '聊天', items: [
      { key: 'chat-import', icon: '💬', label: '聊天记录导入', href: '/chat/import' },
    ]},
    { group: '业务', items: [
      { key: 'order-list', icon: '💰', label: '订单', href: '/order' },
      { key: 'opportunity-list', icon: '🎯', label: '商机', href: '/opportunity' },
    ]},
    ...((admin || sup) ? [{ group: '组织', items: [
      { key: 'system-team', icon: '🏢', label: '团队管理', href: '/system/team', hidden: !admin },
      { key: 'system-supervisor', icon: '🔗', label: '主管成员关系', href: '/system/supervisor' },
      { key: 'system-grant', icon: '🔐', label: '数据授权', href: '/system/grant' },
    ]}] : []),
    ...(admin ? [{ group: '系统', items: [
      { key: 'system-employee', icon: '👤', label: '员工管理', href: '/system/employee' },
      { key: 'system-role', icon: '🎭', label: '角色管理', href: '/system/role' },
      { key: 'system-permission', icon: '🛡️', label: '权限分配', href: '/system/permission' },
    ]}] : []),
    { group: '审计', items: [
      { key: 'log-operation', icon: '📜', label: '操作日志', href: '/log' },
    ]}
  ]
})

const activeKey = computed(() => {
  const path = route.path
  if (path === '/dashboard') return 'dashboard'
  if (path.includes('/student/unassigned')) return 'student-unassigned'
  if (path.includes('/student/import')) return 'student-import'
  if (path.includes('/student')) return 'student-list'
  if (path.includes('/transfer/pending')) return 'transfer-pending'
  if (path.includes('/transfer/initiated')) return 'transfer-initiated'
  if (path.includes('/transfer')) return 'transfer-list'
  if (path.includes('/chat')) return 'chat-import'
  if (path.includes('/order')) return 'order-list'
  if (path.includes('/opportunity')) return 'opportunity-list'
  if (path.includes('/system/team')) return 'system-team'
  if (path.includes('/system/supervisor')) return 'system-supervisor'
  if (path.includes('/system/grant')) return 'system-grant'
  if (path.includes('/system/employee')) return 'system-employee'
  if (path.includes('/system/role')) return 'system-role'
  if (path.includes('/system/permission')) return 'system-permission'
  if (path.includes('/log')) return 'log-operation'
  return ''
})

const breadcrumb = computed(() => {
  const matched = route.matched
  if (matched.length < 2) return ''
  const parts: string[] = [`<a href="/">首页</a>`]
  const meta = route.meta
  if (meta.title) {
    parts.push(`<b>${meta.title}</b>`)
  }
  return parts.join(' / ')
})

function handleMenuClick(href: string) {
  router.push(href)
}

function handleLogout() {
  store.logout()
}
</script>

<template>
  <div class="app">
    <!-- 侧边栏 -->
    <aside class="sidebar">
      <div class="logo">
        <div class="logo-icon">墨</div>
        <div class="logo-text">学员档案系统<small>中老年硬笔书法 · v1.0</small></div>
      </div>
      <div class="menu">
        <template v-for="group in menus" :key="group.group">
          <template v-if="group.items.filter(i => !i.hidden).length">
            <div class="menu-group">
              <div class="menu-title">{{ group.group }}</div>
              <a
                v-for="item in group.items.filter(i => !i.hidden)"
                :key="item.key"
                :class="['menu-item', { active: activeKey === item.key }]"
                @click.prevent="handleMenuClick(item.href)"
              >
                <span class="icon">{{ item.icon }}</span>
                <span>{{ item.label }}</span>
                <span v-if="item.badge" class="badge">{{ item.badge }}</span>
              </a>
            </div>
          </template>
        </template>
      </div>
    </aside>

    <!-- 顶栏 -->
    <header class="header">
      <div class="breadcrumb" v-html="breadcrumb" />
      <div class="user-chip" style="margin-left:auto;position:relative" @click="showUserMenu = !showUserMenu">
        <div class="avatar">{{ roleAvatar }}</div>
        <div>
          <div style="font-size:12.5px;font-weight:500">{{ store.employee?.realName || '...' }}</div>
          <div style="font-size:11px;color:var(--gray-400)">{{ roleName }} ▾</div>
        </div>
        <!-- Dropdown menu -->
        <div v-if="showUserMenu" class="user-dropdown">
          <router-link to="/profile" class="user-dropdown-item" @click="showUserMenu = false">⚙️ 个人中心</router-link>
          <router-link to="/profile" class="user-dropdown-item" @click="showUserMenu = false">🔑 修改密码</router-link>
          <div class="user-dropdown-divider"></div>
          <a class="user-dropdown-item" style="color:var(--danger)" @click.prevent="handleLogout">🚪 退出登录</a>
        </div>
      </div>
    </header>

    <!-- 主内容 -->
    <main class="main">
      <router-view />
    </main>
  </div>
</template>
