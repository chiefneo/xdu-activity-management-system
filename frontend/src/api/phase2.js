import http from './http'

// ===== 管理端：宣传页 =====
export function publishPoster(activityId, payload = {}) {
    return http.post(`/admin/activities/${activityId}/posters`, payload)
}

export function getLatestPoster(activityId) {
    return http.get(`/admin/activities/${activityId}/posters/latest`)
}

export function listPosterHistory(activityId) {
    return http.get(`/admin/activities/${activityId}/posters`)
}

// ===== 管理端：附件 =====
export function listAttachments(activityId) {
    return http.get(`/admin/activities/${activityId}/attachments`)
}

export function uploadAttachment(activityId, file) {
    const formData = new FormData()
    formData.append('file', file)
    return http.post(`/admin/activities/${activityId}/attachments`, formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
    })
}

export function deleteAttachment(activityId, attachmentId) {
    return http.delete(`/admin/activities/${activityId}/attachments/${attachmentId}`)
}

// ===== 管理端：报名名单 =====
export function listRegistrations(activityId, revealFullPhone = false) {
    return http.get(`/admin/activities/${activityId}/registrations`, {
        params: { revealFullPhone }
    })
}

// ===== 参与人公开端：宣传页与免注册报名 =====
export function getPublicPoster(publicCode) {
    return http.get(`/public/posters/${encodeURIComponent(publicCode)}`)
}

export function submitPublicRegistration(publicCode, payload) {
    return http.post(`/public/posters/${encodeURIComponent(publicCode)}/registrations`, payload)
}