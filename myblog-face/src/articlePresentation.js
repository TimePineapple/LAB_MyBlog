import { nextTick, onBeforeUnmount, onMounted, ref, shallowRef } from 'vue'

const palette = [
  '#9daea3', '#b1a3b4', '#a1afc2', '#bea89d', '#97aab0',
  '#b2a68c', '#a5a3b6', '#a9b39b', '#aeb0a1', '#b7a99e',
]
const availableColors = [...palette]
for (let index = availableColors.length - 1; index > 0; index -= 1) {
  const other = Math.floor(Math.random() * (index + 1))
  ;[availableColors[index], availableColors[other]] = [availableColors[other], availableColors[index]]
}

const colorsByArticle = new Map()
const usedColors = new Set(palette)
const hueOffset = Math.random() * 360
let colorIndex = 0
let colorContext

export const coverArticle = shallowRef(null)

export function articleCoverColor(id) {
  const key = String(id)
  if (colorsByArticle.has(key)) return colorsByArticle.get(key)
  let color = availableColors.pop()
  if (!color) {
    colorContext ??= document.createElement('canvas').getContext('2d')
    do {
      const index = colorIndex++
      const hue = (hueOffset + index * 137.508) % 360
      color = `hsl(${hue.toFixed(3)} ${13 + index % 8}% ${58 + index % 5}%)`
      if (colorContext) {
        colorContext.fillStyle = color
        color = colorContext.fillStyle
      }
    } while (usedColors.has(color))
  }
  usedColors.add(color)
  colorsByArticle.set(key, color)
  return color
}

export function articleCoverUrl(article) {
  if (typeof article.coverUrl !== 'string' || !article.coverUrl.trim()) return ''
  try {
    const url = new URL(article.coverUrl.trim(), document.baseURI)
    if (url.protocol === 'http:' || url.protocol === 'https:') return url.href
    if (/^data:image\/(?:png|jpeg|webp|gif|avif);base64,/i.test(url.href)) return url.href
  } catch {
    // An invalid optional cover is equivalent to a missing cover.
  }
  return ''
}

export function articleDate(value) {
  return typeof value === 'string' ? value.split('T')[0] : ''
}

export function articleTitleTransition(id) {
  return /^\d+$/.test(String(id)) ? `article-title-${id}` : undefined
}

export function followArticleLink(event, navigate, { animate, prepare } = {}) {
  if (event.defaultPrevented || event.button !== 0 || event.metaKey || event.ctrlKey
    || event.altKey || event.shiftKey || event.currentTarget?.target === '_blank') return

  prepare?.()
  if (!animate || typeof document.startViewTransition !== 'function') return navigate(event)

  event.preventDefault()
  // The route must change after the browser captures the outgoing title.
  const transition = document.startViewTransition(async () => {
    await navigate()
    await nextTick()
  })
  return transition.finished
}

export function useReducedMotion() {
  const preference = window.matchMedia('(prefers-reduced-motion: reduce)')
  const reduced = ref(preference.matches)
  const update = (event) => { reduced.value = event.matches }
  onMounted(() => preference.addEventListener('change', update))
  onBeforeUnmount(() => preference.removeEventListener('change', update))
  return reduced
}
