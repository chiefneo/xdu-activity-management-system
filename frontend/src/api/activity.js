import http from './http'

export function queryActivities(params) {
    return http.get('/admin/activities', { params })
}

export function getActivityDetail(activityId) {
    return http.get(`/admin/activities/${activityId}`)
}

export function createActivity(payload) {
    return http.post('/admin/activities', payload)
}

export function updateActivity(activityId, payload) {
    return http.put(`/admin/activities/${activityId}`, payload)
}

export function deleteActivity(activityId) {
    return http.delete(`/admin/activities/${activityId}`)
}