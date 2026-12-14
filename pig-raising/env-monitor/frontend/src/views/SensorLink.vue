<template>
  <div class="page">
    <h3 class="page__title">传感器通信对接</h3>
    <p class="page__desc">维护温湿度、氨气、二氧化碳、光照等传感器的通信参数与在线状态。</p>

    <div class="toolbar">
      <el-button type="primary" @click="dialogVisible = true">新增接入</el-button>
      <el-button @click="load">刷新状态</el-button>
      <el-input v-model="keyword" placeholder="按编号或名称搜索" clearable style="width: 220px" />
    </div>

    <el-table v-loading="loading" :data="filteredRows" border stripe>
      <el-table-column prop="code" label="传感器编号" width="120" />
      <el-table-column prop="name" label="名称" min-width="180" />
      <el-table-column prop="type" label="采集指标" width="110" />
      <el-table-column prop="protocol" label="通信协议" width="120" />
      <el-table-column prop="address" label="通信地址" min-width="150" />
      <el-table-column label="在线状态" width="110">
        <template #default="{ row }">
          <el-tag :type="row.online ? 'success' : 'danger'" effect="plain">
            {{ row.online ? '在线' : '离线' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="lastTime" label="最后上报时间" width="170" />
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="reconnect(row)">重连</el-button>
          <el-button link type="warning" @click="toggle(row)">{{ row.online ? '停用' : '启用' }}</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" title="新增传感器接入" width="520px">
      <el-form :model="form" label-width="96px">
        <el-form-item label="传感器编号">
          <el-input v-model="form.code" placeholder="如 TH-003" />
        </el-form-item>
        <el-form-item label="名称">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="通信协议">
          <el-select v-model="form.protocol" style="width: 100%">
            <el-option label="Modbus-TCP" value="Modbus-TCP" />
            <el-option label="MQTT" value="MQTT" />
            <el-option label="HTTP" value="HTTP" />
          </el-select>
        </el-form-item>
        <el-form-item label="通信地址">
          <el-input v-model="form.address" placeholder="如 192.168.1.41:502" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">确定接入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchSensors } from '../api/env'

const rows = ref([])
const loading = ref(false)
const keyword = ref('')
const dialogVisible = ref(false)
const form = ref({ code: '', name: '', protocol: 'Modbus-TCP', address: '' })

const filteredRows = computed(() => {
  const key = keyword.value.trim()
  if (!key) return rows.value
  return rows.value.filter((row) => row.code.includes(key) || row.name.includes(key))
})

async function load() {
  loading.value = true
  try {
    rows.value = await fetchSensors()
  } finally {
    loading.value = false
  }
}

function reconnect(row) {
  row.online = true
  row.lastTime = new Date().toLocaleString('zh-CN', { hour12: false })
  ElMessage.success(`${row.code} 已重新建立通信`)
}

function toggle(row) {
  row.online = !row.online
  ElMessage.info(`${row.code} 已${row.online ? '启用' : '停用'}`)
}

function submit() {
  if (!form.value.code || !form.value.address) {
    ElMessage.warning('编号与通信地址不能为空')
    return
  }
  rows.value.unshift({
    id: Date.now(),
    code: form.value.code,
    name: form.value.name || form.value.code,
    protocol: form.value.protocol,
    address: form.value.address,
    type: '待配置',
    online: false,
    lastTime: '—'
  })
  dialogVisible.value = false
  form.value = { code: '', name: '', protocol: 'Modbus-TCP', address: '' }
  ElMessage.success('已新增，待传感器首次上报后转为在线')
}

onMounted(load)
</script>
