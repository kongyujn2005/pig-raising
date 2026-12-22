<template>
  <div class="page">
    <div class="card">
      <div class="card-title">
        <span>多渠道告警推送</span>
        <span class="sub">启用的通道将在告警达到最低触发等级时同步推送</span>
      </div>
      <div class="channel-grid">
        <div v-for="channel in channels" :key="channel.id" class="channel-card" :class="{ disabled: channel.enabled === 0 }">
          <div class="channel-head">
            <div class="channel-icon" :class="channel.channelCode.toLowerCase()">
              <el-icon :size="20"><component :is="channelIcon(channel.channelCode)" /></el-icon>
            </div>
            <div class="channel-name">
              <div>{{ channel.channelName }}</div>
              <div class="muted">{{ channel.remark }}</div>
            </div>
            <el-switch :model-value="channel.enabled === 1" @change="(val) => toggleChannel(channel, val)" />
          </div>
          <div class="channel-receiver">
            <span class="receiver-label">接收方</span>
            <el-input v-model="channel.receiver" size="small" placeholder="接收人 / 手机号 / 邮箱 / Webhook 地址" />
          </div>
          <div class="channel-level">
            <span class="receiver-label">最低触发等级</span>
            <el-select v-model="channel.minLevel" size="small" style="flex: 1">
              <el-option v-for="(name, level) in levelNames" :key="level" :label="name" :value="Number(level)" />
            </el-select>
            <el-button size="small" text type="primary" @click="saveChannel(channel)">保存</el-button>
          </div>
          <div class="channel-foot">
            <span class="channel-code">{{ channel.channelCode }}</span>
            <span class="muted">{{ levelNames[channel.minLevel || 1] }}及以上 · {{ formatTime(channel.updateTime) }}</span>
          </div>
        </div>
      </div>
    </div>

    <div class="card">
      <div class="card-title">
        <span>推送日志</span>
        <span class="sub">每条告警按已启用通道生成推送记录</span>
      </div>
      <div class="filter-bar">
        <el-select v-model="logQuery.channel" placeholder="全部通道" clearable style="width: 150px" @change="loadLogs(1)">
          <el-option v-for="channel in channels" :key="channel.channelCode"
                     :label="channel.channelName" :value="channel.channelCode" />
        </el-select>
        <el-select v-model="logQuery.pushStatus" placeholder="全部状态" clearable style="width: 130px" @change="loadLogs(1)">
          <el-option label="成功" :value="1" />
          <el-option label="失败" :value="0" />
        </el-select>
        <el-input v-model="logQuery.keyword" placeholder="告警编号 / 接收方" clearable style="width: 220px"
                  @keyup.enter="loadLogs(1)" @clear="loadLogs(1)" />
        <el-button type="primary" plain @click="loadLogs(1)">查询</el-button>
      </div>
      <el-table :data="logs" v-loading="logLoading" size="small">
        <el-table-column prop="alarmNo" label="告警编号" width="185" />
        <el-table-column label="推送通道" width="130">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ row.channelName }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="receiver" label="接收方" width="180" show-overflow-tooltip />
        <el-table-column prop="content" label="推送内容" min-width="300" show-overflow-tooltip />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag size="small" :type="row.pushStatus === 1 ? 'success' : 'danger'">
              {{ row.pushStatus === 1 ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="推送时间" width="165">
          <template #default="{ row }">{{ formatTime(row.pushTime, true) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="80">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="resend(row)">重推</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="table-footer">
        <el-pagination background layout="total, prev, pager, next" :total="logTotal"
                       :page-size="logQuery.size" :current-page="logQuery.page" @current-change="loadLogs" />
      </div>
    </div>

    <div class="card">
      <div class="card-title">
        <span>运维人员</span>
        <span class="sub">工单分派与告警通知接收人员</span>
      </div>
      <el-table :data="staffList" size="default">
        <el-table-column prop="staffName" label="姓名" width="120" />
        <el-table-column prop="role" label="岗位" width="150" />
        <el-table-column prop="dept" label="部门" min-width="170" />
        <el-table-column prop="phone" label="手机号" width="150" />
        <el-table-column prop="email" label="邮箱" min-width="190" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '在岗' : '离岗' }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getChannels, getPushLogs, getStaff, resendPush, updateChannel } from '../api'
import { formatTime, levelNames } from '../utils/format'

const channels = ref([])
const staffList = ref([])
const logs = ref([])
const logTotal = ref(0)
const logLoading = ref(false)
const logQuery = reactive({ page: 1, size: 10, channel: '', pushStatus: null, keyword: '' })

const channelIcon = (code) => {
  const map = {
    SITE: 'Bell',
    SMS: 'Iphone',
    EMAIL: 'Message',
    WEBHOOK: 'ChatDotRound'
  }
  return map[code] || 'Bell'
}

const loadChannels = async () => {
  channels.value = (await getChannels()) || []
}

const toggleChannel = async (channel, value) => {
  try {
    await updateChannel(channel.id, { enabled: value ? 1 : 0 })
    channel.enabled = value ? 1 : 0
    ElMessage.success(value ? `${channel.channelName} 已启用` : `${channel.channelName} 已停用`)
  } catch (error) {
    channel.enabled = value ? 0 : 1
  }
}

const saveChannel = async (channel) => {
  await updateChannel(channel.id, { receiver: channel.receiver, minLevel: channel.minLevel })
  ElMessage.success('通道配置已更新')
  loadChannels()
}

const loadLogs = async (page) => {
  if (page) logQuery.page = page
  logLoading.value = true
  try {
    const data = await getPushLogs({ ...logQuery })
    logs.value = data.records || []
    logTotal.value = data.total || 0
  } finally {
    logLoading.value = false
  }
}

const resend = async (row) => {
  await resendPush(row.id)
  ElMessage.success('已重新推送')
  loadLogs()
}

onMounted(async () => {
  await loadChannels()
  staffList.value = (await getStaff()) || []
  await loadLogs(1)
})
</script>

<style scoped>
.channel-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 14px;
}

.channel-card {
  border: 1px solid #e8eef0;
  border-radius: 12px;
  padding: 16px;
  transition: all 0.2s;
}

.channel-card:hover {
  border-color: #bfe4d3;
  box-shadow: 0 6px 16px rgba(31, 56, 47, 0.06);
}

.channel-card.disabled {
  opacity: 0.62;
}

.channel-head {
  display: flex;
  align-items: center;
  gap: 12px;
}

.channel-icon {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  background: linear-gradient(135deg, #5aa9ef, #3f7fdb);
}

.channel-icon.sms {
  background: linear-gradient(135deg, #f3b264, #e08a1e);
}

.channel-icon.email {
  background: linear-gradient(135deg, #58c39a, #2f9e6e);
}

.channel-icon.webhook {
  background: linear-gradient(135deg, #8f7ce8, #6552c9);
}

.channel-name {
  flex: 1;
  font-size: 14px;
  font-weight: 600;
  color: #1f382f;
}

.channel-name .muted {
  font-weight: 400;
  margin-top: 2px;
}

.channel-receiver {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px dashed #eef2f4;
}

.channel-level {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 10px;
}

.receiver-label {
  font-size: 12px;
  color: #8a97a3;
  flex-shrink: 0;
}

.channel-foot {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 12px;
}

.channel-code {
  font-size: 11px;
  color: #2f9e6e;
  background: #eaf7f1;
  padding: 2px 8px;
  border-radius: 6px;
  letter-spacing: 0.5px;
}

@media (max-width: 1200px) {
  .channel-grid {
    grid-template-columns: 1fr;
  }
}
</style>
