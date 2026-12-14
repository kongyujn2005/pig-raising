<template>
  <div class="page">
    <h3 class="page__title">预警工单创建</h3>
    <p class="page__desc">选择来源告警与栏舍填写问题描述，提交后生成待分派工单并进入分派流转。</p>

    <el-card shadow="never">
      <el-form :model="form" label-width="100px" style="max-width: 680px">
        <el-form-item label="来源告警">
          <el-select v-model="form.sourceAlarm" placeholder="请选择待处理告警" style="width: 100%" @change="onAlarmChange">
            <el-option v-for="item in sources" :key="item.alarmNo" :label="item.label" :value="item.alarmNo" />
          </el-select>
        </el-form-item>
        <el-form-item label="栏舍">
          <el-select v-model="form.barn" placeholder="请选择栏舍" style="width: 100%">
            <el-option v-for="name in barnOptions" :key="name" :label="name" :value="name" />
          </el-select>
        </el-form-item>
        <el-form-item label="问题描述">
          <el-input v-model="form.desc" type="textarea" :rows="3" placeholder="如 舍内氨气浓度超限，需加强通风并清理粪污" />
        </el-form-item>
        <el-form-item label="优先级">
          <el-radio-group v-model="form.priority">
            <el-radio-button value="低" />
            <el-radio-button value="中" />
            <el-radio-button value="高" />
            <el-radio-button value="紧急" />
          </el-radio-group>
        </el-form-item>
        <el-form-item label="期望完成时间">
          <el-date-picker
            v-model="form.expectTime"
            type="datetime"
            placeholder="请选择期望完成时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="submit">创建工单</el-button>
          <el-button @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <h4 class="sub-title">最近创建的工单</h4>
    <el-table v-loading="loading" :data="rows" border stripe size="small">
      <el-table-column prop="orderNo" label="工单号" width="170" />
      <el-table-column prop="sourceAlarm" label="来源告警" width="170" />
      <el-table-column prop="barn" label="栏舍" width="100" />
      <el-table-column prop="desc" label="问题描述" min-width="240" />
      <el-table-column label="优先级" width="100">
        <template #default="{ row }">
          <el-tag :type="priorityType(row.priority)" size="small" effect="plain">{{ row.priority }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="expectTime" label="期望完成时间" width="170" />
      <el-table-column label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small" effect="plain">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" width="170" />
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="view(row)">查看</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { createWorkorder, fetchAlarmSources, fetchRecentWorkorders } from '../api/alert'

const rows = ref([])
const sources = ref([])
const loading = ref(false)
const submitting = ref(false)
const barnOptions = ['1号栏舍', '2号栏舍', '3号栏舍', '4号栏舍']

const emptyForm = () => ({ sourceAlarm: '', barn: '', desc: '', priority: '中', expectTime: '' })
const form = ref(emptyForm())

function priorityType(value) {
  if (value === '紧急' || value === '高') return 'danger'
  if (value === '中') return 'warning'
  return 'info'
}

function statusType(value) {
  if (value === '已闭环') return 'success'
  if (value === '处理中') return 'warning'
  return 'info'
}

async function load() {
  loading.value = true
  try {
    rows.value = await fetchRecentWorkorders()
  } finally {
    loading.value = false
  }
}

async function loadSources() {
  sources.value = await fetchAlarmSources()
}

function onAlarmChange(alarmNo) {
  const target = sources.value.find((item) => item.alarmNo === alarmNo)
  if (!target) return
  form.value.barn = target.barn
  if (target.level === '紧急' || target.level === '严重') form.value.priority = '高'
}

async function submit() {
  if (!form.value.sourceAlarm || !form.value.barn) {
    ElMessage.warning('请先选择来源告警与栏舍')
    return
  }
  if (!form.value.desc.trim()) {
    ElMessage.warning('问题描述不能为空')
    return
  }
  submitting.value = true
  try {
    const order = await createWorkorder({
      sourceAlarm: form.value.sourceAlarm,
      barn: form.value.barn,
      desc: form.value.desc,
      priority: form.value.priority,
      expectTime: form.value.expectTime || '—'
    })
    rows.value.unshift(order)
    form.value = emptyForm()
    ElMessage.success(`工单已创建：${order.orderNo}，可在工单分派流转中分派`)
  } finally {
    submitting.value = false
  }
}

function reset() {
  form.value = emptyForm()
  ElMessage.info('表单已清空')
}

function view(row) {
  ElMessage.info(`${row.orderNo}：${row.desc}`)
}

onMounted(() => {
  load()
  loadSources()
})
</script>

<style scoped>
.sub-title {
  margin: 20px 0 10px;
  font-size: 14px;
  font-weight: 600;
}
</style>
