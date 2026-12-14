<template>
  <div class="page">
    <h3 class="page__title">多渠道告警推送</h3>
    <p class="page__desc">按告警等级选择推送渠道，可单独启停并做连通性测试，下方为最近推送记录。</p>

    <div class="toolbar">
      <el-button :loading="loading" @click="load">刷新渠道</el-button>
      <el-tag type="success" effect="plain">已启用 {{ enabledCount }} 个渠道</el-tag>
    </div>

    <div class="channel-grid" v-loading="loading">
      <el-card v-for="item in channels" :key="item.key" shadow="hover">
        <div class="channel">
          <div class="channel__head">
            <span class="channel__name">{{ item.name }}</span>
            <el-switch v-model="item.enabled" @change="onSwitch(item)" />
          </div>
          <p class="channel__target">{{ item.target }}</p>
          <div class="channel__meta">
            <span>累计推送 {{ item.sent }} 条</span>
            <span>最近 {{ item.lastSent }}</span>
          </div>
          <div class="channel__foot">
            <el-tag size="small" :type="item.enabled ? 'success' : 'info'" effect="plain">
              {{ item.enabled ? '已启用' : '已停用' }}
            </el-tag>
            <el-button link type="primary" :disabled="!item.enabled" :loading="testing === item.key" @click="test(item)">
              测试发送
            </el-button>
          </div>
        </div>
      </el-card>
    </div>

    <div class="toolbar" style="margin-top: 20px">
      <span class="sub-title" style="margin: 0">推送记录</span>
      <el-select v-model="channelFilter" placeholder="全部渠道" clearable style="width: 170px">
        <el-option v-for="name in channelNames" :key="name" :label="name" :value="name" />
      </el-select>
      <el-button :loading="recordLoading" @click="loadRecords">刷新记录</el-button>
    </div>

    <el-table v-loading="recordLoading" :data="filteredRecords" border stripe size="small">
      <el-table-column prop="time" label="推送时间" width="180" />
      <el-table-column prop="alarmNo" label="告警编号" width="170" />
      <el-table-column label="等级" width="100">
        <template #default="{ row }">
          <el-tag :type="row.level === '紧急' || row.level === '严重' ? 'danger' : 'warning'" size="small" effect="plain">
            {{ row.level }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="channel" label="推送渠道" width="120" />
      <el-table-column prop="receiver" label="接收方" width="160" />
      <el-table-column prop="content" label="告警内容" min-width="240" />
      <el-table-column label="结果" width="160">
        <template #default="{ row }">
          <el-tag :type="row.result === '成功' ? 'success' : 'danger'" size="small" effect="plain">{{ row.result }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="cost" label="耗时" width="90" align="right" />
    </el-table>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchPushChannels, fetchPushRecords, testSendChannel } from '../api/alert'

const channels = ref([])
const records = ref([])
const loading = ref(false)
const recordLoading = ref(false)
const testing = ref('')
const channelFilter = ref('')

const enabledCount = computed(() => channels.value.filter((item) => item.enabled).length)
const channelNames = computed(() => records.value.map((row) => row.channel).filter((name, index, list) => list.indexOf(name) === index))
const filteredRecords = computed(() => {
  if (!channelFilter.value) return records.value
  return records.value.filter((row) => row.channel === channelFilter.value)
})

async function load() {
  loading.value = true
  try {
    channels.value = await fetchPushChannels()
  } finally {
    loading.value = false
  }
}

async function loadRecords() {
  recordLoading.value = true
  try {
    records.value = await fetchPushRecords()
  } finally {
    recordLoading.value = false
  }
}

function onSwitch(item) {
  ElMessage.info(`${item.name} 渠道已${item.enabled ? '启用' : '停用'}`)
}

async function test(item) {
  testing.value = item.key
  try {
    const result = await testSendChannel(item)
    item.sent += 1
    item.lastSent = result.sentAt
    ElMessage.success(`${item.name} 测试消息发送成功，耗时 ${result.cost}`)
    await loadRecords()
  } finally {
    testing.value = ''
  }
}

onMounted(() => {
  load()
  loadRecords()
})
</script>

<style scoped>
.channel-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 12px;
}

.channel {
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-height: 132px;
}

.channel__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.channel__name {
  font-size: 14px;
  font-weight: 600;
}

.channel__target {
  margin: 0;
  font-size: 12px;
  color: #6b7280;
  min-height: 32px;
}

.channel__meta,
.channel__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  color: #9ca3af;
}

.sub-title {
  font-size: 14px;
  font-weight: 600;
}
</style>
