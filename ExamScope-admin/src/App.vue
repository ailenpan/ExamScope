<template>
  <LoginView v-if="!authed" @success="onLogin" />
  <main v-else class="admin-shell">
    <aside class="sidebar">
      <div class="brand">
        <span class="brand-mark">E</span>
        <div>
          <strong>ExamScope</strong>
          <small>Data Console</small>
        </div>
      </div>
      <nav class="nav">
        <section v-for="group in visibleNavGroups" :key="group.title">
          <p>{{ group.title }}</p>
          <button
            v-for="item in group.items"
            :key="item.key"
            :class="{ active: active === item.key }"
            @click="active = item.key"
          >
            <component :is="Icons[item.icon]" />
            <span>{{ item.label }}</span>
          </button>
        </section>
      </nav>
    </aside>

    <section class="workspace">
      <header class="topbar">
        <div>
          <span class="eyebrow">Live Data Loop</span>
          <h1>{{ activeTitle }}</h1>
        </div>
        <div class="user-pill">
          <span>{{ user.realName || user.username || '管理员' }}</span>
          <el-button link @click="logout">退出</el-button>
        </div>
      </header>

      <DashboardView v-if="active === 'dashboard'" />
      <SchoolManagementView v-else-if="active === 'schools'" />
      <ResourceView v-else :resource="active" :key="active" />
    </section>
  </main>
</template>

<script setup>
import { computed, ref } from 'vue'
import * as Icons from 'lucide-vue-next'
import LoginView from './components/LoginView.vue'
import DashboardView from './components/DashboardView.vue'
import ResourceView from './components/ResourceView.vue'
import SchoolManagementView from './components/SchoolManagementView.vue'
import { clearToken, getToken } from './api'
import { getResourceConfig, navGroups } from './resourceConfig'

const authed = ref(Boolean(getToken()))
const active = ref('dashboard')
const user = ref(JSON.parse(localStorage.getItem('examscope_admin_user') || '{}'))
const schoolChildResources = new Set(['school-profiles', 'school-rankings', 'school-media', 'school-facts', 'campus-addresses', 'school-subjects', 'adjustment-notices'])
const visibleNavGroups = computed(() => navGroups.map((group) => ({
  ...group,
  items: group.items.filter((item) => !schoolChildResources.has(item.key))
})))

const activeTitle = computed(() => active.value === 'dashboard' ? '数据看板' : getResourceConfig(active.value).title)

function onLogin(nextUser) {
  user.value = nextUser
  localStorage.setItem('examscope_admin_user', JSON.stringify(nextUser))
  authed.value = true
}

function logout() {
  clearToken()
  localStorage.removeItem('examscope_admin_user')
  authed.value = false
}
</script>
