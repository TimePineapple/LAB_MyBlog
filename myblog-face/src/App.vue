<script setup>
import { nextTick, onBeforeUnmount, onMounted, provide, ref, watch } from 'vue'
import { RouterLink, RouterView, useRoute } from 'vue-router'
import ApplePicker from './components/ApplePicker.vue'
import SiteNavigation from './components/SiteNavigation.vue'

const route = useRoute()
const main = ref(null)
const notice = ref('')
const appearance = ref('system')
const scrolledUnderNav = ref(false)
const appearanceOptions = [
  { value: 'system', label: '跟随系统' },
  { value: 'light', label: '浅色' },
  { value: 'dark', label: '深色' },
]
let noticeTimer

function syncScrollEdge() {
  scrolledUnderNav.value = window.scrollY > 40
}

function showNotice(message) {
  clearTimeout(noticeTimer)
  notice.value = message
  if (message) noticeTimer = setTimeout(() => { notice.value = '' }, 2300)
}

watch(appearance, (theme) => {
  if (theme === 'system') delete document.documentElement.dataset.theme
  else document.documentElement.dataset.theme = theme
})

watch(() => route.path, async () => {
  showNotice('')
  await nextTick()
  main.value?.focus({ preventScroll: true })
}, { flush: 'sync' })

provide('pageNotice', showNotice)
onMounted(() => {
  syncScrollEdge()
  window.addEventListener('scroll', syncScrollEdge, { passive: true })
})
onBeforeUnmount(() => {
  window.removeEventListener('scroll', syncScrollEdge)
  clearTimeout(noticeTimer)
})
</script>

<template>
  <a class="skip" href="#main" @click.prevent="main?.focus()">跳到主内容</a>
  <div class="page-shell">
    <header class="site-head" :data-scrolled="scrolledUnderNav || undefined">
      <div class="frame masthead">
        <RouterLink class="brand" :to="{ name: 'article-list' }">
          <span class="brand-mark" aria-hidden="true">M</span>MyBlog
        </RouterLink>
        <SiteNavigation />
        <RouterLink class="button primary" :to="{ name: 'article-create' }">
          <svg class="icon" aria-hidden="true" viewBox="0 0 24 24"><path d="m14 6 4 4M5 19l1-5L16 4a2 2 0 0 1 3 0l1 1a2 2 0 0 1 0 3L10 18z"/></svg>
          写文章
        </RouterLink>
      </div>
    </header>

    <main id="main" ref="main" class="frame" tabindex="-1">
      <RouterView :key="route.path" />
    </main>
  </div>
  <footer class="frame page-footer">
    <div class="appearance">
      <label id="appearance-label" class="meta" for="appearance">外观</label>
      <ApplePicker id="appearance" v-model="appearance" :options="appearanceOptions" />
    </div>
  </footer>
  <div role="status"><p v-if="notice" class="notice">{{ notice }}</p></div>
</template>
