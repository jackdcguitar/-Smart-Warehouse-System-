import { defineStore } from 'pinia'
import axios from '@/api/axios'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    user: null,
    accessToken: localStorage.getItem('accessToken'),
    refreshToken: localStorage.getItem('refreshToken'),
    permissions: []
  }),

  getters: {
    isAuthenticated: (state) => !!state.accessToken,
    getUser: (state) => state.user
  },

  actions: {
    async login(username, password) {
      try {
        const response = await axios.post('/auth/login', { username, password })
        const { accessToken, refreshToken } = response.data

        this.accessToken = accessToken
        this.refreshToken = refreshToken

        localStorage.setItem('accessToken', accessToken)
        localStorage.setItem('refreshToken', refreshToken)

        await this.fetchUser()
        return true
      } catch (error) {
        console.error('Login failed:', error)
        throw error
      }
    },

    async fetchUser() {
      try {
        const response = await axios.get('/users/me')
        this.user = response.data
        this.permissions = response.data.permissions || []
      } catch (error) {
        console.error('Failed to fetch user:', error)
      }
    },

    logout() {
      this.user = null
      this.accessToken = null
      this.refreshToken = null
      this.permissions = []
      localStorage.removeItem('accessToken')
      localStorage.removeItem('refreshToken')
    },

    hasPermission(permission) {
      return this.permissions.includes(permission)
    }
  }
})
