<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getPermTree, getRolePerms, assignRolePerms, type PermTreeNode } from '@/api/system'
import { getRoleList, type RoleVO } from '@/api/system'

const route = useRoute()

const roles = ref<RoleVO[]>([])
const selectedRoleId = ref<number | null>(null)
const permTree = ref<PermTreeNode[]>([])
const checkedPermIds = ref<number[]>([])
const loading = ref(false)
const saving = ref(false)

// Role icons
const roleIcons: Record<string, string> = {
  admin: '👤',
  tc_supervisor: '👥',
  tc_teacher: '🧑‍🏫',
  cc_supervisor: '👥',
  cc_teacher: '🧑‍🏫',
  ms_supervisor: '👥',
  ms_teacher: '🧑‍🏫'
}

async function fetchRoles() {
  const data: any = await getRoleList()
  roles.value = data || []

  // Auto-select from query param or first role
  const queryRoleId = route.query.roleId ? Number(route.query.roleId) : null
  if (queryRoleId) {
    selectedRoleId.value = queryRoleId
  } else if (roles.value.length > 0) {
    selectedRoleId.value = roles.value[0].id
  }
}

async function fetchPermTree() {
  const data: any = await getPermTree()
  permTree.value = data || []
}

async function fetchRolePerms() {
  if (!selectedRoleId.value) return
  loading.value = true
  try {
    const data: any = await getRolePerms(selectedRoleId.value)
    checkedPermIds.value = (data || []).map(Number)
  } finally {
    loading.value = false
  }
}

function selectRole(role: RoleVO) {
  selectedRoleId.value = role.id
}

watch(selectedRoleId, () => {
  fetchRolePerms()
})

// Checkbox helpers
function isModuleAllChecked(module: PermTreeNode): boolean {
  const allIds = getLeafIds(module)
  return allIds.length > 0 && allIds.every(id => checkedPermIds.value.includes(id))
}

function isModuleIndeterminate(module: PermTreeNode): boolean {
  const allIds = getLeafIds(module)
  const checked = allIds.filter(id => checkedPermIds.value.includes(id))
  return checked.length > 0 && checked.length < allIds.length
}

function toggleModule(module: PermTreeNode, checked: boolean) {
  const allIds = getLeafIds(module)
  if (checked) {
    allIds.forEach(id => {
      if (!checkedPermIds.value.includes(id)) checkedPermIds.value.push(id)
    })
  } else {
    checkedPermIds.value = checkedPermIds.value.filter(id => !allIds.includes(id))
  }
}

function isPermChecked(permId: number): boolean {
  return checkedPermIds.value.includes(permId)
}

function togglePerm(permId: number, checked: boolean) {
  if (checked) {
    if (!checkedPermIds.value.includes(permId)) checkedPermIds.value.push(permId)
  } else {
    checkedPermIds.value = checkedPermIds.value.filter(id => id !== permId)
  }
}

function getLeafIds(node: PermTreeNode): number[] {
  if (node.children && node.children.length > 0) {
    return node.children.flatMap(c => getLeafIds(c))
  }
  return node.id ? [node.id] : []
}

function selectAll() {
  const allIds: number[] = []
  permTree.value.forEach(m => {
    allIds.push(...getLeafIds(m))
  })
  checkedPermIds.value = allIds
}

function deselectAll() {
  checkedPermIds.value = []
}

async function handleSave() {
  if (!selectedRoleId.value) return
  saving.value = true
  try {
    await assignRolePerms(selectedRoleId.value, checkedPermIds.value)
    ElMessage.success('权限分配保存成功')
    // Refresh roles to update permCount
    fetchRoles()
  } finally {
    saving.value = false
  }
}

const selectedRoleName = ref('')
watch([() => selectedRoleId.value, roles], () => {
  const r = roles.value.find(r => r.id === selectedRoleId.value)
  selectedRoleName.value = r ? r.roleName : ''
}, { immediate: true })

onMounted(async () => {
  await fetchPermTree()
  await fetchRoles()
})
</script>

