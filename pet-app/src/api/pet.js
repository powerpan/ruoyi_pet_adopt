import request from '@/utils/request'

export function getProfile(config = {}) {
  return request({ url: '/app/pet/profile', method: 'get', ...config })
}

export function listPets(params, config = {}) {
  return request({ url: '/app/pet/pets', method: 'get', params, ...config })
}

export function addPet(data) {
  return request({ url: '/app/pet/pets', method: 'post', data })
}

export function updatePet(data) {
  return request({ url: '/app/pet/pets', method: 'put', data })
}

export function deletePets(ids) {
  return request({ url: '/app/pet/pets/' + ids, method: 'delete' })
}

export function updateProfile(data, config = {}) {
  return request({ url: '/app/pet/profile', method: 'put', data, ...config })
}

export function listAdoptions(params) {
  return request({ url: '/app/pet/adoptions', method: 'get', params, headers: { isToken: false } })
}

export function listMyAdoptions(params) {
  return request({ url: '/app/pet/adoptions/mine', method: 'get', params })
}

export function getAdoption(id) {
  return request({ url: '/app/pet/adoptions/' + id, method: 'get', headers: { isToken: false } })
}

export function createAdoption(data) {
  return request({ url: '/app/pet/adoptions', method: 'post', data })
}

export function updateAdoption(data) {
  return request({ url: '/app/pet/adoptions', method: 'put', data })
}

export function deleteAdoptions(ids) {
  return request({ url: '/app/pet/adoptions/' + ids, method: 'delete' })
}

export function applyAdoption(id, data) {
  return request({ url: `/app/pet/adoptions/${id}/applications`, method: 'post', data })
}

export function listMyAdoptionApplications(params) {
  return request({ url: '/app/pet/adoption-applications/mine', method: 'get', params })
}

export function listReceivedAdoptionApplications(params) {
  return request({ url: '/app/pet/adoption-applications/received', method: 'get', params })
}

export function updateAdoptionApplicationStatus(data) {
  return request({ url: '/app/pet/adoption-applications/status', method: 'put', data })
}

export function listAdoptionApplicationMessages(applicationId) {
  return request({ url: `/app/pet/adoption-applications/${applicationId}/messages`, method: 'get' })
}

export function sendAdoptionApplicationMessage(applicationId, data) {
  return request({ url: `/app/pet/adoption-applications/${applicationId}/messages`, method: 'post', data })
}

export function updateMyAdoptionApplication(data) {
  return request({ url: '/app/pet/adoption-applications', method: 'put', data })
}

export function withdrawAdoptionApplication(id) {
  return request({ url: `/app/pet/adoption-applications/${id}/withdraw`, method: 'post' })
}

export function confirmAdoptionApplication(id) {
  return request({ url: `/app/pet/adoption-applications/${id}/confirm`, method: 'post' })
}

export function listAdoptionFollowups(params) {
  return request({ url: '/app/pet/adoption-followups', method: 'get', params })
}

export function submitAdoptionFollowup(id, data) {
  return request({ url: `/app/pet/adoption-followups/${id}/submit`, method: 'post', data })
}

export function listNotifications(params) {
  return request({ url: '/app/pet/notifications', method: 'get', params })
}

export function getUnreadNotificationCount(config = {}) {
  return request({ url: '/app/pet/notifications/unread-count', method: 'get', ...config })
}

export function readNotification(id) {
  return request({ url: `/app/pet/notifications/${id}/read`, method: 'put' })
}

export function readAllNotifications() {
  return request({ url: '/app/pet/notifications/read-all', method: 'put' })
}

export function deleteNotifications(ids) {
  return request({ url: '/app/pet/notifications/' + ids, method: 'delete' })
}
