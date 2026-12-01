export interface ApiResult<T> {
  code: string
  message: string
  data: T
  timestamp?: string
}

export interface TenantSession {
  tenantId: string
  orgId: string
  siteId: string
  userId: string
  role: string
  label: string
}

export const defaultSession: TenantSession = {
  tenantId: 'T001',
  orgId: 'O001',
  siteId: 'ALL',
  userId: 'admin',
  role: 'HQ_ADMIN',
  label: '机构总部管理员',
}

let currentSession: TenantSession = { ...defaultSession }

export function setSession(s: TenantSession) {
  currentSession = { ...s }
}

export function getSession(): TenantSession {
  return currentSession
}

export async function apiRequest<T>(path: string, options: RequestInit = {}): Promise<T> {
  const res = await fetch(path, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      'X-Tenant-Id': currentSession.tenantId,
      'X-Org-Id': currentSession.orgId,
      'X-Site-Id': currentSession.siteId,
      'X-User-Id': currentSession.userId,
      'X-User-Role': currentSession.role,
      ...(options.headers || {}),
    },
  })
  const json = (await res.json()) as ApiResult<T>
  if (!res.ok || (json.code && json.code !== 'OK')) {
    throw new Error(`[${json.code || res.status}] ${json.message || '请求失败'}`)
  }
  return json.data
}
