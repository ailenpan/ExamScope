export const API_BASE = import.meta.env.VITE_API_BASE || 'http://localhost:8080'

export function getToken() {
  return localStorage.getItem('examscope_admin_token') || ''
}

export function setToken(token) {
  localStorage.setItem('examscope_admin_token', token)
}

export function clearToken() {
  localStorage.removeItem('examscope_admin_token')
}

export async function request(path, options = {}) {
  const headers = {
    'Content-Type': 'application/json',
    ...(options.headers || {})
  }
  const token = getToken()
  if (token) headers.Authorization = `Bearer ${token}`
  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers
  })
  const body = await response.json()
  if (body.code !== 0) {
    throw new Error(body.message || '请求失败')
  }
  return body.data
}

export function login(payload) {
  return request('/api/admin/auth/login', {
    method: 'POST',
    body: JSON.stringify(payload)
  })
}

export function dashboard() {
  return request('/api/admin/dashboard')
}

export function listResource(resource, params) {
  const search = new URLSearchParams(params)
  return request(`/api/admin/resources/${resource}?${search.toString()}`)
}

export function getResource(resource, id) {
  return request(`/api/admin/resources/${resource}/${id}`)
}

export function createResource(resource, payload) {
  return request(`/api/admin/resources/${resource}`, {
    method: 'POST',
    body: JSON.stringify(payload)
  })
}

export function batchResource(resource, payload) {
  return request(`/api/admin/resources/${resource}/batch`, {
    method: 'POST',
    body: JSON.stringify(payload)
  })
}

export function updateResource(resource, id, payload) {
  return request(`/api/admin/resources/${resource}/${id}`, {
    method: 'PUT',
    body: JSON.stringify(payload)
  })
}

export function deleteResource(resource, id) {
  return request(`/api/admin/resources/${resource}/${id}`, { method: 'DELETE' })
}

export function setResourceEnabled(resource, id, enabled) {
  return request(`/api/admin/resources/${resource}/${id}/enabled`, {
    method: 'PUT',
    body: JSON.stringify({ enabled })
  })
}

export async function uploadAdminFile(file) {
  const form = new FormData()
  form.append('file', file)
  const headers = {}
  const token = getToken()
  if (token) headers.Authorization = `Bearer ${token}`
  const response = await fetch(`${API_BASE}/api/admin/uploads`, {
    method: 'POST',
    headers,
    body: form
  })
  const body = await response.json()
  if (body.code !== 0) {
    throw new Error(body.message || '上传失败')
  }
  return body.data
}
