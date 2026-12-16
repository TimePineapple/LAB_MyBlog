import axios from 'axios'

export const API_BASE = 'http://localhost:8080'

export const http = axios.create({
  baseURL: API_BASE,
  timeout: 25000,
})

async function result(request) {
  let response
  try {
    response = await request
  } catch (cause) {
    const { response: failure, code } = cause
    if (failure) {
      const message = failure.data?.message || `HTTP ${failure.status}`
      throw Object.assign(new Error(message), { status: failure.status })
    }
    if (code === 'ECONNABORTED' || code === 'ETIMEDOUT') {
      throw new Error('请求超时，请稍后重试。')
    }
    if (code === 'ERR_NETWORK') {
      throw new Error('无法连接后端，请检查服务状态和浏览器的跨域提示。')
    }
    throw cause
  }

  const body = response.data
  if (typeof body?.code !== 'number') {
    throw new Error('后端响应不符合 Result 格式。')
  }
  if (body.code !== 0) {
    throw new Error(body.message || '请求失败。')
  }
  return body.data
}

export const getData = (url, config) => result(http.get(url, config))
export const postData = (url, payload) => result(http.post(url, payload))
export const putData = (url, payload) => result(http.put(url, payload))
export const deleteData = (url) => result(http.delete(url))
