<template>
  <div class="page">
    <h3 class="page__title">系统基础配置</h3>
    <p class="page__desc">平台级键值参数，保存后对各子系统统一生效（演示版仅更新配置表记录）。</p>

    <el-card shadow="never" class="config-card">
      <el-form v-loading="loading" :model="form" label-width="140px" style="max-width: 620px">
        <el-form-item label="平台名称">
          <el-input v-model="form.platformName" maxlength="32" placeholder="显示在基座顶栏与浏览器标题" />
        </el-form-item>
        <el-form-item label="栏舍数量上限">
          <el-input-number v-model="form.barnLimit" :min="1" :max="200" />
          <span class="hint">超过上限后养殖业务子系统不允许新建栏舍</span>
        </el-form-item>
        <el-form-item label="数据保留天数">
          <el-input-number v-model="form.dataRetentionDays" :min="30" :max="3650" :step="30" />
          <span class="hint">环境采集与操作日志超期由定时任务清理</span>
        </el-form-item>
        <el-form-item label="告警短信开关">
          <el-switch v-model="form.alarmSmsEnabled" active-text="开启" inactive-text="关闭" />
          <span class="hint">关闭后告警仅推送站内消息</span>
        </el-form-item>
        <el-form-item label="系统主题">
          <el-radio-group v-model="form.systemTheme">
            <el-radio-button label="绿色" />
            <el-radio-button label="蓝色" />
            <el-radio-button label="深色" />
          </el-radio-group>
        </el-form-item>
        <el-form-item label="登录超时（分钟）">
          <el-input-number v-model="form.sessionTimeout" :min="5" :max="240" :step="5" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="saving" @click="save">保存配置</el-button>
          <el-button @click="load">恢复为已保存值</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <h3 class="page__title" style="margin-top: 20px">配置项说明</h3>
    <el-table :data="configs" border stripe size="small">
      <el-table-column prop="configKey" label="配置键" width="200" />
      <el-table-column prop="configName" label="配置名称" width="150" />
      <el-table-column prop="configValue" label="当前值" width="170" />
      <el-table-column prop="valueType" label="值类型" width="90" />
      <el-table-column prop="description" label="说明" min-width="260" show-overflow-tooltip />
      <el-table-column prop="updatedBy" label="最近修改人" width="110" />
      <el-table-column prop="updatedAt" label="最近修改时间" width="180" />
    </el-table>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchConfigs, saveConfigs } from '../api/system'

const configs = ref([])
const loading = ref(false)
const saving = ref(false)
const form = reactive({
  platformName: '',
  barnLimit: 24,
  dataRetentionDays: 180,
  alarmSmsEnabled: true,
  systemTheme: '绿色',
  sessionTimeout: 30
})

// 配置键与表单字段的对应关系，保存时按此组装键值
const FIELD_MAP = {
  platform_name: 'platformName',
  barn_limit: 'barnLimit',
  data_retention_days: 'dataRetentionDays',
  alarm_sms_enabled: 'alarmSmsEnabled',
  system_theme: 'systemTheme',
  session_timeout_minutes: 'sessionTimeout'
}

function valueOf(key, value) {
  if (key === 'alarm_sms_enabled') return value === 'true'
  if (key === 'platform_name' || key === 'system_theme') return value
  return Number(value)
}

function textOf(key, value) {
  if (key === 'alarm_sms_enabled') return String(value)
  return String(value)
}

async function load() {
  loading.value = true
  try {
    configs.value = await fetchConfigs()
    configs.value.forEach((item) => {
      const field = FIELD_MAP[item.configKey]
      if (field) form[field] = valueOf(item.configKey, item.configValue)
    })
  } finally {
    loading.value = false
  }
}

async function save() {
  if (!form.platformName.trim()) {
    ElMessage.warning('平台名称不能为空')
    return
  }
  saving.value = true
  try {
    const items = configs.value
      .filter((item) => FIELD_MAP[item.configKey])
      .map((item) => ({ id: item.id, configValue: textOf(item.configKey, form[FIELD_MAP[item.configKey]]) }))
    const data = await saveConfigs(items)
    ElMessage.success(`已保存 ${data.updated} 项配置（${data.savedAt}）`)
    await load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.config-card {
  border: 1px solid #e5e7eb;
}

.hint {
  margin-left: 12px;
  font-size: 12px;
  color: #9ca3af;
}
</style>
