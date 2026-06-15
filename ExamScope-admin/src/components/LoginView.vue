<template>
  <main class="login-shell">
    <section class="login-stage">
      <div class="login-brand">
        <div class="brand-kicker">
          <span class="brand-mark">E</span>
          <div>
            <p>ExamScope Console</p>
            <small>招生数据管理中枢</small>
          </div>
        </div>

        <div class="brand-copy">
          <span class="eyebrow">Focus Mode</span>
          <h1>把复杂信息收进一束清晰视线。</h1>
          <p>进入 ExamScope，继续维护院校、专业与招生资源，让后台工作保持轻快、明确、有秩序。</p>
        </div>

        <div class="scope-art" aria-hidden="true">
          <span class="scope-ring ring-one"></span>
          <span class="scope-ring ring-two"></span>
          <span class="scope-ring ring-three"></span>
          <span class="scope-scan"></span>
          <span class="scope-ray ray-one"></span>
          <span class="scope-ray ray-two"></span>
          <span class="scope-ray ray-three"></span>
          <div class="scope-core">
            <span>ExamScope</span>
            <strong>Focus</strong>
          </div>
        </div>
      </div>

      <el-form class="login-panel" :model="form" @submit.prevent>
        <div class="panel-head">
          <span>后台登录</span>
          <small>默认 admin / admin123</small>
        </div>
        <el-form-item>
          <el-input v-model="form.username" size="large" placeholder="管理员账号" />
        </el-form-item>
        <el-form-item>
          <el-input v-model="form.password" size="large" type="password" show-password placeholder="密码" @keyup.enter="submit" />
        </el-form-item>
        <el-button class="login-button" size="large" :loading="loading" @click="submit">进入管理端</el-button>
      </el-form>
    </section>
  </main>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { login, setToken } from '../api'

const emit = defineEmits(['success'])
const loading = ref(false)
const form = reactive({ username: 'admin', password: 'admin123' })

async function submit() {
  loading.value = true
  try {
    const data = await login(form)
    setToken(data.token)
    ElMessage.success('欢迎回来，数据中台已就绪')
    emit('success', data.user)
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    loading.value = false
  }
}
</script>
