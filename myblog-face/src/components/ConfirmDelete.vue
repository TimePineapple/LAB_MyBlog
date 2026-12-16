<script setup>
import { ref, shallowRef } from 'vue'

const emit = defineEmits(['confirm'])
const dialog = ref(null)
const pending = shallowRef(null)

function open(request) {
  pending.value = request
  dialog.value.returnValue = ''
  dialog.value.showModal()
}

function close(event) {
  const request = pending.value
  pending.value = null
  if (dialog.value === event.currentTarget && event.currentTarget.returnValue === 'delete' && request) {
    emit('confirm', request.value)
  }
}

defineExpose({ open })
</script>

<template>
  <dialog ref="dialog" class="glass-surface" role="alertdialog" aria-labelledby="delete-heading" aria-describedby="delete-description" @close="close">
    <h2 id="delete-heading">{{ pending?.title }}</h2>
    <p id="delete-description">{{ pending?.description }}</p>
    <form method="dialog" class="action-row">
      <button class="button" value="cancel" autofocus>取消</button>
      <button class="button danger" value="delete">确认删除</button>
    </form>
  </dialog>
</template>
