import { API_BASE, deleteData, getData, postData, putData } from '../http.js'

function articlePath(id) {
  return `/articles/${encodeURIComponent(id)}`
}

export function getArticles({ page = 1, signal } = {}) {
  return getData('/articles', { params: { page, size: 10 }, signal })
}

export async function getAllArticles({ signal } = {}) {
  const firstPage = await getArticles({ signal })
  if (!Array.isArray(firstPage?.items) || !Number.isSafeInteger(firstPage.total)
    || firstPage.total < 0 || !Number.isSafeInteger(firstPage.size) || firstPage.size < 1) {
    throw new Error('响应中缺少有效的文章列表或分页信息。')
  }

  const articles = new Map(firstPage.items.map((article) => [article.id, article]))
  const pageCount = Math.ceil(firstPage.total / firstPage.size)
  for (let page = 2; page <= pageCount; page += 1) {
    const result = await getArticles({ page, signal })
    if (!Array.isArray(result?.items)) throw new Error('响应中缺少文章列表。')
    for (const article of result.items) {
      if (!articles.has(article.id)) articles.set(article.id, article)
    }
  }
  return [...articles.values()]
}

export function getArticle(id) {
  return getData(articlePath(id))
}

export function createArticle(article) {
  return postData('/articles', article)
}

export function updateArticle(id, article) {
  return putData(articlePath(id), article)
}

export function deleteArticle(id) {
  return deleteData(articlePath(id))
}

export function openSummaryStream(articleId, length) {
  const url = new URL('/ai/articles/summarize/stream', API_BASE)
  url.search = new URLSearchParams({ articleId, length })
  return new EventSource(url)
}

export function parseAiEvent(data) {
  const event = JSON.parse(data)
  if (event?.done === true) return { done: true }
  if (typeof event?.text === 'string') return { text: event.text }
  throw new Error('服务返回了无法读取的流式事件。')
}

export async function streamArticleAnswer(articleId, { summary, question, history }, { signal, onText }) {
  const url = new URL(`/ai${articlePath(articleId)}/questions/stream`, API_BASE)
  const response = await fetch(url, {
    method: 'POST',
    headers: { Accept: 'text/event-stream', 'Content-Type': 'application/json' },
    body: JSON.stringify({
      summary: summary.slice(0, 4000),
      question,
      history: history.slice(-3).map(turn => ({ question: turn.question, answer: turn.answer.slice(0, 4000) })),
    }),
    signal,
  })
  if (!response.ok) {
    const error = await response.json().catch(() => null)
    throw new Error(error?.message || `发送追问失败（HTTP ${response.status}）。`)
  }
  if (!response.body || !response.headers.get('Content-Type')?.startsWith('text/event-stream')) {
    throw new Error('服务未返回流式回答。')
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let pending = ''
  try {
    for (;;) {
      const { value, done } = await reader.read()
      if (done) throw new Error('连接在回答完成前断开，请重试。')
      pending += decoder.decode(value, { stream: true })
      const events = pending.split(/\r?\n\r?\n/)
      pending = events.pop()
      for (const block of events) {
        const data = block.split(/\r?\n/)
          .filter(line => line.startsWith('data:'))
          .map(line => line.slice(5).replace(/^ /, ''))
          .join('\n')
        if (!data) continue
        const event = parseAiEvent(data)
        if (event.done) return
        onText(event.text)
      }
    }
  } finally {
    await reader.cancel().catch(() => {})
    reader.releaseLock()
  }
}
