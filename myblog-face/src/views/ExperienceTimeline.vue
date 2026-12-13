<script setup>
import { computed, inject, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { deleteExperience, getExperiences } from '../api/experiences.js'
import ConfirmDelete from '../components/ConfirmDelete.vue'

const notify = inject('pageNotice')
const experiences = ref([])
const loading = ref(true)
const loadError = ref('')
const deleteError = ref('')
const deletingId = ref(null)
const confirmation = ref(null)

const years = computed(() => {
  const groups = new Map()
  for (const experience of experiences.value) {
    if (!groups.has(experience.year)) groups.set(experience.year, [])
    groups.get(experience.year).push(experience)
  }
  return [...groups.entries()].sort(([left], [right]) => right - left)
})

async function loadExperiences() {
  loading.value = true
  loadError.value = ''
  try {
    const data = await getExperiences()
    if (!Array.isArray(data)) throw new Error('服务未返回经历列表。')
    experiences.value = data
  } catch (cause) {
    loadError.value = cause.message
  } finally {
    loading.value = false
  }
}

function confirmRemoval(experience) {
  confirmation.value.open({
    title: '删除经历？',
    description: '「' + experience.title + '」删除后无法恢复。',
    value: experience,
  })
}

async function remove(experience) {
  if (deletingId.value !== null) return

  deleteError.value = ''
  notify('')
  deletingId.value = experience.id
  try {
    await deleteExperience(experience.id)
    notify('经历已删除。')
    await loadExperiences()
  } catch (cause) {
    deleteError.value = cause.message
  } finally {
    deletingId.value = null
  }
}

onMounted(loadExperiences)
</script>

<template>
  <section aria-labelledby="experiences-heading">
    <header class="section-top">
      <h1 id="experiences-heading" class="page-title">岁月足迹</h1>
      <RouterLink class="button" :to="{ name: 'experience-create' }">添加经历</RouterLink>
    </header>

    <p v-if="deleteError" class="status error" role="alert">{{ deleteError }}</p>
    <p v-if="loading" class="status" role="status">正在读取经历…</p>
    <div v-else-if="loadError" class="action-row">
      <p class="status error" role="alert">{{ loadError }}</p>
      <button class="button" type="button" @click="loadExperiences">重试</button>
    </div>
    <p v-else-if="years.length === 0" class="empty">还没有经历。添加第一条经历来开始时间轴。</p>

    <template v-else>
      <p class="meta journey-count">{{ years.length }} 个年份 · {{ experiences.length }} 条经历</p>
      <div id="year-groups">
        <section v-for="[year, entries] in years" :key="year" class="year-group" :aria-labelledby="'year-' + year">
          <h2 :id="'year-' + year" class="year-heading">{{ year }}</h2>
          <ul class="year-list">
            <li v-for="experience in entries" :key="experience.id" class="year-entry">
              <div>
                <p class="meta">{{ experience.category }}</p>
                <h3>{{ experience.title }}</h3>
                <p class="description">{{ experience.description }}</p>
              </div>
              <div class="action-row">
                <RouterLink
                  v-if="deletingId === null"
                  class="button text-button"
                  :to="{ name: 'experience-edit', params: { id: experience.id } }"
                  :aria-label="'编辑 ' + experience.title"
                >编辑</RouterLink>
                <button
                  class="button text-button danger"
                  type="button"
                  :disabled="deletingId !== null"
                  :aria-label="'删除 ' + experience.title"
                  @click="confirmRemoval(experience)"
                >{{ deletingId === experience.id ? '正在删除…' : '删除' }}</button>
              </div>
            </li>
          </ul>
        </section>
      </div>
    </template>
    <ConfirmDelete ref="confirmation" @confirm="remove" />
  </section>
</template>
