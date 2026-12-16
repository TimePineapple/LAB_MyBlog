<script setup>
import { computed, onBeforeUnmount, reactive, ref } from 'vue'
import { openSummaryStream, parseAiEvent, streamArticleAnswer } from '../api/articles.js'
import ApplePicker from './ApplePicker.vue'

const props = defineProps({
  articleId: { type: [String, Number], required: true },
  disabled: Boolean,
})

const length = ref('standard')
const lengthOptions = [
  { value: 'standard', label: '标准 · 2–3 句' },
  { value: 'short', label: '精简 · 1 句' },
]
const summary = ref('')
const summaryState = ref('idle')
const summaryError = ref('')
const question = ref('')
const history = ref([])
const pendingTurn = ref(null)
const questionError = ref('')
const answering = ref(false)
const busy = computed(() => summaryState.value === 'streaming' || answering.value)
let source
let request

function generateSummary() {
  if (busy.value || props.disabled) return
  summaryState.value = 'streaming'
  summary.value = ''
  summaryError.value = ''
  question.value = ''
  questionError.value = ''
  history.value = []
  pendingTurn.value = null
  let connection
  try {
    connection = openSummaryStream(props.articleId, length.value)
  } catch (error) {
    summaryError.value = error.message
    summaryState.value = 'error'
    return
  }
  source = connection

  function finish(state, message = '') {
    connection.close()
    source = null
    summaryState.value = state
    summaryError.value = message
  }

  connection.onmessage = message => {
    if (source !== connection) return
    try {
      const event = parseAiEvent(message.data)
      if (event.done) {
        if (!summary.value.trim()) throw new Error('服务未返回可用的摘要。')
        finish('done')
      } else {
        summary.value += event.text
      }
    } catch (error) {
      finish('error', error.message)
    }
  }
  connection.onerror = () => {
    if (source === connection) finish('error', '连接在摘要完成前断开，请重试。')
  }
}

async function ask(text = question.value) {
  const trimmed = text.trim()
  if (busy.value || props.disabled || summaryState.value !== 'done' || !trimmed) return
  const turn = reactive({ question: trimmed, answer: '' })
  pendingTurn.value = turn
  questionError.value = ''
  if (question.value.trim() === trimmed) question.value = ''
  answering.value = true
  const controller = new AbortController()
  request = controller
  try {
    await streamArticleAnswer(props.articleId, {
      summary: summary.value,
      question: trimmed,
      history: history.value,
    }, {
      signal: controller.signal,
      onText: text => { turn.answer += text },
    })
    if (controller.signal.aborted) return
    if (!turn.answer.trim()) throw new Error('服务未返回可用的回答。')
    history.value.push(turn)
    pendingTurn.value = null
  } catch (error) {
    if (!controller.signal.aborted) questionError.value = error.message
  } finally {
    if (request === controller) request = null
    answering.value = false
  }
}

onBeforeUnmount(() => {
  source?.close()
  source = null
  request?.abort()
})
</script>

<template>
  <section class="summary" aria-labelledby="summary-heading">
    <h2 id="summary-heading">AI 摘要</h2>
    <form class="action-row" @submit.prevent="generateSummary">
      <label id="summary-length-label" class="visually-hidden" for="summary-length">摘要长度</label>
      <ApplePicker id="summary-length" v-model="length" :options="lengthOptions" :disabled="busy || disabled" />
      <button class="button primary" type="submit" :disabled="busy || disabled">生成摘要</button>
    </form>

    <p v-if="summaryState === 'streaming'" class="status" role="status">正在接收摘要…</p>
    <p v-if="summaryState === 'error'" class="status error" role="alert">{{ summaryError }}</p>
    <div v-if="summary" class="summary-result" :data-state="summaryState">
      <p v-if="summaryState === 'done'" class="meta">AI 建议已完成，请对照原文核验</p>
      <p v-else-if="summaryState === 'error'" class="meta">已收到的摘要 · 未完成</p>
      <p>{{ summary }}</p>
    </div>

    <section v-if="summaryState === 'done'" class="article-questions" aria-labelledby="questions-heading">
      <h3 id="questions-heading">同篇追问</h3>
      <ol v-if="history.length" class="question-history">
        <li v-for="(turn, index) in history" :key="index">
          <p class="question-text">{{ turn.question }}</p>
          <p class="summary-result">{{ turn.answer }}</p>
        </li>
      </ol>
      <div v-if="pendingTurn" class="question-pending">
        <p class="question-text">{{ pendingTurn.question }}</p>
        <p v-if="answering" class="meta" role="status">正在接收回答…</p>
        <p v-else-if="pendingTurn.answer" class="meta">已收到的回答 · 未完成</p>
        <p v-if="pendingTurn.answer" class="summary-result">{{ pendingTurn.answer }}</p>
        <p v-if="questionError" class="status error" role="alert">{{ questionError }}</p>
        <button v-if="questionError" class="button" type="button" :disabled="disabled"
          @click="ask(pendingTurn.question)">重试</button>
      </div>
      <form class="action-row" @submit.prevent="ask()">
        <label class="visually-hidden" for="article-question">关于这篇文章的问题</label>
        <input id="article-question" v-model="question" type="text" maxlength="500"
          placeholder="关于这篇文章，你还想知道什么？" :disabled="busy || disabled" required>
        <button class="button primary" type="submit" :disabled="busy || disabled || !question.trim()">发送</button>
      </form>
    </section>
  </section>
</template>

<style scoped>
.article-questions {
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid var(--rule);
}
.article-questions h3 { font-size: 1rem; }
.article-questions form { margin-top: 12px; }
.article-questions input { flex: 1 1 14rem; }
.question-history { margin: 0; padding: 0; list-style: none; }
.question-history li, .question-pending {
  margin-top: 12px;
  padding: 12px 16px;
  border-radius: 12px;
  background: var(--fill);
}
.question-text { margin-bottom: 4px; font-weight: 650; overflow-wrap: anywhere; }
</style>
