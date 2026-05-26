<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getOpportunityList, createOpportunity, updateOpportunity, type OpportunityVO, type OpportunityQueryDTO, type OpportunityCreateDTO, type OpportunityUpdateDTO } from '@/api/opportunity'
import { getStudentList, type StudentListVO } from '@/api/student'
import { getEmployeeList, type EmployeeVO } from '@/api/system'
import { PRODUCT_OPTIONS } from '@/constants'

const loading = ref(false)
const opportunities = ref<OpportunityVO[]>([])
const total = ref(0)
const query = ref<OpportunityQueryDTO>({ pageNum: 1, pageSize: 20 })
const showCreate = ref(false)
const showEdit = ref(false)
const editId = ref<number>(0)
const editForm = ref<OpportunityUpdateDTO>({})
const createForm = ref<OpportunityCreateDTO>({ studentId: 0, productType: PRODUCT_OPTIONS[0].value, intentLevel: 'B' })
const studentSearch = ref('')
const studentOptions = ref<StudentListVO[]>([])
const ownerOptions = ref<EmployeeVO[]>([])

const intentLabels: Record<string, string> = { A: 'A 强意向', B: 'B 中意向', C: 'C 弱意向', D: 'D 无意向' }
const intentTagType = (i: string) => ({ A: 'danger', B: 'warning', C: 'info', D: 'info' }[i] || 'info')
const statusLabels: Record<string, string> = { open: '进行中', won: '已成交', lost: '已丢失' }
const statusTagType = (s: string) => ({ open: 'info', won: 'success', lost: 'danger' }[s] || 'info')

