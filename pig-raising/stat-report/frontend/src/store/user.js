import { defineStore } from 'pinia'
import { authApi } from '../api'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('mes_token') || '',
    user: JSON.parse(localStorage.getItem('mes_user') || 'null')
  }),
  getters: {
    isAdmin: (state) => state.user && state.user.role === 'ADMIN',
    roleName: (state) => {
      const map = { ADMIN: '管理员', PLANNER: '计划员', OPERATOR: '操作工', QC: '质检员' }
      return (state.user && map[state.user.role]) || '访客'
    }
  },
  actions: {
    async login (form) {
      const res = await authApi.login(form)
      this.token = res.data.token
      this.user = res.data.user
      localStorage.setItem('mes_token', this.token)
      localStorage.setItem('mes_user', JSON.stringify(this.user))
      return res
    },
    async loadMe () {
      const res = await authApi.me()
      this.user = res.data
      localStorage.setItem('mes_user', JSON.stringify(this.user))
      return res.data
    },
    logout () {
      authApi.logout().catch(() => {})
      this.token = ''
      this.user = null
      localStorage.removeItem('mes_token')
      localStorage.removeItem('mes_user')
    }
  }
})
