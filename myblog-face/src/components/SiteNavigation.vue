<script setup>
import { computed, onBeforeUnmount, onMounted, ref, shallowRef, useId, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()
const sections = [
  { name: 'article-list', label: '文章', prefix: '/articles/' },
  { name: 'experience-list', label: '岁月足迹', prefix: '/experiences/' },
  { name: 'api-reference', label: '接口参考' },
]
const activeIndex = computed(() => route.name === 'article-create' ? sections.length : sections.findIndex(section =>
  route.name === section.name || (section.prefix && route.path.startsWith(section.prefix)),
))

const morphing = ref(false)
const dragBounds = shallowRef(null)
const dragging = ref(false)
const returningFromEdge = ref(false)
const stretch = ref(0)
const trail = ref(0)
let relaxTimer
let selectionAnimation
let gesture
let suppressClick = false

const navTrack = ref(null)
const writeBase = ref(null)
const thumb = ref(null)
const layout = ref(null)
const inset = 4
let resizeObserver

const lensId = useId()
const lensMap = ref('')

function createLensMap() {
  const canvas = document.createElement('canvas')
  canvas.width = 96
  canvas.height = 48
  const context = canvas.getContext('2d')
  if (!context) return ''

  const { width, height } = canvas
  const map = context.createImageData(width, height)
  for (let row = 0; row < height; row++) {
    for (let column = 0; column < width; column++) {
      const x = 2 * (column + .5) / width - 1
      const y = 2 * (row + .5) / height - 1
      // Sample inward near the rim and leave the center undistorted.
      const rim = Math.max(0, Math.min(1, (Math.hypot(x, y) - .4) / .6))
      const bend = rim * rim * .4
      const offset = (row * width + column) * 4
      map.data[offset] = 128 - x * bend * 255
      map.data[offset + 1] = 128 - y * bend * 255
      map.data[offset + 3] = 255
    }
  }
  context.putImageData(map, 0, 0)
  return canvas.toDataURL()
}

function measureTracks() {
  const host = navTrack.value.parentElement.getBoundingClientRect()
  const localBounds = element => {
    const bounds = element.getBoundingClientRect()
    return { x: bounds.left - host.left, y: bounds.top - host.top, width: bounds.width, height: bounds.height }
  }
  const nav = localBounds(navTrack.value)
  const write = localBounds(writeBase.value)
  layout.value = {
    nav, write,
    step: (nav.width - inset * 2) / sections.length,
    thumbHeight: nav.height - inset * 2,
  }
}

function boundsFor(index) {
  const { nav, write, step, thumbHeight } = layout.value
  return index === sections.length
    ? { x: write.x + inset, y: write.y + inset, width: write.width - inset * 2, height: write.height - inset * 2 }
    : { x: nav.x + inset + index * step, y: nav.y + inset, width: step, height: thumbHeight }
}

function transformFor(bounds) {
  const { step, thumbHeight } = layout.value
  return `translate(${bounds.x}px, ${bounds.y}px) scale(${bounds.width / step}, ${bounds.height / thumbHeight})`
}

const thumbStyle = computed(() => {
  if (!layout.value || activeIndex.value < 0) return
  return {
    '--thumb-width': layout.value.step + 'px',
    '--thumb-height': layout.value.thumbHeight + 'px',
    '--thumb-transform': transformFor(dragBounds.value ?? boundsFor(activeIndex.value)),
    '--nav-stretch': stretch.value,
    '--nav-trail': trail.value,
    '--nav-lens': lensMap.value ? 'url(#' + lensId + ')' : undefined,
  }
})

onMounted(() => {
  if (window.chrome && CSS.supports('backdrop-filter', 'url("#lens")')) lensMap.value = createLensMap()
  measureTracks()
  resizeObserver = new ResizeObserver(measureTracks)
  resizeObserver.observe(navTrack.value.parentElement)
  resizeObserver.observe(navTrack.value)
  resizeObserver.observe(writeBase.value)
})

function centerOf(bounds) {
  return { x: bounds.x + bounds.width / 2, y: bounds.y + bounds.height / 2 }
}

function startDrag(event) {
  suppressClick = false
  if (!event.isPrimary || event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return
  const link = event.target.closest('a')
  const rect = thumb.value?.getBoundingClientRect()
  if (!link || !rect?.width || !layout.value) return
  if (event.clientX < rect.left || event.clientX > rect.right || event.clientY < rect.top || event.clientY > rect.bottom) return

  const host = navTrack.value.parentElement.getBoundingClientRect()
  const origin = { x: rect.left - host.left, y: rect.top - host.top, width: rect.width, height: rect.height }
  const anchors = Array.from({ length: sections.length + 1 }, (_, index) => centerOf(boundsFor(index)))
  gesture = {
    id: event.pointerId,
    origin,
    center: centerOf(origin),
    anchors,
    minX: Math.min(...anchors.map(point => point.x)),
    maxX: Math.max(...anchors.map(point => point.x)),
    minY: Math.min(...anchors.map(point => point.y)),
    maxY: Math.max(...anchors.map(point => point.y)),
    step: layout.value.step,
    originX: event.clientX,
    originY: event.clientY,
    lastX: event.clientX,
    lastY: event.clientY,
    lastTime: event.timeStamp,
    velocityX: 0,
    velocityY: 0,
  }
  returningFromEdge.value = false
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

function stopMorph() {
  selectionAnimation?.cancel()
  selectionAnimation = undefined
  morphing.value = false
}

watch(activeIndex, (next, previous) => {
  const element = thumb.value
  if (next < 0 || previous < 0 || dragBounds.value !== null || !element || !layout.value) return
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return

  const visible = element.getBoundingClientRect()
  const host = navTrack.value.parentElement.getBoundingClientRect()
  const startRadius = getComputedStyle(element).borderRadius
  const left = visible.left - host.left
  const right = visible.right - host.left
  const top = visible.top - host.top
  const target = boundsFor(next)
  const movingRight = target.x + target.width / 2 > (left + right) / 2
  const { step, thumbHeight } = layout.value
  const radius = thumbHeight / 2
  const startingStretch = Math.max(0, (right - left) / step - 1)
  const frames = Array.from({ length: 21 }, (_, index) => {
    const time = index / 20
    const lead = springProgress(time, 11)
    const follow = springProgress(time, 6.3)
    const leftEdge = left + (target.x - left) * (movingRight ? follow : lead)
    const rightEdge = right + (target.x + target.width - right) * (movingRight ? lead : follow)
    const width = rightEdge - leftEdge
    const stretch = Math.max(0, width / step - 1)
    const startHeight = visible.height + startingStretch * thumbHeight * .24
    const thickness = startHeight + (target.height - startHeight) * follow - stretch * thumbHeight * .24
    const frontRadius = radius * (1 + stretch * .12)
    const rearRadius = radius * Math.max(.5, 1 - stretch * .48)
    const [leftRadius, rightRadius] = movingRight ? [rearRadius, frontRadius] : [frontRadius, rearRadius]
    const nominalHeight = visible.height + (target.height - visible.height) * follow
    const y = top + (target.y - top) * follow + (nominalHeight - thickness) / 2
    const bounds = { x: leftEdge, y, width, height: thickness }

    return {
      transform: transformFor(index === 20 ? target : bounds),
      borderRadius: index === 0 ? startRadius
        : index === 20 ? '22px / 50%' : `${leftRadius}px ${rightRadius}px ${rightRadius}px ${leftRadius}px / 50%`,
      offset: time,
    }
  })

  stopMorph()
  morphing.value = true
  const animation = element.animate(frames, { duration: 330, fill: 'backwards' })
  selectionAnimation = animation
  animation.onfinish = () => {
    if (selectionAnimation === animation) stopMorph()
  }
}, { flush: 'sync' })

onBeforeUnmount(() => {
  resizeObserver?.disconnect()
  relaxGlass()
  stopMorph()
})

function moveDrag(event) {
  if (gesture?.id !== event.pointerId) return
  const dx = event.clientX - gesture.originX
  const dy = event.clientY - gesture.originY
  if (!dragging.value && Math.abs(dx) < 5) return
  if (!dragging.value && selectionAnimation) stopMorph()

  const elapsed = event.timeStamp - gesture.lastTime
  const sampleTime = Math.max(8, elapsed)
  const velocityX = (event.clientX - gesture.lastX) / sampleTime
  const velocityY = (event.clientY - gesture.lastY) / sampleTime
  gesture.velocityX = elapsed > 80 ? velocityX : gesture.velocityX * .3 + velocityX * .7
  gesture.velocityY = elapsed > 80 ? velocityY : gesture.velocityY * .3 + velocityY * .7
  gesture.lastX = event.clientX
  gesture.lastY = event.clientY
  gesture.lastTime = event.timeStamp

  const rawX = gesture.center.x + dx
  const edgeX = Math.max(gesture.minX, Math.min(gesture.maxX, rawX))
  const overshoot = rawX - edgeX
  const maxPull = gesture.step * .22
  const pull = overshoot * .55 / (1 + Math.abs(overshoot) * .55 / maxPull)
  const x = edgeX + pull
  const y = Math.max(gesture.minY, Math.min(gesture.maxY, gesture.center.y + dy))
  const { width, height } = gesture.origin
  dragBounds.value = { x: x - width / 2, y: y - height / 2, width, height }

  const inTrackStretch = Math.min(.18, .035 + Math.abs(gesture.velocityX) * .12)
  const pressure = Math.min(1, Math.abs(pull) / (maxPull * .55))
  stretch.value = inTrackStretch * (1 - pressure) - pressure * .065
  trail.value = -Math.sign(gesture.velocityX) * inTrackStretch * .3 * (1 - pressure)
  clearTimeout(relaxTimer)
  relaxTimer = setTimeout(relaxGlass, 75)
  dragging.value = true
}

async function finishDrag(event) {
  if (gesture?.id !== event.pointerId) return
  const last = gesture
  gesture = undefined
  if (!dragging.value) return

  const limit = last.step * .45
  const project = velocity => event.timeStamp - last.lastTime < 80
    ? Math.max(-limit, Math.min(limit, velocity * 95)) : 0
  const x = last.center.x + event.clientX - last.originX + project(last.velocityX)
  const y = last.center.y + event.clientY - last.originY + project(last.velocityY)
  const distance = point => Math.hypot(point.x - x, point.y - y)
  const target = last.anchors.reduce((closest, point, index) =>
    distance(point) < distance(last.anchors[closest]) ? index : closest, 0)
  const landing = boundsFor(target)
  const released = centerOf(dragBounds.value)
  returningFromEdge.value = released.x < last.minX - .5 || released.x > last.maxX + .5

  suppressClick = true
  dragBounds.value = landing
  dragging.value = false
  relaxGlass()
  try {
    if (target !== activeIndex.value) {
      await router.push({ name: sections[target]?.name ?? 'article-create' })
    }
  } finally {
    if (dragBounds.value === landing) dragBounds.value = null
  }
}

function cancelDrag(event) {
  if (gesture?.id !== event.pointerId) return
  gesture = undefined
  suppressClick = dragging.value
  dragging.value = false
  relaxGlass()
  dragBounds.value = null
}

function blockDragClick(event) {
  if (!suppressClick || !event.detail) return
  suppressClick = false
  event.preventDefault()
  event.stopPropagation()
}
const dragEvents = {
  pointerdown: startDrag,
  pointermove: moveDrag,
  pointerup: finishDrag,
  pointercancel: cancelDrag,
  lostpointercapture: cancelDrag,
}
</script>

<template>
  <nav
    ref="navTrack"
    class="site-nav"
    aria-label="博客导航"
    :data-dragging="dragging || undefined"
    v-on="dragEvents"
    @click.capture="blockDragClick"
    @dragstart.prevent
  >
    <RouterLink
      v-for="(section, index) in sections"
      :key="section.name"
      :to="{ name: section.name }"
      :aria-current="activeIndex === index ? (route.name === section.name ? 'page' : 'location') : undefined"
    >{{ section.label }}</RouterLink>
  </nav>
  <div
    ref="writeBase"
    class="write-base"
    :data-dragging="dragging || undefined"
    v-on="dragEvents"
    @click.capture="blockDragClick"
    @dragstart.prevent
  >
    <RouterLink class="write-link" :to="{ name: 'article-create' }">
      <svg class="icon" aria-hidden="true" viewBox="0 0 24 24"><path d="m14 6 4 4M5 19l1-5L16 4a2 2 0 0 1 3 0l1 1a2 2 0 0 1 0 3L10 18z"/></svg>
      写文章
    </RouterLink>
  </div>
  <span
    v-if="layout && activeIndex >= 0"
    ref="thumb"
    class="nav-thumb"
    :style="thumbStyle"
    :data-dragging="dragging || undefined"
    :data-morphing="morphing || undefined"
    :data-edge-return="returningFromEdge || undefined"
    @transitionend.self="returningFromEdge = false"
    :data-write="activeIndex === sections.length || undefined"
    aria-hidden="true"
  >
    <span class="nav-glass glass-surface" />
  </span>
  <svg v-if="lensMap" class="nav-lens-filter" width="0" height="0" aria-hidden="true">
    <defs>
      <filter :id="lensId" x="0%" y="0%" width="100%" height="100%" color-interpolation-filters="sRGB">
        <feImage :href="lensMap" preserveAspectRatio="none" result="lens" />
        <feDisplacementMap in="SourceGraphic" in2="lens" scale="16" xChannelSelector="R" yChannelSelector="G" />
      </filter>
    </defs>
  </svg>
</template>

<style scoped>
.site-nav, .write-base {
  display: grid;
  padding: 4px;
  border-radius: var(--pill);
  background: var(--fill);
  -webkit-tap-highlight-color: transparent;
  touch-action: pan-y pinch-zoom;
  user-select: none;
}
.site-nav {
  position: relative;
  grid-template-columns: repeat(3, minmax(0, 1fr));
}
.write-base, .nav-thumb[data-write] { --write-blue: light-dark(#82baff, var(--accent)); }
.write-base {
  justify-self: end;
  background: var(--write-blue);
}
.site-nav a, .write-link {
  position: relative;
  z-index: 2;
  min-height: 44px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding-inline: 16px;
  border-radius: var(--pill);
  color: var(--secondary);
  white-space: nowrap;
  font-size: .875rem;
  font-weight: 600;
}
.site-nav a:hover, .site-nav a[aria-current] { color: var(--label); }
.write-link {
  gap: 6px;
  color: light-dark(#092747, #fff);
}
.write-link .icon { width: 16px; height: 16px; }
.site-nav a[aria-current], .write-link[aria-current] { cursor: grab; }
.site-nav[data-dragging], .site-nav[data-dragging] a, .write-base[data-dragging] .write-link { cursor: grabbing; }
.nav-thumb {
  position: absolute;
  z-index: 1;
  top: 0;
  left: 0;
  width: var(--thumb-width);
  height: var(--thumb-height);
  border-radius: 22px / 50%;
  pointer-events: none;
  transform-origin: top left;
  transform: var(--thumb-transform);
  transition: transform 380ms var(--navigation-ease);
  transition-timing-function: linear(0, .11 6%, .43 16%, .71 25%, .88 35%, .96 47%, 1.006 66%, 1);
}
.nav-glass {
  --glass-solid: light-dark(#fff, #4b4b50);
  --glass-fill: transparent;
  --nav-blur: 8px;
  --nav-color: saturate(125%) brightness(1.24);
  --glass-filter: var(--nav-refraction, blur(0)) blur(var(--nav-blur)) var(--nav-color);
  --glass-shadow: light-dark(rgb(0 0 0 / .09), rgb(0 0 0 / .28));
  position: absolute;
  inset: 0;
  border-radius: inherit;
  transform: translateX(calc(var(--nav-trail) * 100%))
    scale(calc(1 + var(--nav-stretch)), calc(1 + var(--nav-lift, 0) - var(--nav-stretch) * .38));
  transition: transform 400ms var(--navigation-ease);
  transition-timing-function: linear(0, .12 8%, .54 19%, .89 32%, 1.04 48%, 1.025 65%, 1);
}
.nav-thumb[data-write] .nav-glass {
  --glass-solid: color-mix(in srgb, var(--write-blue) 92%, black);
  --nav-color: saturate(130%) contrast(1.04);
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
.nav-thumb[data-edge-return],
.nav-thumb[data-edge-return] .nav-glass {
  transition-duration: 250ms;
  transition-timing-function: linear(0, .024 3%, .14 8%, .37 16%, .62 26%, .81 38%, .92 52%, .978 70%, .995 86%, 1);
}
.nav-thumb[data-dragging],
.nav-thumb[data-morphing] { transition: none; }
.nav-thumb[data-dragging] .nav-glass {
  --nav-lift: .045;
  transition: transform 85ms ease-out;
}
.nav-thumb[data-dragging] .nav-glass::before { opacity: .55; }

.nav-lens-filter { position: absolute; pointer-events: none; }
@media (prefers-reduced-motion: no-preference) {
  .nav-thumb:is([data-dragging], [data-morphing], [data-edge-return]) .nav-glass {
    --nav-refraction: var(--nav-lens, blur(0));
    --nav-blur: 2px;
  }
}

@media (max-width: 734px) {
  .site-nav { grid-row: 2; grid-column: 1 / -1; max-width: 100%; justify-self: start; }
  .site-nav a, .write-link { padding-inline: clamp(3px, 2.8vw, 12px); }
}
@media (prefers-contrast: more), (forced-colors: active) {
  .nav-glass { border: 1px solid currentColor; }
  .site-nav a[aria-current], .write-link[aria-current] { text-decoration: underline; }
}
@media (prefers-reduced-transparency: reduce), (prefers-contrast: more), (forced-colors: active) {
  .nav-glass::before { display: none; }
}
@media (prefers-reduced-motion: reduce) {
  .nav-thumb { transition: none; }
  .nav-glass { transform: none; transition: none; }
  .nav-thumb[data-dragging] .nav-glass { transition: none; }
}
</style>
