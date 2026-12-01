import { reactive } from 'vue'

export interface ToastItem {
  id: number
  message: string
  tone?: 'ok' | 'err'
}

export const toastState = reactive<{ items: ToastItem[] }>({
  items: [],
})

let nextId = 1
export function showToast(message: string, tone: 'ok' | 'err' = 'ok') {
  const id = nextId++
  toastState.items.push({ id, message, tone })
  setTimeout(() => {
    const idx = toastState.items.findIndex((t) => t.id === id)
    if (idx >= 0) toastState.items.splice(idx, 1)
  }, 3800)
}
