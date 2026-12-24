import request from '@/api/request'

export function getAdminUsers(params) {
  return request.get('/admin/users', { params })
}

export function updateUserStatus(id, status) {
  return request.put(`/admin/users/${id}/status`, null, { params: { status } })
}

export function getAdminOrders(params) {
  return request.get('/admin/orders', { params })
}

export function getAdminRefunds(params) {
  return request.get('/admin/refunds', { params })
}

export function auditRefund(id, approve) {
  return request.put(`/admin/refunds/${id}/audit`, { approve })
}

// ---------------- 优惠券活动（M5） ----------------

export function getAdminCoupons(params) {
  return request.get('/admin/coupons', { params })
}

export function createAdminCoupon(data) {
  return request.post('/admin/coupons', data)
}

export function updateAdminCoupon(id, data) {
  return request.put(`/admin/coupons/${id}`, data)
}

export function updateAdminCouponStatus(id, status) {
  return request.post(`/admin/coupons/${id}/status`, { status })
}

export function deleteAdminCoupon(id) {
  return request.delete(`/admin/coupons/${id}`)
}

export function getAdminCouponStats(id) {
  return request.get(`/admin/coupons/${id}/stats`)
}

// ---------------- 排片管理（M6） ----------------

export function getAdminSchedules(params) {
  return request.get('/admin/schedules', { params })
}

export function getScheduleOptions() {
  return request.get('/admin/schedules/options')
}

export function getScheduleImpact(id) {
  return request.get(`/admin/schedules/${id}/impact`)
}

export function createSchedule(data) {
  return request.post('/admin/schedules', data)
}

export function updateSchedule(id, data) {
  return request.put(`/admin/schedules/${id}`, data)
}

export function patchScheduleStatus(id, data) {
  return request.patch(`/admin/schedules/${id}/status`, data)
}

export function deleteSchedule(id) {
  return request.delete(`/admin/schedules/${id}`)
}

// ---------------- 电影管理（A1） ----------------

export function getAdminMovies(params) {
  return request.get('/admin/movies', { params })
}

export function getAdminMovieOptions() {
  return request.get('/admin/movies/options')
}

export function getAdminMovieDetail(id) {
  return request.get(`/admin/movies/${id}`)
}

export function createAdminMovie(data) {
  return request.post('/admin/movies', data)
}

export function updateAdminMovie(id, data) {
  return request.put(`/admin/movies/${id}`, data)
}

export function patchAdminMovieStatus(id, status) {
  return request.patch(`/admin/movies/${id}/status`, null, { params: { status } })
}

export function patchAdminMovieHot(id, hot) {
  return request.patch(`/admin/movies/${id}/hot`, null, { params: { hot } })
}

export function deleteAdminMovie(id) {
  return request.delete(`/admin/movies/${id}`)
}

export function uploadMoviePoster(file) {
  const form = new FormData()
  form.append('file', file)
  return request.post('/admin/movies/upload', form, { headers: { 'Content-Type': 'multipart/form-data' } })
}

export function getAdminMovieCategories() {
  return request.get('/admin/movies/categories')
}

export function createAdminMovieCategory(data) {
  return request.post('/admin/movies/categories', data)
}

export function updateAdminMovieCategory(id, data) {
  return request.put(`/admin/movies/categories/${id}`, data)
}

export function deleteAdminMovieCategory(id) {
  return request.delete(`/admin/movies/categories/${id}`)
}

// ---------------- 影院影厅（A2） ----------------

export function getAdminCinemas(params) {
  return request.get('/admin/cinemas', { params })
}

export function getAdminCinemaOptions() {
  return request.get('/admin/cinemas/options')
}

export function getAdminCinemaDetail(id) {
  return request.get(`/admin/cinemas/${id}`)
}

export function createAdminCinema(data) {
  return request.post('/admin/cinemas', data)
}

export function updateAdminCinema(id, data) {
  return request.put(`/admin/cinemas/${id}`, data)
}

export function patchAdminCinemaStatus(id, status) {
  return request.patch(`/admin/cinemas/${id}/status`, null, { params: { status } })
}

export function deleteAdminCinema(id) {
  return request.delete(`/admin/cinemas/${id}`)
}

export function getAdminHalls(params) {
  return request.get('/admin/cinemas/halls', { params })
}

export function getAdminHallDetail(id) {
  return request.get(`/admin/cinemas/halls/${id}`)
}

export function createAdminHall(data) {
  return request.post('/admin/cinemas/halls', data)
}

export function updateAdminHall(id, data) {
  return request.put(`/admin/cinemas/halls/${id}`, data)
}

export function patchAdminHallStatus(id, status) {
  return request.patch(`/admin/cinemas/halls/${id}/status`, null, { params: { status } })
}

export function deleteAdminHall(id) {
  return request.delete(`/admin/cinemas/halls/${id}`)
}
