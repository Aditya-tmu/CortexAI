import axios from 'axios'

// Keep JWT strictly in memory (never localStorage/sessionStorage).
let authToken = null
let onUnauthorizedHandler = null

export function setAuthToken(token) {
  authToken = token || null
}

export function clearAuthToken() {
  authToken = null
}

export function setUnauthorizedHandler(handler) {
  onUnauthorizedHandler = handler
}

const baseURL = import.meta.env.VITE_API_BASE_URL || '/api'

export const api = axios.create({
  baseURL,
})

api.interceptors.request.use((config) => {
  if (authToken) {
    config.headers = config.headers || {}
    config.headers.Authorization = `Bearer ${authToken}`
  }
  return config
})

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error?.response?.status
    const url = error?.config?.url || ''
    if (status === 401 && !url.includes('/auth/') && onUnauthorizedHandler) {
      onUnauthorizedHandler()
    }
    return Promise.reject(error)
  }
)

export function extractErrorMessage(err, fallback = 'Something went wrong. Please try again.') {
  const data = err?.response?.data
  if (typeof data === 'string' && data.trim()) {
    return data
  }
  if (data?.message) {
    return data.message
  }
  if (data?.error) {
    return data.error
  }
  if (err?.message) {
    return err.message
  }
  return fallback
}
