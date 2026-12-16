<script setup>
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import {
  articleCoverColor, articleCoverUrl, articleDate, articleTitleTransition, coverArticle, followArticleLink, useReducedMotion,
} from '../articlePresentation.js'

const props = defineProps({
  articles: { type: Array, required: true },
})
const reducedMotion = useReducedMotion()
const currentId = ref(coverArticle.value?.id ?? null)
const announcement = ref('')
const loadedCovers = ref(new Map())
const index = computed(() => Math.max(0, props.articles.findIndex((article) => article.id === currentId.value)))
const article = computed(() => props.articles[index.value])
const coverUrl = computed(() => article.value ? articleCoverUrl(article.value) : '')
const coverKey = computed(() => article.value ? `${article.value.id}:${coverUrl.value}` : '')
const hasPhoto = computed(() => Boolean(coverUrl.value) && loadedCovers.value.get(String(article.value.id)) === coverUrl.value)
let timer

function schedule() {
  clearTimeout(timer)
  if (props.articles.length > 1) timer = setTimeout(() => rotate(1), 8000)
}

function rotate(step, manual = false) {
  const count = props.articles.length
  if (count < 2) return
  const nextIndex = (index.value + step + count) % count
  currentId.value = props.articles[nextIndex].id
  if (manual) announcement.value = `${nextIndex + 1} / ${count}，${article.value.title}`
  schedule()
}

watch(() => props.articles, schedule, { immediate: true })
onBeforeUnmount(() => clearTimeout(timer))

function navigateByKey(event) {
  if (event.key !== 'ArrowLeft' && event.key !== 'ArrowRight') return
  event.preventDefault()
  rotate(event.key === 'ArrowLeft' ? -1 : 1, true)
}

function showPhoto(event) {
  const image = event.currentTarget
  image.dataset.loaded = ''
  loadedCovers.value.set(image.dataset.articleId, image.src)
}

function hidePhoto(event) {
  const image = event.currentTarget
  delete image.dataset.loaded
  if (loadedCovers.value.get(image.dataset.articleId) === image.src) {
    loadedCovers.value.delete(image.dataset.articleId)
  }
}

function markOutgoingText(element) {
  element.setAttribute('aria-hidden', 'true')
}

function openArticle(event, navigate) {
  return followArticleLink(event, navigate, {
    animate: !reducedMotion.value,
    prepare: () => { coverArticle.value = article.value },
  })
}
</script>

<template>
  <section v-if="article" class="featured" aria-label="文章封面" aria-roledescription="轮播" @keydown="navigateByKey">
    <RouterLink v-slot="{ href, navigate }" custom :to="{ name: 'article-detail', params: { id: article.id } }">
      <a class="cover-link" :href="href" :aria-label="article.title" @click="openArticle($event, navigate)">
        <Transition name="cover-fade" :css="!reducedMotion">
          <div
            :key="coverKey"
            class="cover-art"
            aria-hidden="true"
            :style="{ backgroundColor: articleCoverColor(article.id) }"
          >
            <img
              v-if="coverUrl"
              class="custom-cover"
              :data-article-id="article.id"
              :src="coverUrl"
              alt=""
              decoding="async"
              referrerpolicy="no-referrer"
              @load="showPhoto"
              @error="hidePhoto"
            >
          </div>
        </Transition>
        <div id="featured-caption" class="cover-copy">
          <div class="cover-caption-stack">
            <Transition name="cover-text" :css="!reducedMotion" @before-leave="markOutgoingText">
              <div :key="article.id" class="cover-text" :data-image-cover="hasPhoto ? '' : null">
                <h2 :style="{ viewTransitionName: articleTitleTransition(article.id) }">{{ article.title }}</h2>
                <p v-if="articleDate(article.createdAt)" class="meta">
                  <time :datetime="article.createdAt">{{ articleDate(article.createdAt) }}</time>
                </p>
              </div>
            </Transition>
          </div>
        </div>
        <span class="cover-arrow glass-surface" :data-image-cover="hasPhoto ? '' : null" aria-hidden="true">
          <svg class="icon" viewBox="0 0 24 24"><path d="M4 12h15m-6-6 6 6-6 6"/></svg>
        </span>
      </a>
    </RouterLink>

    <div v-if="articles.length > 1" class="carousel-controls">
      <p class="meta">{{ index + 1 }} / {{ articles.length }}</p>
      <div class="carousel-nav">
        <button class="button" type="button" aria-label="上一张封面" @click="rotate(-1, true)">
          <svg class="icon" aria-hidden="true" viewBox="0 0 24 24"><path d="m15 6-6 6 6 6"/></svg>
        </button>
        <button class="button" type="button" aria-label="下一张封面" @click="rotate(1, true)">
          <svg class="icon" aria-hidden="true" viewBox="0 0 24 24"><path d="m9 6 6 6-6 6"/></svg>
        </button>
      </div>
      <span class="visually-hidden" role="status">{{ announcement }}</span>
    </div>
  </section>
</template>
