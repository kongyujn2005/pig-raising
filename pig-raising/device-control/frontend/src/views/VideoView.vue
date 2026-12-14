<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>视频监控联动</h2>
        <p>调控过程的可视化记录仪，动作发生即自动录像并打标签</p>
      </div>
      <div class="live-note">
        <span class="dot ok" />
        {{ onlineCameras }} 路在线 / {{ totalCameras }} 路接入
      </div>
    </div>

    <div class="kpi-grid kpi-block">
      <div class="kpi">
        <div class="kpi-label">摄像头总数</div>
        <div class="kpi-value">{{ totalCameras }}<small>路</small></div>
        <div class="kpi-foot">覆盖全部监控单元关键点位</div>
      </div>
      <div class="kpi">
        <div class="kpi-label">在线摄像头</div>
        <div class="kpi-value">{{ onlineCameras }}<small>路</small></div>
        <div class="kpi-foot">可用于联动录制与云台控制</div>
      </div>
      <div class="kpi">
        <div class="kpi-label">今日联动事件</div>
        <div class="kpi-value">{{ todayEvents }}<small>次</small></div>
        <div class="kpi-foot">调控动作触发的自动录像</div>
      </div>
      <div class="kpi">
        <div class="kpi-label">录像中</div>
        <div class="kpi-value">{{ recordingCount }}<small>路</small></div>
        <div class="kpi-foot">在线设备持续录像并打标签</div>
      </div>
    </div>

    <div class="card camera-panel">
      <div class="card-head">
        <div class="card-title">摄像头资源</div>
        <el-select
          v-model="houseFilter"
          placeholder="全部监控单元"
          clearable
          size="small"
          style="width: 150px"
        >
          <el-option v-for="h in cameraHouses" :key="h.value" :label="h.label" :value="h.value" />
        </el-select>
      </div>
      <div class="card-body">
        <div v-if="visibleCameras.length" class="camera-grid">
          <div
            v-for="cam in visibleCameras"
            :key="cam.id"
            class="camera-card"
            tabindex="0"
            @click="openCamera(cam)"
            @keydown.enter="openCamera(cam)"
          >
            <div class="sim-view cam-screen">
              <div class="cam-center">
                <el-icon><VideoCamera /></el-icon>
                <span>{{ cam.name }}</span>
              </div>
              <div class="player-overlay">
                <span class="live" :class="{ off: !isOnline(cam) }">
                  <i />{{ isOnline(cam) ? 'LIVE' : 'OFFLINE' }}
                </span>
                <span class="stamp mono">{{ now.slice(11) }}</span>
              </div>
            </div>
            <div class="cam-info">
              <div class="cam-title">
                <b>{{ cam.name }}</b>
                <el-tag size="small" :type="isOnline(cam) ? 'success' : 'info'" effect="light">
                  {{ isOnline(cam) ? '在线' : '离线' }}
                </el-tag>
              </div>
              <div class="cam-meta">
                <span>
                  <el-icon><Location /></el-icon>
                  {{ cam.houseName || '--' }}
                </span>
                <span>
                  <el-icon><Aim /></el-icon>
                  {{ cam.position || '--' }}
                </span>
                <span>
                  <el-icon><Position /></el-icon>
                  {{ presetOf(cam) }}
                </span>
              </div>
            </div>
          </div>
        </div>
        <el-empty v-else :image-size="80" description="暂无摄像头接入" />
      </div>
    </div>

    <div class="card events-card">
      <div class="card-head">
        <div class="card-title">联动录像事件</div>
        <span class="muted">最新在前 · 动作与执行日志双向关联</span>
      </div>
      <div class="card-body table-body">
        <el-table :data="store.videoEvents" size="small" stripe>
          <el-table-column label="时间" width="150">
            <template #default="{ row }">
              <span class="mono">{{ fmtTime(eventTime(row)) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="houseName" label="监控单元" width="120" show-overflow-tooltip />
          <el-table-column label="事件类型" width="118">
            <template #default="{ row }">
              <el-tag size="small" type="warning" effect="light">{{ eventTypeLabel(row) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="摄像头" width="150" show-overflow-tooltip>
            <template #default="{ row }">{{ cameraOf(row) }}</template>
          </el-table-column>
          <el-table-column label="预置位" width="110">
            <template #default="{ row }">{{ presetOf(row) }}</template>
          </el-table-column>
          <el-table-column label="标签" min-width="180">
            <template #default="{ row }">
              <template v-if="tagList(row).length">
                <el-tag
                  v-for="(tag, idx) in tagList(row)"
                  :key="idx"
                  size="small"
                  effect="plain"
                  class="tag-gap"
                >
                  {{ tag }}
                </el-tag>
              </template>
              <span v-else class="muted">--</span>
            </template>
          </el-table-column>
          <el-table-column label="时长" width="100">
            <template #default="{ row }">
              <span class="mono">{{ fmtDuration(eventDuration(row)) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="关联日志" width="120">
            <template #default="{ row }">
              <span class="mono muted">{{ row.relatedLogId ?? row.logId ?? '--' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="112" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="openPlayback(row)">
                查看回放
              </el-button>
            </template>
          </el-table-column>
          <template #empty>
            <el-empty :image-size="80" description="暂无联动录像事件" />
          </template>
        </el-table>
      </div>
    </div>

    <el-dialog
      v-model="cameraDialog"
      :title="activeCamera?.name || '摄像头'"
      width="720px"
      append-to-body
    >
      <template v-if="activeCamera">
        <div class="sim-view player-view camera-live">
          <div class="player-overlay">
            <span class="live" :class="{ off: !isOnline(activeCamera) }">
              <i />{{ isOnline(activeCamera) ? 'LIVE' : 'OFFLINE' }}
            </span>
            <span class="stamp mono">{{ now }}</span>
          </div>
          <div class="cam-center large">
            <el-icon><VideoCamera /></el-icon>
            <span>
              {{ isOnline(activeCamera) ? '云台已转至预置位，正在录像' : '设备离线，展示最近缓存画面' }}
            </span>
          </div>
        </div>
        <el-descriptions :column="2" border size="small" class="info-desc">
          <el-descriptions-item label="监控单元">
            {{ activeCamera.houseName || '--' }}
          </el-descriptions-item>
          <el-descriptions-item label="安装位置">
            {{ activeCamera.position || '--' }}
          </el-descriptions-item>
          <el-descriptions-item label="预置位">{{ presetOf(activeCamera) }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag size="small" :type="isOnline(activeCamera) ? 'success' : 'info'">
              {{ isOnline(activeCamera) ? '在线' : '离线' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="视频流地址" :span="2">
            <span class="mono stream-url">{{ streamOf(activeCamera) }}</span>
          </el-descriptions-item>
        </el-descriptions>
      </template>
    </el-dialog>

    <el-dialog
      v-model="playbackVisible"
      title="联动录像回放"
      width="760px"
      @closed="playing = false"
      append-to-body
    >
      <template v-if="activeEvent">
        <div class="sim-view player-view">
          <div class="player-overlay">
            <span class="live playback">
              <i />PLAYBACK
            </span>
            <span class="stamp mono">{{ now }}</span>
          </div>
          <button class="play-btn" type="button" @click="togglePlay">
            <el-icon>
              <VideoPause v-if="playing" />
              <VideoPlay v-else />
            </el-icon>
          </button>
          <div class="progress-wrap">
            <span class="mono">00:00</span>
            <div class="fake-progress" :class="{ playing }"><span /></div>
            <span class="mono">{{ fmtDuration(eventDuration(activeEvent)) }}</span>
          </div>
        </div>

        <el-descriptions :column="2" border size="small" class="info-desc">
          <el-descriptions-item label="事件类型">
            {{ eventTypeLabel(activeEvent) }}
          </el-descriptions-item>
          <el-descriptions-item label="监控单元">
            {{ activeEvent.houseName || '--' }}
          </el-descriptions-item>
          <el-descriptions-item label="摄像头">{{ cameraOf(activeEvent) }}</el-descriptions-item>
          <el-descriptions-item label="预置位">{{ presetOf(activeEvent) }}</el-descriptions-item>
          <el-descriptions-item label="标签" :span="2">
            <template v-if="tagList(activeEvent).length">
              <el-tag
                v-for="(tag, idx) in tagList(activeEvent)"
                :key="idx"
                size="small"
                effect="plain"
                class="tag-gap"
              >
                {{ tag }}
              </el-tag>
            </template>
            <span v-else class="muted">--</span>
          </el-descriptions-item>
          <el-descriptions-item label="录像地址" :span="2">
            <span class="mono stream-url">{{ clipOf(activeEvent) }}</span>
          </el-descriptions-item>
        </el-descriptions>

        <p class="play-note">
          <el-icon><InfoFilled /></el-icon>
          调控动作发生即自动录像并打标签，事件与执行日志双向关联，可在自动调控页全链路追溯中查看。
        </p>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { store } from '../store'
import { videoEventMap, fmtTime } from '../utils/format'

const now = ref('')
let clockTimer = null

function tickClock() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  now.value = `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(
    d.getHours()
  )}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}

onMounted(() => {
  tickClock()
  clockTimer = setInterval(tickClock, 1000)
})

onUnmounted(() => {
  if (clockTimer) clearInterval(clockTimer)
})

function isOnline(cam) {
  if (cam?.online != null) return !!cam.online
  return cam?.status === 'ONLINE'
}

const totalCameras = computed(() => store.cameras.length)
const onlineCameras = computed(() => store.cameras.filter((c) => isOnline(c)).length)
const recordingCount = computed(() => {
  const explicit = store.cameras.filter((c) => c.recording === true).length
  return explicit || onlineCameras.value
})
const todayEvents = computed(
  () => store.videoEvents.filter((e) => sameDay(eventTime(e))).length
)

function sameDay(value) {
  if (!value) return false
  const d = new Date(String(value).replace(' ', 'T'))
  if (Number.isNaN(d.getTime())) return false
  const now = new Date()
  return (
    d.getFullYear() === now.getFullYear() &&
    d.getMonth() === now.getMonth() &&
    d.getDate() === now.getDate()
  )
}

const houseFilter = ref('')
const cameraHouses = computed(() => {
  const map = new Map()
  store.cameras.forEach((c) => {
    if (c.houseId != null && !map.has(c.houseId)) {
      map.set(c.houseId, c.houseName || `监控单元 ${c.houseId}`)
    }
  })
  return Array.from(map, ([value, label]) => ({ value, label }))
})
const visibleCameras = computed(() => {
  if (!houseFilter.value) return store.cameras
  return store.cameras.filter((c) => c.houseId === houseFilter.value)
})

function presetOf(row) {
  return row?.preset || row?.presetName || row?.presetPosition || '默认位'
}
function streamOf(cam) {
  return cam?.streamUrl || cam?.url || cam?.stream || '--'
}
function clipOf(ev) {
  return ev?.clipUrl || ev?.videoUrl || ev?.url || '--'
}
function cameraOf(ev) {
  return ev?.cameraName || ev?.camera || ev?.cameraId || '--'
}
function eventTime(ev) {
  return ev?.time || ev?.occurredAt || ev?.createdAt
}
function eventDuration(ev) {
  return ev?.duration ?? ev?.durationSeconds ?? ev?.length
}
function eventTypeLabel(ev) {
  const type = ev?.type || ev?.eventType || ev?.event || ''
  return ev?.eventName || videoEventMap[type] || (type ? String(type).toUpperCase() : '--')
}
function tagList(ev) {
  const tags = ev?.tags ?? ev?.labels ?? ev?.tag
  if (Array.isArray(tags)) return tags
  if (typeof tags === 'string') return tags.split(/[,，\s]+/).filter(Boolean)
  return []
}
function fmtDuration(v) {
  if (v == null || v === '') return '--'
  const n = Number(v)
  if (Number.isNaN(n)) return String(v)
  if (n < 60) return `${n}s`
  return `${Math.floor(n / 60)}分${Math.round(n % 60)}秒`
}

const cameraDialog = ref(false)
const activeCamera = ref(null)

function openCamera(cam) {
  activeCamera.value = cam
  cameraDialog.value = true
  if (isOnline(cam)) {
    ElMessage.success(`云台已转至预置位「${presetOf(cam)}」，开始录像`)
  } else {
    ElMessage.warning('摄像头当前离线，展示最近缓存画面')
  }
}

const playbackVisible = ref(false)
const activeEvent = ref(null)
const playing = ref(false)

function openPlayback(ev) {
  activeEvent.value = ev
  playing.value = false
  playbackVisible.value = true
}

function togglePlay() {
  playing.value = !playing.value
  if (playing.value) {
    ElMessage.info('模拟播放中，回放地址为课程演示数据')
  }
}
</script>

<style scoped>
.live-note {
  display: flex;
  align-items: center;
  font-size: 12.5px;
  color: var(--ink-2);
}

.kpi-block {
  margin-bottom: 14px;
}

.camera-panel {
  margin-bottom: 14px;
}

.camera-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(272px, 1fr));
  gap: 14px;
}

.camera-card {
  border: 1px solid var(--line);
  border-radius: 12px;
  min-width: 0;
  overflow: hidden;
  background: #fff;
  cursor: pointer;
  transition: transform 0.18s ease, box-shadow 0.18s ease, border-color 0.18s ease;
}

.camera-card:hover,
.camera-card:focus-visible {
  transform: translateY(-2px);
  border-color: #b7ded9;
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.1);
  outline: none;
}

.sim-view {
  position: relative;
  overflow: hidden;
  background:
    radial-gradient(circle at 62% 28%, rgba(45, 212, 191, 0.18), transparent 55%),
    linear-gradient(160deg, #123039, #071720 70%);
}

.sim-view::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(94, 234, 212, 0.07) 1px, transparent 1px),
    linear-gradient(90deg, rgba(94, 234, 212, 0.07) 1px, transparent 1px);
  background-size: 28px 28px;
  opacity: 0.7;
  pointer-events: none;
}

.sim-view::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  top: -2px;
  height: 2px;
  background: linear-gradient(90deg, transparent, rgba(94, 234, 212, 0.65), transparent);
  animation: scan 4.2s linear infinite;
  pointer-events: none;
  z-index: 1;
}

@keyframes scan {
  0% {
    top: -2px;
  }
  100% {
    top: 100%;
  }
}

.cam-screen {
  height: 152px;
}

.cam-center {
  position: absolute;
  inset: 0;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  color: rgba(214, 245, 241, 0.86);
  font-size: 12px;
  letter-spacing: 0.5px;
}

.cam-center .el-icon {
  font-size: 30px;
  color: rgba(94, 234, 212, 0.75);
}

.cam-center.large {
  font-size: 13.5px;
  gap: 10px;
}

.cam-center.large .el-icon {
  font-size: 46px;
}

.player-overlay {
  position: absolute;
  inset: 0;
  z-index: 2;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 9px 11px;
  pointer-events: none;
}

.live {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 2px 7px;
  border-radius: 4px;
  background: rgba(225, 29, 72, 0.86);
  color: #fff;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.7px;
}

.live.playback {
  background: rgba(13, 148, 136, 0.85);
}

.live.off {
  background: rgba(100, 116, 139, 0.82);
}

.live i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #fff;
  animation: blink 1.2s ease-in-out infinite;
}

.live.off i {
  animation: none;
}

@keyframes blink {
  0%,
  100% {
    opacity: 1;
  }
  50% {
    opacity: 0.25;
  }
}

.stamp {
  color: rgba(215, 243, 239, 0.78);
  font-size: 10.5px;
  letter-spacing: 0.4px;
}

.cam-info {
  padding: 11px 13px 12px;
}

.cam-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.cam-title b {
  font-size: 13.5px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.cam-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 12px;
  margin-top: 8px;
  font-size: 11.5px;
  color: var(--muted);
}

.cam-meta span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.events-card {
  margin-bottom: 8px;
}

.table-body {
  padding-top: 12px;
}

.tag-gap {
  margin-right: 5px;
  margin-bottom: 2px;
}

.player-view {
  height: 320px;
  border-radius: 12px;
  margin-bottom: 14px;
}

.camera-live {
  height: 300px;
}

.play-btn {
  position: absolute;
  left: 50%;
  top: 50%;
  z-index: 3;
  width: 64px;
  height: 64px;
  border-radius: 50%;
  border: 1px solid rgba(94, 234, 212, 0.6);
  background: rgba(4, 31, 27, 0.55);
  color: #5eead4;
  display: grid;
  place-items: center;
  font-size: 26px;
  cursor: pointer;
  transform: translate(-50%, -50%);
  backdrop-filter: blur(2px);
  transition: background 0.18s ease, transform 0.18s ease;
}

.play-btn:hover {
  background: rgba(13, 148, 136, 0.45);
  transform: translate(-50%, -50%) scale(1.06);
}

.progress-wrap {
  position: absolute;
  left: 14px;
  right: 14px;
  bottom: 12px;
  z-index: 3;
  display: flex;
  align-items: center;
  gap: 10px;
  color: rgba(215, 243, 239, 0.8);
  font-size: 10.5px;
}

.fake-progress {
  flex: 1;
  height: 4px;
  border-radius: 3px;
  background: rgba(255, 255, 255, 0.18);
  overflow: hidden;
}

.fake-progress span {
  display: block;
  width: 12%;
  height: 100%;
  border-radius: 3px;
  background: linear-gradient(90deg, #2dd4bf, #5eead4);
}

.fake-progress.playing span {
  width: 96%;
  transition: width 12s linear;
}

.info-desc {
  margin-top: 2px;
}

.stream-url {
  font-size: 11.5px;
  word-break: break-all;
}

.play-note {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 12px 0 0;
  padding: 9px 12px;
  font-size: 12px;
  line-height: 1.6;
  color: #6b7f90;
  background: #f7fafb;
  border: 1px dashed var(--line);
  border-radius: 8px;
}
</style>
