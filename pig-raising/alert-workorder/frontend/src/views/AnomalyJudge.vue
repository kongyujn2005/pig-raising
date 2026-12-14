<template>
  <div class="page">
    <h3 class="page__title">异常预警判定</h3>
    <p class="page__desc">按判定规则校验各栏舍指标，连续越界超过设定时长即判定为异常并生成告警。</p>

    <div class="toolbar">
      <el-button type="primary" :loading="judging" @click="judge">立即执行判定</el-button>
      <el-button :loading="loading" @click="load">刷新规则</el-button>
      <el-tag type="info" effect="plain">已启用规则 {{ enabledCount }} 条</el-tag>
      <span v-if="judgedAt" class="page__desc" style="margin: 0">最近判定：{{ judgedAt }}，命中 {{ hits.length }} 条</span>
    </div>

    <el-table v-loading="loading" :data="rules" border stripe>
      <el-table-column prop="name" label="规则名称" min-width="160" />
      <el-table-column prop="metric" label="指标" width="110" />
      <el-table-column prop="condition" label="判定条件" width="140" />
      <el-table-column prop="duration" label="持续时长" width="120" />
      <el-table-column label="默认等级" width="110">
        <template #default="{ row }">
          <el-tag :type="levelType(row.level)" size="small" effect="plain">{{ row.level }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="hit" label="累计命中" width="110" align="right" />
      <el-table-column label="启用" width="100">
        <template #default="{ row }">
          <el-switch v-model="row.enabled" @change="onSwitch(row)" />
        </template>
      </el-table-column>
    </el-table>

    <template v-if="hits.length">
      <h4 class="sub-title">本次命中项（{{ hits.length }} 条，未启用规则不参与判定）</h4>
      <el-table :data="hits" border stripe size="small">
        <el-table-column prop="hitTime" label="判定时间" width="180" />
        <el-table-column prop="ruleName" label="命中规则" min-width="150" />
        <el-table-column prop="barn" label="栏舍" width="110" />
        <el-table-column prop="metric" label="指标" width="100" />
        <el-table-column prop="value" label="实测值" width="120" />
        <el-table-column prop="threshold" label="阈值条件" width="130" />
        <el-table-column prop="keep" label="持续时间" width="120" />
        <el-table-column label="告警等级" width="110">
          <template #default="{ row }">
            <el-tag :type="levelType(row.level)" size="small" effect="dark">{{ row.level }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="createOrder(row)">生成工单</el-button>
          </template>
        </el-table-column>
      </el-table>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchJudgeRules, runJudge } from '../api/alert'

const rules = ref([])
const hits = ref([])
const loading = ref(false)
const judging = ref(false)
const judgedAt = ref('')

const enabledCount = computed(() => rules.value.filter((item) => item.enabled).length)

function levelType(level) {
  if (level === '紧急' || level === '严重') return 'danger'
  if (level === '较重') return 'warning'
  return 'info'
}

async function load() {
  loading.value = true
  try {
    rules.value = await fetchJudgeRules()
  } finally {
    loading.value = false
  }
}

function onSwitch(row) {
  ElMessage.info(`${row.name} 已${row.enabled ? '启用' : '停用'}`)
}

async function judge() {
  if (!enabledCount.value) {
    ElMessage.warning('请先启用至少一条判定规则')
    return
  }
  judging.value = true
  try {
    const activeNames = rules.value.filter((item) => item.enabled).map((item) => item.name)
    const data = await runJudge()
    hits.value = data.filter((item) => activeNames.includes(item.ruleName))
    hits.value.forEach((hit) => {
      const rule = rules.value.find((item) => item.name === hit.ruleName)
      if (rule) rule.hit += 1
    })
    judgedAt.value = new Date().toLocaleTimeString('zh-CN', { hour12: false })
    ElMessage.success(`判定完成，命中 ${hits.value.length} 条异常`)
  } finally {
    judging.value = false
  }
}

function createOrder(row) {
  ElMessage.success(`已为「${row.ruleName}」命中项发起工单，可在预警工单创建中查看`)
}

onMounted(load)
</script>

<style scoped>
.sub-title {
  margin: 20px 0 10px;
  font-size: 14px;
  font-weight: 600;
}
</style>
