<script setup>
import { inject, onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { createArticle, getArticle, updateArticle } from '../api/articles.js'
import { coverArticle } from '../articlePresentation.js'

const route = useRoute()
const router = useRouter()
const notify = inject('pageNotice')
const id = route.params.id
const editing = route.name === 'article-edit'
const title = ref('')
const content = ref('')
const loading = ref(editing)
const saving = ref(false)
const loadError = ref('')
const saveError = ref('')

onMounted(async () => {
  if (!editing) return

  try {
    const article = await getArticle(id)
    title.value = article.title
    content.value = article.content
  } catch (cause) {
    loadError.value = cause.message
  } finally {
    loading.value = false
  }
})

async function save() {
  if (saving.value) return

  saveError.value = ''
  if (!title.value.trim() || !content.value.trim()) {
    saveError.value = '请输入标题和正文。'
    return
  }

  saving.value = true
  try {
    const article = { title: title.value.trim(), content: content.value }
    if (editing) {
      const updated = await updateArticle(id, article)
      if (updated && String(coverArticle.value?.id) === String(id)) coverArticle.value = updated
      const failure = await router.push({ name: 'article-detail', params: { id } })
      if (!failure) notify('文章已保存。')
    } else {
      await createArticle(article)
      const failure = await router.push({ name: 'article-list' })
      if (!failure) notify('文章已发表。')
    }
  } catch (cause) {
    saveError.value = cause.message
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <section class="editor" aria-labelledby="editor-heading">
    <div class="section-top">
      <h1 id="editor-heading" class="page-title">{{ editing ? '编辑文章' : '发表文章' }}</h1>
    </div>

    <p v-if="loading" class="status" role="status">正在读取文章…</p>
    <p v-else-if="loadError" class="status error" role="alert">读取失败。{{ loadError }}</p>
    <form v-else @submit.prevent="save">
      <label for="article-title">标题</label>
      <input id="article-title" v-model="title" maxlength="200" required :readonly="saving">
      <label for="article-content">正文</label>
      <textarea id="article-content" v-model="content" rows="12" required :readonly="saving"></textarea>
      <p v-if="saveError" class="error" role="alert">{{ saveError }}</p>
      <div class="action-row">
        <button class="button primary" type="submit" :disabled="saving">
          {{ saving ? '正在保存…' : editing ? '保存修改' : '发表文章' }}
        </button>
        <RouterLink
          v-if="!saving"
          class="button"
          :to="editing ? { name: 'article-detail', params: { id } } : { name: 'article-list' }"
        >取消</RouterLink>
      </div>
    </form>
  </section>
</template>
