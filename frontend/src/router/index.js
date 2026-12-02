import { createRouter, createWebHistory } from 'vue-router'
import { getToken } from '../api/http'

const routes = [
  {
    path: '/',
    redirect: '/admin/activities'
  },
  {
    path: '/admin/login',
    name: 'AdminLogin',
    component: () => import('../views/admin/AdminLoginView.vue'),
    meta: { title: '管理员登录 - 高校学生活动管理系统' }
  },
  {
    path: '/admin',
    component: () => import('../views/admin/AdminLayout.vue'),
    meta: { requiresAuth: true },
    redirect: '/admin/activities',
    children: [
      {
        path: 'activities',
        name: 'AdminActivities',
        component: () => import('../views/admin/ActivityListPlaceholder.vue'),
        meta: { title: '活动列表管理', requiresAuth: true }
      },
      {
        path: 'colleges',
        name: 'AdminColleges',
        component: () => import('../views/admin/CollegeManageView.vue'),
        meta: { title: '学院字典维护', requiresAuth: true }
      }
    ]
  },
  {
    path: '/p/:publicCode',
    name: 'PublicPoster',
    component: () => import('../views/public/PublicPosterPlaceholder.vue'),
    meta: { title: '活动宣传页' }
  },
  {
    path: '/checkin/:activityId',
    name: 'PublicCheckin',
    component: () => import('../views/public/PublicCheckinPlaceholder.vue'),
    meta: { title: '现场扫码签到' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  if (to.meta?.title) {
    document.title = to.meta.title
  }
  if (to.meta?.requiresAuth && !getToken()) {
    return { path: '/admin/login', query: { redirect: to.fullPath } }
  }
  if (to.path === '/admin/login' && getToken()) {
    return { path: '/admin/activities' }
  }
  return true
})

export default router
