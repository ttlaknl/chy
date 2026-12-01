/**
 * 推广二维码/短链接 30 天保护期归因本地缓存 SDK (FR-05.2 / AC-27)
 */

export interface AttributionContext {
  shortCode: string
  materialId?: string
  capturedAt: number
  expireAt: number
}

const STORAGE_KEY = 'longcare_promo_attribution'

export function capturePromoTouch(shortCode: string, windowDays = 30): AttributionContext {
  const now = Date.now()
  const ctx: AttributionContext = {
    shortCode,
    capturedAt: now,
    expireAt: now + windowDays * 24 * 3600 * 1000,
  }
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(ctx))
  } catch {
    // uni.setStorageSync in小程序宿主环境
  }
  return ctx
}

export function getActiveAttribution(): AttributionContext | null {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (!raw) return null
    const parsed = JSON.parse(raw) as AttributionContext
    return parsed.expireAt > Date.now() ? parsed : null
  } catch {
    return null
  }
}
