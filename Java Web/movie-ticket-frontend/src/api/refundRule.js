import request from './request'

export function getRefundRules(params) {
  return request.get('/admin/refund-rules', { params })
}

export function getRefundRule(id) {
  return request.get(`/admin/refund-rules/${id}`)
}

export function createRefundRule(data) {
  return request.post('/admin/refund-rules', data)
}

export function updateRefundRule(id, data) {
  return request.put(`/admin/refund-rules/${id}`, data)
}

export function patchRefundRuleStatus(id, status) {
  return request.patch(`/admin/refund-rules/${id}/status`, { status })
}

export function deleteRefundRule(id) {
  return request.delete(`/admin/refund-rules/${id}`)
}

export function previewRefundRule(data) {
  return request.post('/admin/refund-rules/preview', data)
}
