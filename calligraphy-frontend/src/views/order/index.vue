<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getOrderList, getOrderStat, createOrder, updateOrder, type OrderRecordVO, type OrderStatVO, type OrderQueryDTO, type OrderCreateDTO } from '@/api/order'
import { getStudentList, type StudentListVO } from '@/api/student'
import { getEmployeeList, type EmployeeVO } from '@/api/system'
import { PRODUCT_OPTIONS, PRODUCT_AMOUNT } from '@/constants'

const loading = ref(false)
const orders = ref<OrderRecordVO[]>([])
const total = ref(0)
const stat = ref<OrderStatVO | null>(null)
const query = ref<OrderQueryDTO>({ pageNum: 1, pageSize: 20 })
const showCreate = ref(false)
const createForm = ref<OrderCreateDTO>({ studentId: 0, productType: PRODUCT_OPTIONS[0].value, amount: PRODUCT_AMOUNT[PRODUCT_OPTIONS[0].value] })
const studentSearch = ref('')
const studentOptions = ref<StudentListVO[]>([])
const ownerOptions = ref<EmployeeVO[]>([])

const statusLabels: Record<string, string> = { paid: '已支付', refunded: '已退款', cancelled: '已取消' }
const statusTagType = (s: string) => ({ paid: 'success', refunded: 'danger', cancelled: 'info' }[s] || 'info')

