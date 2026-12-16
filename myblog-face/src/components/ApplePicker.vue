<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = defineProps({
  id: { type: String, required: true },
  options: { type: Array, required: true },
  editable: Boolean,
  disabled: Boolean,
  readonly: Boolean,
  required: Boolean,
  maxlength: Number,
})
const model = defineModel({ type: String, required: true })
const control = ref(null)
const trigger = ref(null)
const popup = ref(null)
const position = ref({})
const opensUp = ref(false)
const open = ref(false)
const query = ref('')
const active = ref(-1)
let typeahead = ''
let lastKeyAt = 0

const labelId = computed(() => props.id + '-label')
const valueId = computed(() => props.id + '-value')
const menuId = computed(() => props.id + '-options')
const selected = computed(() => props.options.find(option => option.value === model.value))
const unavailable = computed(() => props.disabled || props.readonly)
const choices = computed(() => {
  const search = query.value.trim().toLocaleLowerCase()
  return search ? props.options.filter(option => option.label.toLocaleLowerCase().includes(search)) : props.options
})
const expanded = computed(() => open.value && !unavailable.value && choices.value.length > 0)
const optionId = index => menuId.value + '-' + index

function close() {
  open.value = false
  active.value = -1
  typeahead = ''
}

function openAll(direction = 1) {
  if (unavailable.value) return
  query.value = ''
  const current = props.options.findIndex(option => option.value === model.value)
  active.value = current >= 0 ? current : direction < 0 ? props.options.length - 1 : 0
  open.value = true
}

function toggle() {
  if (expanded.value) close()
  else openAll()
}

function toggleSuggestions() {
  trigger.value?.focus({ preventScroll: true })
  toggle()
}

function updateInput(event) {
  if (event.isComposing || unavailable.value) return
  const value = event.currentTarget.value
  model.value = value
  query.value = value
  active.value = -1
  open.value = true
}

function choose(option) {
  if (unavailable.value) return
  model.value = option.value
  close()
  trigger.value?.focus({ preventScroll: true })
}

function onKey(event) {
  if (event.isComposing || event.keyCode === 229 || unavailable.value) return
  const { key } = event
  if (key === 'Escape' && open.value) {
    event.preventDefault()
    close()
    return
  }
  if (key === 'ArrowDown' || key === 'ArrowUp') {
    if (event.altKey || event.ctrlKey || event.metaKey || event.shiftKey) return
    event.preventDefault()
    const direction = key === 'ArrowDown' ? 1 : -1
    if (!expanded.value) openAll(direction)
    else if (active.value < 0) active.value = direction > 0 ? 0 : choices.value.length - 1
    else active.value = Math.min(choices.value.length - 1, Math.max(0, active.value + direction))
    return
  }
  if (expanded.value && (key === 'Enter' || (!props.editable && key === ' '))) {
    if (choices.value[active.value]) {
      event.preventDefault()
      choose(choices.value[active.value])
    }
    return
  }
  if (props.editable || event.altKey || event.ctrlKey || event.metaKey) return
  if (expanded.value && (key === 'Home' || key === 'End')) {
    event.preventDefault()
    active.value = key === 'Home' ? 0 : choices.value.length - 1
  } else if (key.length === 1 && key !== ' ') {
    const time = Date.now()
    typeahead = (time - lastKeyAt < 650 ? typeahead : '') + key.toLocaleLowerCase()
    lastKeyAt = time
    const match = props.options.findIndex(option => option.label.toLocaleLowerCase().startsWith(typeahead))
    if (match >= 0) {
      event.preventDefault()
      if (!expanded.value) openAll()
      active.value = match
    }
  }
}

function placeMenu() {
  if (!expanded.value || !control.value) return
  const anchor = control.value.getBoundingClientRect()
  const viewport = window.visualViewport
  const top = (viewport?.offsetTop ?? 0) + 8
  const bottom = top + (viewport?.height ?? window.innerHeight) - 16
  const left = (viewport?.offsetLeft ?? 0) + 8
  const right = left + (viewport?.width ?? window.innerWidth) - 16
  const gap = 6
  const above = anchor.top - top - gap
  const below = bottom - anchor.bottom - gap
  opensUp.value = below < choices.value.length * 44 + 14 && above > below
  const width = Math.min(Math.max(anchor.width, 176), right - left)
  position.value = {
    left: Math.max(left, Math.min(anchor.left, right - width)) + 'px',
    width: width + 'px',
    maxHeight: Math.max(44, opensUp.value ? above : below) + 'px',
    top: opensUp.value ? undefined : anchor.bottom + gap + 'px',
    bottom: opensUp.value ? window.innerHeight - anchor.top + gap + 'px' : undefined,
  }
}

function outside(event) {
  if (!control.value?.contains(event.target) && !popup.value?.contains(event.target)) close()
}

watch([expanded, choices], placeMenu, { flush: 'post' })
watch(active, async (index) => {
  if (index < 0 || !expanded.value) return
  await nextTick()
  popup.value?.children[index]?.scrollIntoView({ block: 'nearest' })
})
watch(unavailable, isUnavailable => { if (isUnavailable) close() })

onMounted(() => {
  document.addEventListener('pointerdown', outside, true)
  window.addEventListener('scroll', placeMenu, true)
  window.addEventListener('resize', placeMenu)
  window.visualViewport?.addEventListener('resize', placeMenu)
})
onBeforeUnmount(() => {
  document.removeEventListener('pointerdown', outside, true)
  window.removeEventListener('scroll', placeMenu, true)
  window.removeEventListener('resize', placeMenu)
  window.visualViewport?.removeEventListener('resize', placeMenu)
})
</script>

