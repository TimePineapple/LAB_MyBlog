import { deleteData, getData, postData, putData } from '../http.js'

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

export function summarizeArticle(articleId, length) {
  return postData('/ai/articles/summarize', { articleId, length })
}
