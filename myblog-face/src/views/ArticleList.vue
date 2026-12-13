<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { getAllArticles } from '../api/articles.js'
import { articleDate, coverArticle } from '../articlePresentation.js'
import ArticleCoverCarousel from '../components/ArticleCoverCarousel.vue'

const articles = ref([])
const loading = ref(true)
const error = ref('')
const query = ref('')
const controller = new AbortController()

const visibleArticles = computed(() => {
  const search = query.value.trim().toLocaleLowerCase()
  return search
    ? articles.value.filter((article) => article.title.toLocaleLowerCase().includes(search))
    : articles.value
})
const carouselArticles = computed(() => loading.value && coverArticle.value ? [coverArticle.value] : articles.value)

async function loadArticles() {
  loading.value = true
  error.value = ''
  try {
    articles.value = await getAllArticles({ signal: controller.signal })
  } catch (cause) {
    if (!controller.signal.aborted) error.value = cause.message
  } finally {
    if (!controller.signal.aborted) loading.value = false
  }
}

onMounted(loadArticles)
onBeforeUnmount(() => controller.abort())
</script>

<template>
  <section class="home-grid" aria-labelledby="articles-heading">
    <header class="library-heading">
      <h1 id="articles-heading" class="page-title">文章</h1>
      <p v-if="!loading && !error" class="meta library-caption" role="status">
        {{ query.trim() ? `找到 ${visibleArticles.length} 篇文章` : `${articles.length} 篇文章` }}
      </p>
    </header>
    <ArticleCoverCarousel v-if="carouselArticles.length" :articles="carouselArticles" />

    <div class="archive">
      <p v-if="loading" class="status" role="status">正在加载文章…</p>
      <div v-else-if="error" class="action-row">
        <p class="status error" role="alert">文章加载失败。{{ error }}</p>
        <button class="button" type="button" @click="loadArticles">重试</button>
      </div>
      <template v-else>
        <label v-if="articles.length" class="search">
          <svg class="icon" aria-hidden="true" viewBox="0 0 24 24"><circle cx="10.5" cy="10.5" r="5.5"/><path d="m15 15 4 4"/></svg>
          <input v-model="query" type="search" placeholder="搜索文章标题" aria-label="搜索文章标题">
        </label>
        <ul v-if="visibleArticles.length" class="article-index" :data-intro="query ? null : ''">
          <li v-for="article in visibleArticles" :key="article.id" class="index-row">
            <RouterLink :to="{ name: 'article-detail', params: { id: article.id } }">
              <strong>{{ article.title }}</strong>
              <time v-if="articleDate(article.createdAt)" class="meta" :datetime="article.createdAt">{{ articleDate(article.createdAt) }}</time>
              <svg class="icon" aria-hidden="true" viewBox="0 0 24 24"><path d="m9 6 6 6-6 6"/></svg>
            </RouterLink>
          </li>
        </ul>
        <p v-else class="empty">{{ articles.length ? '没有符合条件的文章。' : '还没有文章。' }}</p>
        <RouterLink v-if="!articles.length" class="action-link" :to="{ name: 'article-create' }">发表第一篇文章</RouterLink>
      </template>
    </div>
  </section>
</template>
