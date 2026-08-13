import { reactive } from 'vue'

export const notificationState = reactive({
  toasts: [],
  dialog: null
})

let nextToastId = 1

export function notify(message, type = 'info', duration = 3500) {
  const text = String(message ?? '')
  const inferredType = type === 'info'
    ? (/^(✅|🎉)|thành công/i.test(text) ? 'success' : /^(❌)|lỗi|không thể/i.test(text) ? 'error' : 'info')
    : type
  const id = nextToastId++
  notificationState.toasts.push({ id, message: text, type: inferredType })
  window.setTimeout(() => dismissToast(id), duration)
}

export function dismissToast(id) {
  const index = notificationState.toasts.findIndex(toast => toast.id === id)
  if (index >= 0) notificationState.toasts.splice(index, 1)
}

export function confirmDialog(message, options = {}) {
  return openDialog({
    kind: 'confirm',
    title: options.title || 'Xác nhận thao tác',
    message,
    confirmText: options.confirmText || 'Xác nhận',
    cancelText: options.cancelText || 'Hủy'
  })
}

export function promptDialog(message, defaultValue = '', options = {}) {
  return openDialog({
    kind: 'prompt',
    title: options.title || 'Nhập thông tin',
    message,
    value: defaultValue,
    placeholder: options.placeholder || '',
    confirmText: options.confirmText || 'Đồng ý',
    cancelText: options.cancelText || 'Hủy'
  })
}

function openDialog(dialog) {
  if (notificationState.dialog?.resolve) notificationState.dialog.resolve(null)
  return new Promise(resolve => {
    notificationState.dialog = { ...dialog, resolve }
  })
}

export function closeDialog(confirmed) {
  const dialog = notificationState.dialog
  if (!dialog) return
  notificationState.dialog = null
  if (!confirmed) {
    dialog.resolve(dialog.kind === 'confirm' ? false : null)
    return
  }
  dialog.resolve(dialog.kind === 'confirm' ? true : dialog.value)
}
