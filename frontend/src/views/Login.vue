<template>
  <div class="login-container">
    <div class="login-card card">
      <h1 class="text-center mb-3">智能倉儲管理系統</h1>

      <div v-if="error" class="alert alert-error mb-2">
        {{ error }}
      </div>

      <form @submit.prevent="handleLogin">
        <div class="form-group">
          <label class="form-label">用戶名</label>
          <input
            v-model="form.username"
            type="text"
            class="form-input"
            placeholder="請輸入用戶名"
            required
          />
        </div>

        <div class="form-group">
          <label class="form-label">密碼</label>
          <input
            v-model="form.password"
            type="password"
            class="form-input"
            placeholder="請輸入密碼"
            required
          />
        </div>

        <button type="submit" class="btn btn-primary" style="width: 100%;">
          登入
        </button>
      </form>
    </div>
  </div>
</template>

<script>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

export default {
  name: 'Login',
  setup() {
    const router = useRouter()
    const authStore = useAuthStore()

    const form = ref({
      username: '',
      password: ''
    })

    const error = ref('')

    const handleLogin = async () => {
      try {
        error.value = ''
        await authStore.login(form.value.username, form.value.password)
        router.push('/')
      } catch (err) {
        error.value = '登入失敗，請檢查用戶名和密碼'
      }
    }

    return {
      form,
      error,
      handleLogin
    }
  }
}
</script>

<style scoped>
.login-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.login-card {
  width: 100%;
  max-width: 400px;
  padding: 40px;
}

h1 {
  color: #333;
  margin-bottom: 30px;
}
</style>