<template>
  <div ref="control" class="apple-picker" :class="{ 'is-editable': editable }">
    <template v-if="editable">
      <input
        :id="id" ref="trigger" class="picker-field" type="text" role="combobox" autocomplete="off"
        :value="model" :disabled="disabled" :readonly="readonly" :required="required" :maxlength="maxlength"
        aria-autocomplete="list" :aria-labelledby="labelId" :aria-expanded="expanded"
        :aria-controls="expanded ? menuId : undefined"
        :aria-activedescendant="expanded && active >= 0 ? optionId(active) : undefined"
        @input="updateInput" @compositionend="updateInput" @click="!expanded && openAll()" @keydown="onKey" @blur="close"
      >
      <button
        class="picker-toggle" type="button" tabindex="-1" :disabled="unavailable"
        :aria-label="expanded ? '收起建议' : '展开建议'" :aria-expanded="expanded"
        :aria-controls="expanded ? menuId : undefined" @mousedown.prevent @click="toggleSuggestions"
      >
        <svg class="icon" aria-hidden="true" viewBox="0 0 24 24"><path d="m7 10 5 5 5-5"/></svg>
      </button>
    </template>
    <button
      v-else :id="id" ref="trigger" class="picker-button" type="button" role="combobox"
      :disabled="disabled" :aria-labelledby="labelId + ' ' + valueId" :aria-expanded="expanded"
      :aria-controls="expanded ? menuId : undefined"
      :aria-activedescendant="expanded && active >= 0 ? optionId(active) : undefined"
      @click="toggle" @keydown="onKey" @blur="close"
    >
      <span :id="valueId">{{ selected?.label }}</span>
      <svg class="icon" aria-hidden="true" viewBox="0 0 24 24"><path d="m7 10 5 5 5-5"/></svg>
    </button>

    <Teleport to="body">
      <ul
        v-if="expanded" :id="menuId" ref="popup" class="picker-menu" :class="{ 'opens-up': opensUp }"
        role="listbox" :aria-labelledby="labelId" :style="position"
      >
        <li
          v-for="(option, index) in choices" :id="optionId(index)" :key="option.value" role="option"
          :aria-selected="option.value === model" :class="{ 'is-active': index === active }"
          @mousemove="active = index" @mousedown.prevent @click="choose(option)"
        >
          <svg v-if="option.value === model" class="icon" aria-hidden="true" viewBox="0 0 24 24"><path d="m5 12 4 4 10-10"/></svg>
          <span>{{ option.label }}</span>
        </li>
      </ul>
    </Teleport>
  </div>
</template>

<style scoped>
.apple-picker {
  display: inline-grid;
  position: relative;
  max-width: 100%;
}
.apple-picker.is-editable { display: grid; min-width: 0; }
.picker-button {
  display: inline-flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  min-height: 44px;
  padding: 8px 13px 8px 16px;
  border: 1px solid var(--control);
  border-radius: var(--pill);
  background: var(--surface);
  color: var(--label);
  font-size: .9375rem;
}
.picker-button[aria-expanded="true"], .picker-button:hover:not(:disabled) { background: var(--fill); }
.picker-button .icon, .picker-toggle .icon { color: var(--secondary); }
.picker-field { min-width: 0; padding-right: 44px; }
.picker-toggle {
  position: absolute;
  inset: 0 0 0 auto;
  display: grid;
  place-items: center;
  width: 44px;
  border: 0;
  border-radius: 12px;
  color: var(--label);
  background: transparent;
}
.picker-toggle:hover:not(:disabled) .icon { color: var(--link); }
.picker-menu {
  position: fixed;
  z-index: 5;
  margin: 0;
  padding: 6px;
  overflow: auto;
  overscroll-behavior: contain;
  list-style: none;
  border: 1px solid var(--rule);
  border-radius: 16px;
  background: var(--surface);
  color: var(--label);
  box-shadow: 0 5px 18px light-dark(rgb(0 0 0 / .13), rgb(0 0 0 / .46));
  transform-origin: top left;
  animation: picker-appear 210ms var(--cover-ease) both;
}
.picker-menu.opens-up { transform-origin: bottom left; }
.picker-menu li {
  display: grid;
  grid-template-columns: 18px minmax(0, 1fr);
  align-items: center;
  gap: 8px;
  padding: 8px 9px;
  min-height: 44px;
  border-radius: 10px;
  font-size: .9375rem;
  cursor: pointer;
}
.picker-menu li span { grid-column: 2; overflow-wrap: anywhere; }
.picker-menu li .icon { grid-column: 1; color: var(--link); }
.picker-menu li.is-active, .picker-menu li:hover { background: var(--fill); }
.picker-menu li[aria-selected="true"] span { font-weight: 650; }

@keyframes picker-appear {
  from { opacity: 0; transform: scale(.97); }
  to { opacity: 1; transform: scale(1); }
}
@supports (backdrop-filter: blur(20px)) {
  .picker-menu { background: light-dark(rgb(255 255 255 / .92), rgb(36 36 39 / .94)); backdrop-filter: saturate(160%) blur(20px); }
}
@media (prefers-reduced-transparency: reduce), (prefers-contrast: more) {
  .picker-menu { background: var(--surface); backdrop-filter: none; }
}
@media (forced-colors: active) {
  .picker-menu li.is-active { outline: 1px solid Highlight; }
}
@media (prefers-reduced-motion: reduce) {
  .picker-menu { animation: none; }
}
</style>
