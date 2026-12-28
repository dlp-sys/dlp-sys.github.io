import request from '@/api/request'

/** 电子票状态统计（含当前服务器时间与宽限配置） */
export function getAdminTicketStats() {
  return request.get('/admin/tickets/stats')
}

/** 分页查询电子票 */
export function getAdminTickets(params) {
  return request.get('/admin/tickets', { params })
}

/** 查询单张电子票 */
export function getAdminTicket(id) {
  return request.get(`/admin/tickets/${id}`)
}

/** 输入核销码或二维码内容核验 */
export function verifyTicketByCode(code) {
  return request.post('/admin/tickets/verify', { code })
}

/** 按票 ID 核验 */
export function verifyTicketById(id) {
  return request.patch(`/admin/tickets/${id}/verify`)
}

/** 手动扫描并自动过期超时未核验的票 */
export function expireOverdueTickets() {
  return request.post('/admin/tickets/expire')
}