<template>
  <div class="page-header">
    <div>
      <div class="page-title">🛡️ 权限分配</div>
      <div class="page-subtitle">三层权限模型：功能权限 · 数据范围 · 学员关系权限</div>
    </div>
  </div>

  <div class="banner banner-info" v-if="selectedRoleName">
    <span>💡</span>
    <div>当前编辑：角色 <b>{{ selectedRoleName }}</b></div>
  </div>

  <div style="display:grid;grid-template-columns:280px 1fr;gap:16px">
    <!-- 左：角色列表 -->
    <div class="card" style="padding:8px">
      <div style="padding:8px 12px"><b>选择角色</b></div>
      <div style="display:grid;gap:2px">
        <div
          v-for="role in roles"
          :key="role.id"
          :class="['menu-item', { active: selectedRoleId === role.id }]"
          @click="selectRole(role)"
        >
          {{ roleIcons[role.roleCode] || '📋' }} {{ role.roleName }} ({{ role.permCount }})
        </div>
      </div>
    </div>

    <!-- 右：权限点树 -->
    <div class="card" v-if="selectedRoleId">
      <div class="card-header">
        <div class="card-title">权限点 · {{ selectedRoleName }}</div>
        <div style="display:flex;gap:8px">
          <button class="btn btn-default btn-sm" @click="selectAll">全选</button>
          <button class="btn btn-default btn-sm" @click="deselectAll">全不选</button>
          <button class="btn btn-primary btn-sm" :disabled="saving" @click="handleSave">💾 保存</button>
        </div>
      </div>

      <div class="perm-tree" v-if="!loading">
        <template v-for="module in permTree" :key="module.permCode">
          <div class="perm-node root" style="margin-bottom:8px">
            <label class="checkbox">
              <input
                type="checkbox"
                :checked="isModuleAllChecked(module)"
                :indeterminate="isModuleIndeterminate(module)"
                @change="(e: any) => toggleModule(module, e.target.checked)"
              />
              <b>{{ module.permName }}（{{ getLeafIds(module).length }}）</b>
            </label>
          </div>
          <template v-if="module.children">
            <template v-for="group in module.children" :key="group.permCode || group.permName">
              <!-- If group has children, render as sub-group -->
              <template v-if="group.children && group.children.length > 0">
                <div class="perm-node" style="margin-left:16px;margin-top:8px">
                  <label class="checkbox">
                    <input
                      type="checkbox"
                      :checked="isModuleAllChecked(group)"
                      :indeterminate="isModuleIndeterminate(group)"
                      @change="(e: any) => toggleModule(group, e.target.checked)"
                    />
                    <b>{{ group.permName }}</b>
                  </label>
                </div>
                <div v-for="perm in group.children" :key="perm.id" class="perm-node" style="margin-left:32px">
                  <label class="checkbox">
                    <input
                      type="checkbox"
                      :checked="isPermChecked(perm.id!)"
                      @change="(e: any) => togglePerm(perm.id!, e.target.checked)"
                    />
                    {{ perm.permCode }} · {{ perm.permName }}
                  </label>
                </div>
              </template>
              <!-- Leaf permission directly under module -->
              <div v-else class="perm-node" style="margin-left:20px">
                <label class="checkbox">
                  <input
                    type="checkbox"
                    :checked="isPermChecked(group.id!)"
                    @change="(e: any) => togglePerm(group.id!, e.target.checked)"
                  />
                  {{ group.permCode }} · {{ group.permName }}
                </label>
              </div>
            </template>
          </template>
          <div style="margin-top:16px"></div>
        </template>
      </div>

      <div v-else style="text-align:center;padding:40px;color:var(--gray-400)">加载中...</div>

      <div class="banner banner-warning" style="margin-top:16px">
        <span>⚠️</span>
        <div>修改角色权限将影响所有该角色的用户，立即生效。所有修改都会写入操作日志（before/after 完整 diff）。</div>
      </div>
    </div>
  </div>
</template>
