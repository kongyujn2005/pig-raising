<template>
  <div class="page">
    <h3 class="page__title">阈值模板管理</h3>
    <p class="page__desc">把一组阈值配置保存为模板，新栏舍可直接套用，避免重复录入。</p>

    <div class="toolbar">
      <el-button type="primary" @click="dialogVisible = true">新建模板</el-button>
      <el-button :loading="loading" @click="load">刷新</el-button>
    </div>

    <div class="card-grid" v-loading="loading">
      <el-card v-for="item in rows" :key="item.id" shadow="hover">
        <div class="tpl">
          <div class="tpl__head">
            <span class="tpl__name">{{ item.name }}</span>
            <el-tag size="small" effect="plain">{{ item.scope }}</el-tag>
          </div>
          <p class="tpl__remark">{{ item.remark }}</p>
          <div class="tpl__meta">
            <span>指标 {{ item.metrics }} 项</span>
            <span>已套用 {{ item.usedBy }} 个栏舍</span>
          </div>
          <div class="tpl__foot">
            <span class="tpl__time">{{ item.updatedAt }}</span>
            <el-button link type="primary" @click="apply(item)">套用到栏舍</el-button>
          </div>
        </div>
      </el-card>
    </div>

    <el-dialog v-model="dialogVisible" title="新建阈值模板" width="520px">
      <el-form :model="form" label-width="96px">
        <el-form-item label="模板名称">
          <el-input v-model="form.name" placeholder="如 育肥猪夏季模板" />
        </el-form-item>
        <el-form-item label="适用栏舍">
          <el-select v-model="form.scope" style="width: 100%">
            <el-option label="育肥舍" value="育肥舍" />
            <el-option label="保育舍" value="保育舍" />
            <el-option label="母猪舍" value="母猪舍" />
          </el-select>
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchTemplates } from '../api/env'

const rows = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const form = ref({ name: '', scope: '育肥舍', remark: '' })

async function load() {
  loading.value = true
  try {
    rows.value = await fetchTemplates()
  } finally {
    loading.value = false
  }
}

function apply(item) {
  item.usedBy += 1
  ElMessage.success(`模板「${item.name}」已套用，可在阈值参数配置中微调`)
}

function submit() {
  if (!form.value.name) {
    ElMessage.warning('模板名称不能为空')
    return
  }
  rows.value.unshift({
    id: Date.now(),
    name: form.value.name,
    scope: form.value.scope,
    metrics: 0,
    usedBy: 0,
    updatedAt: new Date().toLocaleString('zh-CN', { hour12: false }),
    remark: form.value.remark || '—'
  })
  dialogVisible.value = false
  form.value = { name: '', scope: '育肥舍', remark: '' }
  ElMessage.success('模板已创建')
}

onMounted(load)
</script>

<style scoped>
.tpl {
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-height: 132px;
}

.tpl__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.tpl__name {
  font-size: 14px;
  font-weight: 600;
}

.tpl__remark {
  margin: 0;
  font-size: 12px;
  color: #6b7280;
  min-height: 32px;
}

.tpl__meta,
.tpl__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  color: #9ca3af;
}
</style>
