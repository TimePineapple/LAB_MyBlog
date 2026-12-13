import { createRouter, createWebHistory } from 'vue-router'
import ArticleList from './views/ArticleList.vue'
import ArticleDetail from './views/ArticleDetail.vue'
import ArticleEditor from './views/ArticleEditor.vue'
import ExperienceTimeline from './views/ExperienceTimeline.vue'
import ExperienceEditor from './views/ExperienceEditor.vue'
import ApiReference from './views/ApiReference.vue'

export default createRouter({
  history: createWebHistory(),
  scrollBehavior(_to, _from, position) {
    return position ?? { top: 0 }
  },
  routes: [
    { path: '/', name: 'article-list', component: ArticleList },
    { path: '/new', name: 'article-create', component: ArticleEditor },
    { path: '/articles/:id', name: 'article-detail', component: ArticleDetail },
    { path: '/articles/:id/edit', name: 'article-edit', component: ArticleEditor },
    { path: '/experiences', name: 'experience-list', component: ExperienceTimeline },
    { path: '/experiences/new', name: 'experience-create', component: ExperienceEditor },
    { path: '/experiences/:id/edit', name: 'experience-edit', component: ExperienceEditor },
    { path: '/api-reference', name: 'api-reference', component: ApiReference },
  ],
})