async function loadList() {
  loading.value = true
  try {
    const res = await getOpportunityList(query.value)
    opportunities.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.value.pageNum = 1
  loadList()
}

function handlePageChange(page: number) {
  query.value.pageNum = page
  loadList()
}

async function handleCreate() {
  try {
    await createOpportunity(createForm.value)
    ElMessage.success('商机创建成功')
    showCreate.value = false
    createForm.value = { studentId: 0, productType: PRODUCT_OPTIONS[0].value, intentLevel: 'B' }
    loadList()
  } catch (e: any) {
    ElMessage.error(e?.message || '创建失败')
  }
}

function openEdit(opp: OpportunityVO) {
  editId.value = opp.id
  editForm.value = {
    productType: opp.productType,
    intentLevel: opp.intentLevel,
    expectedAmount: opp.expectedAmount,
    status: opp.status,
    description: opp.description,
    nextAction: opp.nextAction
  }
  if (opp.expectedDealAt) {
    editForm.value.expectedDealAt = opp.expectedDealAt.substring(0, 10)
  }
  showEdit.value = true
}

async function handleEdit() {
  try {
    await updateOpportunity(editId.value, editForm.value)
    ElMessage.success('商机更新成功')
    showEdit.value = false
    loadList()
  } catch (e: any) {
    ElMessage.error(e?.message || '更新失败')
  }
}

async function searchStudents(keyword: string) {
  if (!keyword) { studentOptions.value = []; return }
  try {
    const res = await getStudentList({ keyword, pageNum: 1, pageSize: 10 })
    studentOptions.value = res.data?.records || []
  } catch { /* ignore */ }
}

function formatAmount(val: number | undefined) {
  if (val == null) return '-'
  return '¥' + val.toLocaleString()
}

function formatDate(val: string | undefined) {
  if (!val) return '-'
  return val.substring(0, 10)
}

onMounted(() => {
  loadList()
  getEmployeeList({ pageNum: 1, pageSize: 100 }).then(res => { ownerOptions.value = res.data?.records || [] }).catch(() => {})
})
</script>

<template>
  <div class="page-header">
    <div>
      <div class="page-title">🎯 商机</div>
      <div class="page-subtitle">学员意向跟踪 · 数据库表 opp_opportunity</div>
    </div>
    <button class="btn btn-primary" @click="showCreate = true">➕ 新建商机</button>
  </div>

  <div class="filter-bar">
    <div><label class="label">学员</label><input class="input" v-model="query.studentName" @keyup.enter="handleSearch" /></div>
    <div><label class="label">产品</label>
      <select class="select" v-model="query.productType">
        <option value="">全部</option>
        <option v-for="p in PRODUCT_OPTIONS" :key="p.value" :value="p.value">{{ p.label }}</option>
      </select>
    </div>
    <div><label class="label">意向等级</label>
      <select class="select" v-model="query.intentLevel">
        <option value="">全部</option>
        <option value="A">A</option>
        <option value="B">B</option>
        <option value="C">C</option>
        <option value="D">D</option>
      </select>
    </div>
    <div><label class="label">状态</label>
      <select class="select" v-model="query.status">
        <option value="">全部</option>
        <option value="open">进行中</option>
        <option value="won">已成交</option>
        <option value="lost">已丢失</option>
      </select>
    </div>
    <div class="filter-actions"><button class="btn btn-primary" @click="handleSearch">🔍 查询</button></div>
  </div>

  <table class="table">
    <thead><tr><th>商机</th><th>学员</th><th>产品</th><th>意向</th><th>预期金额</th><th>预期成交时间</th><th>负责人</th><th>下一步</th><th>状态</th><th>操作</th></tr></thead>
    <tbody>
      <tr v-for="opp in opportunities" :key="opp.id">
        <td>OP{{ opp.id?.toString().slice(-10) }}</td>
        <td><router-link :to="`/student/${opp.studentId}`">{{ opp.studentName }}</router-link></td>
        <td>{{ opp.productType }}</td>
        <td><el-tag :type="intentTagType(opp.intentLevel)" size="small">{{ intentLabels[opp.intentLevel] || opp.intentLevel }}</el-tag></td>
        <td>{{ formatAmount(opp.expectedAmount) }}</td>
        <td>{{ formatDate(opp.expectedDealAt) }}</td>
        <td>{{ opp.ownerName }}</td>
        <td>{{ opp.nextAction || '-' }}</td>
        <td><el-tag :type="statusTagType(opp.status)" size="small">{{ statusLabels[opp.status] || opp.status }}</el-tag></td>
        <td class="table-actions">
          <a href="javascript:void(0)" @click="$router.push(`/student/${opp.studentId}`)">查看</a>
          <a v-if="opp.status === 'open'" href="javascript:void(0)" @click="openEdit(opp)">编辑</a>
        </td>
      </tr>
    </tbody>
  </table>

  <div class="pagination" v-if="total > query.pageSize">
    <el-pagination background layout="prev, pager, next" :total="total" :page-size="query.pageSize" :current-page="query.pageNum" @current-change="handlePageChange" />
  </div>

  <!-- Create Dialog -->
  <el-dialog v-model="showCreate" title="新建商机" width="560px">
    <el-form label-width="100px">
      <el-form-item label="学员" required>
        <el-select v-model="createForm.studentId" filterable remote :remote-method="searchStudents" placeholder="搜索学员" style="width:100%">
          <el-option v-for="s in studentOptions" :key="s.id" :label="s.name + (s.phone ? ' (' + s.phone + ')' : '')" :value="s.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="负责人">
        <el-select v-model="createForm.ownerId" filterable placeholder="选择负责人" clearable style="width:100%">
          <el-option v-for="e in ownerOptions" :key="e.id" :label="e.realName" :value="e.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="产品">
        <el-select v-model="createForm.productType" style="width:100%">
          <el-option v-for="p in PRODUCT_OPTIONS" :key="p.value" :label="p.label" :value="p.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="意向等级">
        <el-select v-model="createForm.intentLevel" style="width:100%">
          <el-option label="A 强意向" value="A" />
          <el-option label="B 中意向" value="B" />
          <el-option label="C 弱意向" value="C" />
          <el-option label="D 无意向" value="D" />
        </el-select>
      </el-form-item>
      <el-form-item label="预期金额">
        <el-input-number v-model="createForm.expectedAmount" :min="0" :precision="2" style="width:100%" />
      </el-form-item>
      <el-form-item label="预期成交时间">
        <el-input v-model="createForm.expectedDealAt" placeholder="yyyy-MM-dd" style="width:100%" />
      </el-form-item>
      <el-form-item label="描述">
        <el-input v-model="createForm.description" type="textarea" :rows="2" />
      </el-form-item>
      <el-form-item label="下一步">
        <el-input v-model="createForm.nextAction" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="showCreate = false">取消</el-button>
      <el-button type="primary" @click="handleCreate">确认创建</el-button>
    </template>
  </el-dialog>

  <!-- Edit Dialog -->
  <el-dialog v-model="showEdit" title="编辑商机" width="560px">
    <el-form label-width="100px">
      <el-form-item label="产品">
        <el-select v-model="editForm.productType" style="width:100%">
          <el-option v-for="p in PRODUCT_OPTIONS" :key="p.value" :label="p.label" :value="p.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="意向等级">
        <el-select v-model="editForm.intentLevel" style="width:100%">
          <el-option label="A 强意向" value="A" />
          <el-option label="B 中意向" value="B" />
          <el-option label="C 弱意向" value="C" />
          <el-option label="D 无意向" value="D" />
        </el-select>
      </el-form-item>
      <el-form-item label="预期金额">
        <el-input-number v-model="editForm.expectedAmount" :min="0" :precision="2" style="width:100%" />
      </el-form-item>
      <el-form-item label="预期成交时间">
        <el-input v-model="editForm.expectedDealAt" placeholder="yyyy-MM-dd" style="width:100%" />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="editForm.status" style="width:100%">
          <el-option label="进行中" value="open" />
          <el-option label="已成交" value="won" />
          <el-option label="已丢失" value="lost" />
        </el-select>
      </el-form-item>
      <el-form-item label="描述">
        <el-input v-model="editForm.description" type="textarea" :rows="2" />
      </el-form-item>
      <el-form-item label="下一步">
        <el-input v-model="editForm.nextAction" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="showEdit = false">取消</el-button>
      <el-button type="primary" @click="handleEdit">保存</el-button>
    </template>
  </el-dialog>
</template>
