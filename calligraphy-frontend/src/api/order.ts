import request from '@/utils/request'

// ===== Order =====

export interface OrderRecordVO {
  id: number
  orderNo: string
  studentId: number
  studentName: string
  ownerId: number
  ownerName: string
  productType: string
  amount: number
  dealAt: string
  status: string
  remark: string
  createdAt: string
}

export interface OrderStatVO {
  monthTotal: number
  monthAmount: number
  count980: number
  amount980: number
  count3980: number
  amount3980: number
  refundCount: number
  refundAmount: number
}

export interface OrderQueryDTO {
  orderNo?: string
  studentId?: number
  studentName?: string
  productType?: string
  status?: string
  pageNum: number
  pageSize: number
}

export interface OrderCreateDTO {
  studentId: number
  ownerId?: number
  productType?: string
  amount?: number
  dealAt?: string
  remark?: string
}

export interface OrderUpdateDTO {
  productType?: string
  amount?: number
  dealAt?: string
  status?: string
  remark?: string
}

export function getOrderList(data: OrderQueryDTO) {
  return request.post('/order/list', data)
}

export function createOrder(data: OrderCreateDTO) {
  return request.post('/order/create', data)
}

export function updateOrder(id: number, data: OrderUpdateDTO) {
  return request.put(`/order/${id}`, data)
}

export function getOrderDetail(id: number) {
  return request.get(`/order/${id}`)
}

export function getOrderStat() {
  return request.get('/order/stat')
}

export function getOrdersByStudent(studentId: number) {
  return request.get(`/order/student/${studentId}`)
}
