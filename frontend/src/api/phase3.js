import http from './http'

// ===== 管理端：签到策略、动态令牌与实时统计 =====
export function getCheckinPolicy(activityId) {
  return http.get(`/admin/activities/${activityId}/checkin-policy`)
}

export function saveCheckinPolicy(activityId, payload) {
  return http.put(`/admin/activities/${activityId}/checkin-policy`, payload)
}

export function issueDynamicCheckinToken(activityId) {
  return http.post(`/admin/activities/${activityId}/checkin-tokens`)
}

export function getCheckinStats(activityId) {
  return http.get(`/admin/activities/${activityId}/checkin-stats`)
}

// ===== 参与人公开端：签到详情与提交签到 =====
export function getPublicCheckinInfo(activityId) {
  return http.get(`/public/activities/${activityId}/checkin-info`)
}

export function submitPublicCheckin(activityId, payload) {
  return http.post(`/public/activities/${activityId}/checkins`, payload)
}
