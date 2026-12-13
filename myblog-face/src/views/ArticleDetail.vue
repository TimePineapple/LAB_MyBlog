<script setup>
import { computed, inject, onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { deleteArticle, getArticle, summarizeArticle } from '../api/articles.js'
import { articleDate, articleTitleTransition, coverArticle, useReducedMotion } from '../articlePresentation.js'
import ConfirmDelete from '../components/ConfirmDelete.vue'

const route = useRoute()
const router = useRouter()
const notify = inject('pageNotice')
const id = route.params.id
const preview = computed(() => String(coverArticle.value?.id) === String(id) ? coverArticle.value : null)
const reducedMotion = useReducedMotion()
const confirmation = ref(null)
const article = ref(null)
const loading = ref(true)
const error = ref(null)
const removing = ref(false)
const removeError = ref('')
const summaryLength = ref('standard')
const summarizing = ref(false)
const summary = ref('')
const summaryError = ref('')

onMounted(async () => {
  try {
    article.value = await getArticle(id)
    if (preview.value && article.value) coverArticle.value = article.value
  } catch (cause) {
    error.value = cause
  } finally {
    loading.value = false
  }
})

function confirmRemoval() {
  if (removing.value || !article.value) return
  confirmation.value.open({
    title: '删除文章？',
    description: '「' + article.value.title + '」删除后无法恢复。',
  })
}

async function remove() {
  if (removing.value) return

  removeError.value = ''
  removing.value = true
  try {
    await deleteArticle(id)
    if (preview.value) coverArticle.value = null
    const failure = await router.push({ name: 'article-list' })
    if (!failure) notify('文章已删除。')
  } catch (cause) {
    removeError.value = cause.message
  } finally {
    removing.value = false
  }
}

async function requestSummary() {
  if (summarizing.value) return

  summarizing.value = true
  summary.value = ''
  summaryError.value = ''
  try {
    const numericId = Number(id)
    const articleId = Number.isSafeInteger(numericId) ? numericId : id
    const data = await summarizeArticle(articleId, summaryLength.value)
    if (typeof data?.summary !== 'string' || !data.summary.trim()) {
      throw new Error('服务未返回可用的摘要。')
    }
    summary.value = data.summary
  } catch (cause) {
    summaryError.value = cause.message
  } finally {
    summarizing.value = false
  }
}
</script>

<template>
  <article class="reading">
    <RouterLink class="action-link" :view-transition="Boolean(preview) && !reducedMotion" :to="{ name: 'article-list' }">
      ← 返回文章目录
    </RouterLink>

    <header v-if="article || (loading && preview)" class="story-header">
      <h1 id="story-title" class="story-title" :style="{ viewTransitionName: articleTitleTransition(id) }">
        {{ (article ?? preview).title }}
      </h1>
      <time v-if="articleDate((article ?? preview).createdAt)" class="meta" :datetime="(article ?? preview).createdAt">
        {{ articleDate((article ?? preview).createdAt) }}
      </time>
    </header>

    <p v-if="loading" class="status" role="status">正在加载文章…</p>
    <p v-else-if="error?.status === 404 || (!error && !article)" class="status">文章不存在。</p>
    <p v-else-if="error" class="status error" role="alert">加载失败。{{ error.message }}</p>

    <template v-else>
      <div class="story-body">{{ article.content }}</div>
      <section class="summary" aria-labelledby="summary-heading">
        <h2 id="summary-heading">AI 摘要</h2>
        <form class="action-row" @submit.prevent="requestSummary">
          <label class="visually-hidden" for="summary-length">摘要长度</label>
          <select id="summary-length" v-model="summaryLength" :disabled="summarizing">
            <option value="standard">标准 · 2–3 句</option>
            <option value="short">精简 · 1 句</option>
          </select>
          <button class="button" type="submit" :disabled="summarizing || removing">生成摘要</button>
        </form>
        <p v-if="summarizing" class="status" role="status">正在生成摘要…</p>
        <p v-else-if="summaryError" class="status error" role="alert">{{ summaryError }}</p>
        <div v-else-if="summary" class="summary-result" role="status">
          <p class="meta">AI 建议，请对照原文核验</p>
          <p>{{ summary }}</p>
        </div>
      </section>

      <div class="story-actions">
        <RouterLink v-if="!removing" class="button" :to="{ name: 'article-edit', params: { id } }">编辑文章</RouterLink>
        <button class="button text-button danger" type="button" :disabled="removing" @click="confirmRemoval">
          {{ removing ? '正在删除…' : '删除文章' }}
        </button>
      </div>
      <p v-if="removeError" class="status error" role="alert">{{ removeError }}</p>
    </template>
  </article>
  <ConfirmDelete ref="confirmation" @confirm="remove" />
</template>
