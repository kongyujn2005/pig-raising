import { reactive } from 'vue'
import { api } from '../api'

export const store = reactive({
  backendOnline: false,
  syncing: false,
  lastSync: '',
  overview: null,
  devices: [],
  rules: [],
  snapshot: { houses: [], devices: [] },
  engine: null,
  ruleStates: [],
  autoHouses: [],
  logs: [],
  alarms: [],
  videoEvents: [],
  cameras: [],
  control: { houses: [], operator: '' }
})

let timer = null
let inFlight = false

function stamp() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  return `${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}

export async function syncAll() {
  if (inFlight) return
  inFlight = true
  store.syncing = true
  try {
    const [overview, devices, rules, snapshot, autoStatus, logs, alarms, videoEvents, cameras, control] =
      await Promise.all([
        api.dashboard.overview(),
        api.devices.list(),
        api.rules.list(),
        api.monitor.snapshot(),
        api.auto.status(),
        api.auto.logs(80),
        api.alarms.list(),
        api.videos.events(50),
        api.videos.cameras(),
        api.control.state()
      ])
    store.overview = overview
    store.devices = Array.isArray(devices) ? devices : []
    store.rules = Array.isArray(rules) ? rules : []
    store.snapshot = snapshot || { houses: [], devices: [] }
    store.engine = autoStatus?.engine || null
    store.ruleStates = autoStatus?.rules || []
    store.autoHouses = autoStatus?.houses || []
    store.logs = Array.isArray(logs) ? logs : []
    store.alarms = Array.isArray(alarms) ? alarms : []
    store.videoEvents = Array.isArray(videoEvents) ? videoEvents : []
    store.cameras = Array.isArray(cameras) ? cameras : []
    store.control = control || { houses: [] }
    store.backendOnline = true
    store.lastSync = stamp()
  } catch (e) {
    store.backendOnline = false
  } finally {
    store.syncing = false
    inFlight = false
  }
}

export function startPolling(interval = 3000) {
  stopPolling()
  syncAll()
  timer = setInterval(syncAll, interval)
}

export function stopPolling() {
  if (timer) clearInterval(timer)
  timer = null
}

export function deviceById(id) {
  return store.devices.find((d) => d.id === id) || null
}

export function houseOptions() {
  const map = new Map()
  ;(store.snapshot.houses || []).forEach((h) =>
    map.set(h.houseId, {
      label: h.houseName,
      category: h.category,
      categoryName: h.categoryName,
      species: h.species,
      speciesName: h.speciesName
    })
  )
  ;(store.devices || []).forEach((d) => {
    if (d.houseId && !map.has(d.houseId)) {
      map.set(d.houseId, {
        label: d.houseName,
        category: d.category,
        categoryName: d.categoryName,
        species: d.species,
        speciesName: d.speciesName
      })
    }
  })
  return Array.from(map.entries()).map(([value, meta]) => ({ value, ...meta }))
}

export function houseMeta(houseId) {
  const list = store.snapshot?.houses?.length ? store.snapshot.houses : store.overview?.houses || []
  return list.find((h) => h.houseId === houseId) || null
}

export function activeAlarms() {
  return store.alarms.filter((a) => a.status !== 'RESOLVED')
}