async function loadList() {
  loading.value = true
  try {
    const res = await getOrderList(query.value)
    orders.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

async function loadStat() {
  try {
    const res = await getOrderStat()
    stat.value = res.data
  } catch { /* ignore */ }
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
    await createOrder(createForm.value)
    ElMessage.success('订单创建成功')
    showCreate.value = false
    createForm.value = { studentId: 0, productType: PRODUCT_OPTIONS[0].value, amount: PRODUCT_AMOUNT[PRODUCT_OPTIONS[0].value] }
    loadList()
    loadStat()
  } catch (e: any) {
    ElMessage.error(e?.message || '创建失败')
  }
}

async function handleCancel(order: OrderRecordVO) {
  try {
    await ElMessageBox.confirm('确认取消此订单？', '取消订单')
    await updateOrder(order.id, { status: 'cancelled' })
    ElMessage.success('订单已取消')
    loadList()
    loadStat()
  } catch { /* ignore */ }
}

async function handleRefund(order: OrderRecordVO) {
  try {
    await ElMessageBox.confirm('确认退款此订单？', '退款')
    await updateOrder(order.id, { status: 'refunded' })
    ElMessage.success('订单已退款')
    loadList()
    loadStat()
  } catch { /* ignore */ }
}

async function searchStudents(keyword: string) {
  if (!keyword) { studentOptions.value = []; return }
  try {
    const res = await getStudentList({ keyword, pageNum: 1, pageSize: 10 })
    studentOptions.value = res.data?.records || []
  } catch { /* ignore */ }
}

function onProductTypeChange(val: string) {
  createForm.value.amount = PRODUCT_AMOUNT[val] ?? 0
}

function formatAmount(val: number | undefined) {
  if (val == null) return '-'
  return '¥' + val.toLocaleString()
}

function formatDate(val: string | undefined) {
  if (!val) return '-'
  return val.substring(5, 16)
}

onMounted(() => {
  loadList()
  loadStat()
  getEmployeeList({ pageNum: 1, pageSize: 100 }).then(res => { ownerOptions.value = res.data?.records || [] }).catch(() => {})
})
</script>

<template>
  <div class="page-header">
    <div>
      <div class="page-title">💰 订单</div>
      <div class="page-subtitle">订单创建后会同步学员主表 deal_status 与 purchased_products</div>
    </div>
    <button class="btn btn-primary" @click="showCreate = true">➕ 新建订单</button>
  </div>

  <div class="stat-grid" v-if="stat">
    <div class="stat-card"><div class="stat-label">本月成交</div><div class="stat-value">{{ stat.monthTotal }}</div><div class="stat-trend">¥{{ stat.monthAmount?.toLocaleString() }}</div></div>
    <div class="stat-card"><div class="stat-label">980 套餐</div><div class="stat-value">{{ stat.count980 }}</div><div class="stat-trend">¥{{ stat.amount980?.toLocaleString() }}</div></div>
    <div class="stat-card"><div class="stat-label">3980 套餐</div><div class="stat-value">{{ stat.count3980 }}</div><div class="stat-trend">¥{{ stat.amount3980?.toLocaleString() }}</div></div>
    <div class="stat-card"><div class="stat-label">退款</div><div class="stat-value text-danger">{{ stat.refundCount }}</div><div class="stat-trend down">¥{{ stat.refundAmount?.toLocaleString() }}</div></div>
  </div>

  <div class="filter-bar">
    <div><label class="label">订单号</label><input class="input" v-model="query.orderNo" @keyup.enter="handleSearch" /></div>
    <div><label class="label">学员</label><input class="input" v-model="query.studentName" @keyup.enter="handleSearch" /></div>
    <div><label class="label">产品</label>
      <select class="select" v-model="query.productType">
        <option value="">全部</option>
        <option v-for="p in PRODUCT_OPTIONS" :key="p.value" :value="p.value">{{ p.label }}</option>
      </select>
    </div>
    <div><label class="label">状态</label>
      <select class="select" v-model="query.status">
        <option value="">全部</option>
        <option value="paid">已支付</option>
        <option value="refunded">已退款</option>
        <option value="cancelled">已取消</option>
      </select>
    </div>
    <div class="filter-actions"><button class="btn btn-primary" @click="handleSearch">🔍 查询</button></div>
  </div>

  <table class="table">
    <thead><tr><th>订单号</th><th>学员</th><th>产品</th><th>金额</th><th>负责人</th><th>成交时间</th><th>状态</th><th>操作</th></tr></thead>
    <tbody>
      <tr v-for="order in orders" :key="order.id" :style="{ opacity: order.status === 'cancelled' ? 0.5 : 1 }">
        <td><a href="javascript:void(0)">{{ order.orderNo }}</a></td>
        <td><router-link :to="`/student/${order.studentId}`">{{ order.studentName }}</router-link></td>
        <td>{{ order.productType }}</td>
        <td>{{ formatAmount(order.amount) }}</td>
        <td>{{ order.ownerName }}</td>
        <td>{{ formatDate(order.dealAt) }}</td>
        <td><el-tag :type="statusTagType(order.status)" size="small">{{ statusLabels[order.status] || order.status }}</el-tag></td>
        <td class="table-actions">
          <a href="javascript:void(0)" @click="$router.push(`/student/${order.studentId}`)">查看</a>
          <a v-if="order.status === 'paid'" href="javascript:void(0)" @click="handleRefund(order)">退款</a>
          <a v-if="order.status === 'paid'" href="javascript:void(0)" @click="handleCancel(order)">取消</a>
        </td>
      </tr>
    </tbody>
  </table>

  <div class="pagination" v-if="total > query.pageSize">
    <el-pagination background layout="prev, pager, next" :total="total" :page-size="query.pageSize" :current-page="query.pageNum" @current-change="handlePageChange" />
  </div>

  <!-- Create Dialog -->
  <el-dialog v-model="showCreate" title="新建订单" width="520px">
    <el-form label-width="90px">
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
      <el-form-item label="产品" required>
        <el-select v-model="createForm.productType" @change="onProductTypeChange" style="width:100%">
          <el-option v-for="p in PRODUCT_OPTIONS" :key="p.value" :label="p.label" :value="p.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="金额">
        <el-input-number v-model="createForm.amount" :min="0" :precision="2" style="width:100%" />
      </el-form-item>
      <el-form-item label="备注">
        <el-input v-model="createForm.remark" type="textarea" :rows="2" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="showCreate = false">取消</el-button>
      <el-button type="primary" @click="handleCreate">确认创建</el-button>
    </template>
  </el-dialog>
</template>
