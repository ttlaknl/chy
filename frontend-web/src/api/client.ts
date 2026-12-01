import { reactive } from 'vue'

export interface ApiResult<T> {
  code: string
  message: string
  data: T
  timestamp?: string
}

export interface TenantSession {
  id?: string
  tenantId: string
  orgId: string
  siteId: string
  userId: string
  role: string
  tabLabel?: string
  displayName: string
  shortLabel: string
  defaultRoute?: string
  linkedStaffId?: string | null
  linkedCustomerId?: string | null
}

export const sessionState = reactive<{
  accounts: TenantSession[]
  current: TenantSession | null
}>({
  accounts: [],
  current: null,
})

export function setSession(s: TenantSession) {
  sessionState.current = { ...s }
}

export function getSession(): TenantSession | null {
  return sessionState.current
}

export async function loadDbAccounts(): Promise<TenantSession[]> {
  const accounts = await apiRequest<TenantSession[]>('/api/auth/accounts')
  sessionState.accounts = accounts
  if (!sessionState.current && accounts.length > 0) {
    sessionState.current = { ...accounts[0] }
  }
  return accounts
}

export async function apiRequest<T>(path: string, options: RequestInit = {}): Promise<T> {
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    ...((options.headers as Record<string, string>) || {}),
  }
  if (sessionState.current) {
    headers['X-Tenant-Id'] = sessionState.current.tenantId
    headers['X-Org-Id'] = sessionState.current.orgId
    headers['X-Site-Id'] = sessionState.current.siteId
    headers['X-User-Id'] = sessionState.current.userId
    headers['X-User-Role'] = sessionState.current.role
  }

  const res = await fetch(path, { ...options, headers })
  const json = (await res.json()) as ApiResult<T>
  if (!res.ok || (json.code && json.code !== 'OK')) {
    throw new Error(`[${json.code || res.status}] ${json.message || '请求失败'}`)
  }
  return json.data
}
