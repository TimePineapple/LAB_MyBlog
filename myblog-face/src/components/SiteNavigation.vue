<script setup>
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()
const sections = [
  { name: 'article-list', label: '文章', prefix: '/articles/' },
  { name: 'experience-list', label: '岁月足迹', prefix: '/experiences/' },
  { name: 'api-reference', label: '接口参考' },
]
const activeIndex = computed(() => sections.findIndex(section =>
  route.name === section.name || (section.prefix && route.path.startsWith(section.prefix)),
))

const thumb = ref(null)
const morphing = ref(false)
const position = ref(null)
const dragging = ref(false)
const stretch = ref(0)
const trail = ref(0)
let relaxTimer
let selectionAnimation
let gesture
let suppressClick = false

function startDrag(event) {
  suppressClick = false
  if (!event.isPrimary || event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return
  const link = event.target.closest('a')
  const rect = thumb.value?.getBoundingClientRect()
  if (!link || !rect?.width || event.clientX < rect.left || event.clientX > rect.right) return

  const track = event.currentTarget.getBoundingClientRect()
  const step = (track.width - 8) / sections.length
  gesture = {
    id: event.pointerId,
    originX: event.clientX,
    origin: (rect.left + rect.width / 2 - track.left - 4) / step - .5,
    step,
    lastX: event.clientX,
    lastTime: event.timeStamp,
    velocity: 0,
  }
  link.setPointerCapture(event.pointerId)
}

function relaxGlass() {
  clearTimeout(relaxTimer)
  stretch.value = 0
  trail.value = 0
}

function springProgress(time, response) {
  const progress = value => 1 - (1 + value) * Math.exp(-value)
  return progress(time * response) / progress(response)
}

watch(activeIndex, (next, previous) => {
  if (next < 0 || previous < 0 || position.value !== null || !thumb.value) return
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return

  const element = thumb.value
  const bounds = element.getBoundingClientRect()
  const startRadius = getComputedStyle(element).borderRadius
  const track = element.parentElement.getBoundingClientRect()
  const step = (track.width - 8) / sections.length
  const height = element.offsetHeight
  const left = (bounds.left - track.left - 4) / step
  const right = (bounds.right - track.left - 4) / step
  const movingRight = next + .5 > (left + right) / 2
  const radius = height / 2
  const startingStretch = Math.max(0, right - left - 1)
  const frames = Array.from({ length: 21 }, (_, index) => {
    const time = index / 20
    const lead = springProgress(time, 11)
    const follow = springProgress(time, 6.3)
    const leftEdge = left + (next - left) * (movingRight ? follow : lead)
    const rightEdge = right + (next + 1 - right) * (movingRight ? lead : follow)
    const width = rightEdge - leftEdge
    const stretch = Math.max(0, width - 1)
    const startHeight = bounds.height / height + startingStretch * .24
    const thickness = startHeight + (1 - startHeight) * follow - stretch * .24
    const frontRadius = radius * (1 + stretch * .12)
    const rearRadius = radius * (1 - stretch * .48)
    const [leftRadius, rightRadius] = movingRight ? [rearRadius, frontRadius] : [frontRadius, rearRadius]

    return {
      transform: `translateX(${((leftEdge + rightEdge) / 2 - .5) * 100}%) scale(${width}, ${thickness})`,
      borderRadius: index === 0 ? startRadius : `${leftRadius}px ${rightRadius}px ${rightRadius}px ${leftRadius}px / 50%`,
      offset: time,
    }
  })

  selectionAnimation?.cancel()
  morphing.value = true
  const animation = element.animate(frames, { duration: 330 })
  selectionAnimation = animation
  animation.onfinish = () => {
    if (selectionAnimation !== animation) return
    morphing.value = false
    selectionAnimation = undefined
  }
}, { flush: 'sync' })

onBeforeUnmount(() => {
  relaxGlass()
  selectionAnimation?.cancel()
})

function moveDrag(event) {
  if (gesture?.id !== event.pointerId) return
  const delta = event.clientX - gesture.originX
  if (!dragging.value && Math.abs(delta) < 5) return
  if (!dragging.value && selectionAnimation) {
    selectionAnimation.cancel()
    selectionAnimation = undefined
    morphing.value = false
  }

  const elapsed = event.timeStamp - gesture.lastTime
  const velocity = (event.clientX - gesture.lastX) / Math.max(8, elapsed)
  gesture.velocity = elapsed > 80 ? velocity : gesture.velocity * .3 + velocity * .7
  gesture.lastX = event.clientX
  gesture.lastTime = event.timeStamp
  const raw = gesture.origin + delta / gesture.step
  const edge = Math.max(0, Math.min(sections.length - 1, raw))
  const overshoot = raw - edge

  position.value = edge + .28 * overshoot / (1 + Math.abs(overshoot))
  const motion = gesture.velocity || overshoot * gesture.step / 100
  stretch.value = Math.min(.18, .035 + Math.abs(motion) * .12 + Math.abs(overshoot) * .08)
  trail.value = -Math.sign(motion) * stretch.value * .3
  clearTimeout(relaxTimer)
  relaxTimer = setTimeout(relaxGlass, 75)
  dragging.value = true
}

async function finishDrag(event) {
  if (gesture?.id !== event.pointerId) return
  const last = gesture
  gesture = undefined
  if (!dragging.value) return

  const velocity = event.timeStamp - last.lastTime < 80 ? last.velocity : 0
  const projection = Math.max(-.45, Math.min(.45, velocity * 95 / last.step))
  const release = last.origin + (event.clientX - last.originX) / last.step
  const target = Math.max(0, Math.min(sections.length - 1, Math.round(release + projection)))

  suppressClick = true
  position.value = target
  dragging.value = false
  relaxGlass()
  try {
    if (target !== activeIndex.value) await router.push({ name: sections[target].name })
  } finally {
    if (!dragging.value && position.value === target) position.value = null
  }
}

function cancelDrag(event) {
  if (gesture?.id !== event.pointerId) return
  gesture = undefined
  suppressClick = dragging.value
  dragging.value = false
  relaxGlass()
  position.value = null
}

function blockDragClick(event) {
  if (!suppressClick || !event.detail) return
  suppressClick = false
  event.preventDefault()
  event.stopPropagation()
}
</script>

<template>
  <nav
    class="site-nav"
    aria-label="博客导航"
    :data-dragging="dragging || undefined"
    :data-morphing="morphing || undefined"
    @pointerdown="startDrag"
    @pointermove="moveDrag"
    @pointerup="finishDrag"
    @pointercancel="cancelDrag"
    @lostpointercapture="cancelDrag"
    @click.capture="blockDragClick"
    @dragstart.prevent
  >
    <span
      v-if="activeIndex >= 0"
      ref="thumb"
      class="nav-thumb"
      aria-hidden="true"
      :style="{ '--nav-position': position ?? activeIndex, '--nav-stretch': stretch, '--nav-trail': trail }"
    >
      <span class="nav-glass glass-surface" />
    </span>
    <RouterLink
      v-for="(section, index) in sections"
      :key="section.name"
      :to="{ name: section.name }"
      :aria-current="activeIndex === index ? (route.name === section.name ? 'page' : 'location') : undefined"
    >{{ section.label }}</RouterLink>
  </nav>
</template>

<style scoped>
.site-nav {
  position: relative;
  isolation: isolate;
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  padding: 4px;
  border-radius: var(--pill);
  background: var(--fill);
  touch-action: pan-y pinch-zoom;
  user-select: none;
}
.site-nav a {
  position: relative;
  min-height: 44px;
  display: grid;
  place-items: center;
  padding-inline: 16px;
  border-radius: var(--pill);
  color: var(--secondary);
  white-space: nowrap;
  font-size: .875rem;
  font-weight: 600;
}
.site-nav a:hover, .site-nav a[aria-current] { color: var(--label); }
.site-nav a:active { background: color-mix(in srgb, var(--label) 8%, transparent); }
.site-nav a[aria-current] { cursor: grab; }
.site-nav[data-dragging], .site-nav[data-dragging] a { cursor: grabbing; }
.nav-thumb {
  position: absolute;
  inset: 4px auto 4px 4px;
  width: calc((100% - 8px) / 3);
  border-radius: 22px / 50%;
  pointer-events: none;
  transform: translateX(calc(var(--nav-position) * 100%));
  transition: transform 380ms var(--navigation-ease);
  transition-timing-function: linear(0, .11 6%, .43 16%, .71 25%, .88 35%, .96 47%, 1.006 66%, 1);
}
.nav-glass {
  --glass-solid: light-dark(#fff, #4b4b50);
  --glass-fill: light-dark(rgb(255 255 255 / .76), rgb(99 99 102 / .66));
  --glass-filter: blur(12px) saturate(180%);
  --glass-shadow: light-dark(rgb(0 0 0 / .09), rgb(0 0 0 / .28));
  position: absolute;
  inset: 0;
  border-radius: inherit;
  transform: translateX(calc(var(--nav-trail) * 100%))
    scale(calc(1 + var(--nav-stretch)), calc(1 + var(--nav-lift, 0) - var(--nav-stretch) * .38));
  transition: transform 400ms var(--navigation-ease);
  transition-timing-function: linear(0, .12 8%, .54 19%, .89 32%, 1.04 48%, 1.025 65%, 1);
}
.nav-glass::before {
  content: "";
  position: absolute;
  inset: 0;
  border-radius: inherit;
  background: linear-gradient(150deg, rgb(255 255 255 / .36), transparent 42%, transparent 70%, rgb(255 255 255 / .17));
  opacity: 0;
  transition: opacity 180ms var(--navigation-ease);
}
.site-nav[data-dragging] .nav-thumb,
.site-nav[data-morphing] .nav-thumb { transition: none; }
.site-nav[data-dragging] .nav-glass {
  --nav-lift: .045;
  transition: transform 85ms ease-out;
}
.site-nav[data-dragging] .nav-glass::before { opacity: .55; }

@media (max-width: 734px) {
  .site-nav { grid-row: 2; grid-column: 1 / -1; max-width: 100%; justify-self: start; }
  .site-nav a { padding-inline: clamp(3px, 2.8vw, 12px); }
}
@media (prefers-contrast: more), (forced-colors: active) {
  .nav-glass { border: 1px solid currentColor; }
  .site-nav a[aria-current] { text-decoration: underline; }
}
@media (prefers-reduced-transparency: reduce), (prefers-contrast: more), (forced-colors: active) {
  .nav-glass::before { display: none; }
}
@media (prefers-reduced-motion: reduce) {
  .nav-thumb { transition: none; }
  .nav-glass { transform: none; transition: none; }
  .site-nav[data-dragging] .nav-glass { transition: none; }
}
</style>
