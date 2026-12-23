<script setup>
import { ref } from 'vue'
import { RouterLink } from 'vue-router'
import { postData } from '../http.js'

const props = defineProps({
  articleId: { type: [String, Number], required: true },
  disabled: Boolean,
})

const question = ref('')
const result = ref(null)
const asking = ref(false)
const error = ref('')

async function ask() {
  const text = question.value.trim()
  if (!text || asking.value || props.disabled) return

  asking.value = true
  error.value = ''
  result.value = null
  try {
    result.value = await postData('/ai/rag/ask', { question: text })
  } catch (cause) {
    error.value = cause.message
  } finally {
    asking.value = false
  }
}
</script>

<template>
  <section class="rag-panel" aria-labelledby="rag-title">
    <h2 id="rag-title">问问我的档案</h2>
    <form class="rag-form" @submit.prevent="ask">
      <label for="rag-question">你想了解我写过的什么内容？</label>
      <div class="rag-input-row">
        <input id="rag-question" v-model="question" maxlength="1000" :disabled="disabled || asking" required />
        <button class="button" type="submit" :disabled="disabled || asking || !question.trim()">提问</button>
      </div>
    </form>

    <p v-if="asking" class="status" role="status">正在检索文章并生成回答…</p>
    <p v-else-if="error" class="status error" role="alert">{{ error }}</p>
    <div v-else-if="result">
      <p class="rag-answer" role="status">{{ result.answer }}</p>
      <template v-if="result.sources.length">
        <h3>答案来源</h3>
        <ul class="rag-sources">
          <li v-for="(source, index) in result.sources" :key="index">
            <details :open="index === 0">
              <summary>{{ source.title }}</summary>
              <blockquote>{{ source.excerpt }}</blockquote>
              <a v-if="String(source.articleId) === String(articleId)" class="action-link" href="#story-title">查看本文</a>
              <RouterLink v-else class="action-link" :to="{ name: 'article-detail', params: { id: source.articleId } }">
                查看原文
              </RouterLink>
            </details>
          </li>
        </ul>
      </template>
    </div>
  </section>
</template>

<style scoped>
.rag-panel {
  margin-block: 24px;
  padding-block: 16px;
  border-block: 1px solid currentColor;
}

.rag-form,
.rag-sources {
  display: grid;
  gap: 8px;
}

.rag-input-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.rag-input-row input {
  flex: 1 1 18rem;
  min-width: 0;
}

.rag-input-row button {
  align-self: center;
  white-space: nowrap;
}

.rag-answer,
.rag-sources blockquote {
  overflow-wrap: anywhere;
  white-space: pre-wrap;
}

.rag-sources {
  list-style: none;
  padding: 0;
}

.rag-sources li {
  padding: 12px;
  border: 1px solid color-mix(in srgb, currentColor 25%, transparent);
}

.rag-sources summary {
  cursor: pointer;
  font-weight: 600;
}

.rag-sources blockquote {
  margin: 8px 0;
}
</style>
