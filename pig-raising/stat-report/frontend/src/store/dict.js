import { defineStore } from 'pinia'
import http from '../api/http'

/** 基础数据字典：页面中做 id → 名称 的映射 */
const SOURCES = {
  workshop: '/workshop/list',
  line: '/line/list',
  device: '/device/list',
  process: '/process/list',
  material: '/material/list',
  warehouse: '/warehouse/list',
  customer: '/customer/list',
  route: '/route/list',
  user: '/user/list'
}

export const useDictStore = defineStore('dict', {
  state: () => ({
    data: {},
    loaded: false
  }),
  getters: {
    workshops: (s) => s.data.workshop || [],
    lines: (s) => s.data.line || [],
    devices: (s) => s.data.device || [],
    processes: (s) => s.data.process || [],
    materials: (s) => s.data.material || [],
    warehouses: (s) => s.data.warehouse || [],
    customers: (s) => s.data.customer || []
  },
  actions: {
    async loadAll (force = false) {
      if (this.loaded && !force) return
      const tasks = Object.entries(SOURCES).map(async ([key, url]) => {
        try {
          const res = await http.get(url)
          this.data[key] = res.data || []
        } catch (e) {
          this.data[key] = this.data[key] || []
        }
      })
      await Promise.all(tasks)
      this.loaded = true
    },
    async load (key) {
      const url = SOURCES[key]
      if (!url) return []
      const res = await http.get(url)
      this.data[key] = res.data || []
      return this.data[key]
    },
    name (key, id) {
      if (id === null || id === undefined || id === '') return ''
      const list = this.data[key] || []
      const row = list.find((item) => String(item.id) === String(id))
      if (!row) return ''
      return row.name || row.realName || row.orderNo || row.batchNo || row.code || ''
    },
    options (key, labelKey = 'name') {
      const list = this.data[key] || []
      return list.map((item) => ({
        label: item[labelKey] || item.name || item.code,
        value: item.id
      }))
    }
  }
})
