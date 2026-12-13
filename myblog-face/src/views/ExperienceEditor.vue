<script setup>
import { inject, onMounted, reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { createExperience, getExperience, updateExperience } from '../api/experiences.js'

const route = useRoute()
const router = useRouter()
const notify = inject('pageNotice')
const editing = route.name === 'experience-edit'
const id = route.params.id
const draft = reactive({ year: new Date().getFullYear(), title: '', category: '', description: '' })
const loading = ref(editing)
const saving = ref(false)
const loadError = ref('')
const saveError = ref('')

onMounted(async () => {
  if (!editing) return
  try {
    const { year, title, category, description } = await getExperience(id)
    Object.assign(draft, { year, title, category, description })
  } catch (cause) {
    loadError.value = cause.message
  } finally {
    loading.value = false
  }
})

async function save() {
  if (saving.value) return
  saveError.value = ''

  const experience = {
    year: draft.year,
    title: draft.title.trim(),
    category: draft.category.trim(),
    description: draft.description.trim(),
  }
  if (!experience.title || !experience.category || !experience.description) {
    saveError.value = '请填写标题、类别和描述。'
    return
  }

  saving.value = true
  try {
    if (editing) await updateExperience(id, experience)
    else await createExperience(experience)

    const failure = await router.push({ name: 'experience-list' })
    if (!failure) notify(editing ? '经历已更新。' : '经历已添加。')
  } catch (cause) {
    saveError.value = cause.message
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <section class="editor" aria-labelledby="experience-heading">
    <RouterLink class="action-link" :to="{ name: 'experience-list' }">← 返回岁月足迹</RouterLink>
    <div class="section-top">
      <h1 id="experience-heading" class="page-title">{{ editing ? '编辑经历' : '添加经历' }}</h1>
    </div>
    <p v-if="loading" class="status" role="status">正在读取经历…</p>
    <p v-else-if="loadError" class="status error" role="alert">{{ loadError }}</p>

    <form v-else @submit.prevent="save">
      <div class="field-row">
        <div>
          <label for="experience-year">年份</label>
          <input id="experience-year" v-model.number="draft.year" type="number" min="1" max="9999" step="1" required :readonly="saving">
        </div>
        <div>
          <label for="experience-category">类别</label>
          <input id="experience-category" v-model="draft.category" list="experience-categories" maxlength="60" required :readonly="saving">
          <datalist id="experience-categories">
            <option value="项目"></option>
            <option value="学习"></option>
            <option value="活动"></option>
            <option value="竞赛"></option>
            <option value="成就"></option>
          </datalist>
        </div>
      </div>
      <label for="experience-title">标题</label>
      <input id="experience-title" v-model="draft.title" maxlength="200" required :readonly="saving">
      <label for="experience-description">描述</label>
      <textarea id="experience-description" v-model="draft.description" rows="7" maxlength="2000" required :readonly="saving"></textarea>

      <p v-if="saveError" class="error" role="alert">{{ saveError }}</p>
      <div class="action-row">
        <button class="button primary" type="submit" :disabled="saving">{{ saving ? '正在保存…' : '保存经历' }}</button>
        <RouterLink v-if="!saving" class="button" :to="{ name: 'experience-list' }">取消</RouterLink>
      </div>
    </form>
  </section>
</template>
