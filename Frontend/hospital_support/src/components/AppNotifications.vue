<script setup>
import { nextTick, ref, watch } from 'vue'
import { closeDialog, dismissToast, notificationState } from '../services/notification'

const inputRef = ref(null)

watch(() => notificationState.dialog, async dialog => {
  if (dialog?.kind === 'prompt') {
    await nextTick()
    inputRef.value?.focus()
    inputRef.value?.select()
  }
})
</script>

<template>
  <Teleport to="body">
    <div class="fixed right-5 top-5 z-10000 flex w-[min(390px,calc(100vw-2.5rem))] flex-col gap-3">
      <TransitionGroup name="toast">
        <button
          v-for="toast in notificationState.toasts"
          :key="toast.id"
          type="button"
          class="flex items-start gap-3 rounded-2xl border bg-white px-4 py-3 text-left shadow-xl"
          :class="{
            'border-emerald-200': toast.type === 'success',
            'border-red-200': toast.type === 'error',
            'border-blue-200': toast.type === 'info'
          }"
          @click="dismissToast(toast.id)"
        >
          <span
            class="mt-0.5 grid h-7 w-7 shrink-0 place-items-center rounded-full text-sm font-bold text-white"
            :class="toast.type === 'success' ? 'bg-emerald-500' : toast.type === 'error' ? 'bg-red-500' : 'bg-blue-500'"
          >{{ toast.type === 'success' ? '✓' : toast.type === 'error' ? '!' : 'i' }}</span>
          <span class="whitespace-pre-line text-sm font-medium leading-6 text-slate-700">{{ toast.message }}</span>
        </button>
      </TransitionGroup>
    </div>

    <Transition name="modal">
      <div
        v-if="notificationState.dialog"
        class="fixed inset-0 z-10001 grid place-items-center bg-slate-950/45 p-4 backdrop-blur-xs"
        @click.self="closeDialog(false)"
      >
        <form class="w-full max-w-md rounded-3xl bg-white p-6 shadow-2xl" @submit.prevent="closeDialog(true)">
          <div class="mb-4 flex items-start gap-4">
            <div class="grid h-11 w-11 shrink-0 place-items-center rounded-2xl bg-blue-100 text-xl font-bold text-blue-600">?</div>
            <div>
              <h2 class="text-lg font-bold text-slate-900">{{ notificationState.dialog.title }}</h2>
              <p class="mt-1 whitespace-pre-line text-sm leading-6 text-slate-600">{{ notificationState.dialog.message }}</p>
            </div>
          </div>
          <input
            v-if="notificationState.dialog.kind === 'prompt'"
            ref="inputRef"
            v-model="notificationState.dialog.value"
            :placeholder="notificationState.dialog.placeholder"
            class="mb-5 w-full rounded-xl border border-slate-300 px-4 py-3 outline-hidden focus:border-blue-500 focus:ring-4 focus:ring-blue-100"
          />
          <div class="flex justify-end gap-3">
            <button type="button" class="rounded-xl px-4 py-2.5 font-semibold text-slate-600 hover:bg-slate-100" @click="closeDialog(false)">
              {{ notificationState.dialog.cancelText }}
            </button>
            <button type="submit" class="rounded-xl bg-blue-600 px-5 py-2.5 font-semibold text-white shadow-sm hover:bg-blue-700">
              {{ notificationState.dialog.confirmText }}
            </button>
          </div>
        </form>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.toast-enter-active,.toast-leave-active,.modal-enter-active,.modal-leave-active{transition:all .2s ease}.toast-enter-from,.toast-leave-to{opacity:0;transform:translateX(24px)}.modal-enter-from,.modal-leave-to{opacity:0}
</style>
