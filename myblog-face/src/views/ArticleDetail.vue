<script setup>
import { computed, inject, onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { deleteArticle, getArticle } from '../api/articles.js'
import { articleDate, articleTitleTransition, coverArticle, followArticleLink, useReducedMotion } from '../articlePresentation.js'
import ConfirmDelete from '../components/ConfirmDelete.vue'
import ArticleAiPanel from '../components/ArticleAiPanel.vue'
import ArticleRagPanel from '../components/ArticleRagPanel.vue'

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

</script>

<template>
  <article class="reading">
    <RouterLink v-slot="{ href, navigate }" custom :to="{ name: 'article-list' }">
      <a class="action-link" :href="href" @click="followArticleLink($event, navigate, { animate: Boolean(preview) && !reducedMotion })">
        ← 返回文章目录
      </a>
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
      <ArticleAiPanel :article-id="id" :disabled="removing" />
      <ArticleRagPanel :article-id="id" :disabled="removing" />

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
