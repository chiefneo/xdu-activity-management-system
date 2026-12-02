import http from './http'

export function checkHealth() {
  return http.get('/public/health')
}

export function adminLogin(payload) {
  return http.post('/admin/auth/login', payload)
}

export function fetchAdminMe() {
  return http.get('/admin/auth/me')
}

export function listAllColleges() {
  return http.get('/admin/colleges')
}

export function createCollege(payload) {
  return http.post('/admin/colleges', payload)
}

export function toggleCollegeEnabled(id, enabled) {
  return http.patch(`/admin/colleges/${id}/enabled`, null, {
    params: { enabled }
  })
}
