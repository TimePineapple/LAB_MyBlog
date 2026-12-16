<script setup>
import { nextTick, onBeforeUnmount, provide, ref, watch } from 'vue'
import { RouterLink, RouterView, useRoute } from 'vue-router'
import ApplePicker from './components/ApplePicker.vue'

const route = useRoute()
const main = ref(null)
const notice = ref('')
const appearance = ref('system')
const appearanceOptions = [
  { value: 'system', label: '跟随系统' },
  { value: 'light', label: '浅色' },
  { value: 'dark', label: '深色' },
]
let noticeTimer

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
onBeforeUnmount(() => clearTimeout(noticeTimer))
</script>

<template>
  <a class="skip" href="#main" @click.prevent="main?.focus()">跳到主内容</a>
  <header class="site-head">
    <div class="frame masthead">
      <RouterLink class="brand" :to="{ name: 'article-list' }">
        <span class="brand-mark" aria-hidden="true">M</span>MyBlog
      </RouterLink>
      <nav aria-label="博客导航">
        <RouterLink
          :aria-current="route.name === 'article-list' ? 'page' : route.path.startsWith('/articles/') ? 'location' : undefined"
          :to="{ name: 'article-list' }"
        >文章</RouterLink>
        <RouterLink
          :aria-current="route.name === 'experience-list' ? 'page' : route.path.startsWith('/experiences/') ? 'location' : undefined"
          :to="{ name: 'experience-list' }"
        >岁月足迹</RouterLink>
        <RouterLink :to="{ name: 'api-reference' }">接口参考</RouterLink>
      </nav>
      <RouterLink class="button primary" :to="{ name: 'article-create' }">
        <svg class="icon" aria-hidden="true" viewBox="0 0 24 24"><path d="m14 6 4 4M5 19l1-5L16 4a2 2 0 0 1 3 0l1 1a2 2 0 0 1 0 3L10 18z"/></svg>
        写文章
      </RouterLink>
    </div>
  </header>

  <main id="main" ref="main" class="frame site-main" tabindex="-1">
    <RouterView :key="route.path" />
  </main>
  <footer class="frame page-footer">
    <div class="appearance">
      <label id="appearance-label" class="meta" for="appearance">外观</label>
      <ApplePicker id="appearance" v-model="appearance" :options="appearanceOptions" />
    </div>
  </footer>
  <div role="status"><p v-if="notice" class="notice">{{ notice }}</p></div>
</template>
