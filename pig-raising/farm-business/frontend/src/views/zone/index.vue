<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">栏舍分区管理</h2>
        <p class="page-desc">一个栏舍可划分多个分区，当前存栏由畜禽档案自动统计</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增分区</el-button>
    </div>

    <div class="table-card">
      <div class="toolbar">
        <el-select v-model="query.barnId" placeholder="全部栏舍" clearable style="width: 180px">
          <el-option v-for="b in barns" :key="b.id" :label="`${b.barnNo} ${b.name}`" :value="b.id" />
        </el-select>
        <el-input
          v-model="query.keyword"
          placeholder="分区编号 / 位置"
          clearable
          style="width: 220px"
          @keyup.enter="search"
        />
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="Refresh" @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" border stripe>
        <el-table-column label="所属栏舍" min-width="150">
          <template #default="{ row }">{{ barnName(row.barnId) }}</template>
        </el-table-column>
        <el-table-column prop="zoneNo" label="分区编号" width="120" />
        <el-table-column prop="location" label="位置" min-width="120" />
        <el-table-column prop="zoneType" label="分区类型" width="110">
          <template #default="{ row }">
            <el-tag effect="plain">{{ row.zoneType || '-' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="capacity" label="容量" width="100" />
        <el-table-column prop="currentStock" label="当前存栏" width="100" />
        <el-table-column label="占用率" min-width="160">
          <template #default="{ row }">
            <el-progress
              :percentage="usage(row)"
              :stroke-width="10"
              :status="usage(row) >= 95 ? 'exception' : usage(row) >= 80 ? 'warning' : ''"
            />
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="query.current"
          v-model:page-size="query.size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @current-change="load"
          @size-change="load"
        />
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑分区' : '新增分区'" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="95px">
        <el-form-item label="所属栏舍" prop="barnId">
          <el-select v-model="form.barnId" placeholder="请选择栏舍" style="width: 100%">
            <el-option v-for="b in barns" :key="b.id" :label="`${b.barnNo} ${b.name}`" :value="b.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="分区编号" prop="zoneNo">
          <el-input v-model="form.zoneNo" maxlength="50" placeholder="如 Z-A01" />
        </el-form-item>
        <el-form-item label="位置">
          <el-input v-model="form.location" maxlength="100" placeholder="如 东侧" />
        </el-form-item>
        <el-form-item label="分区类型">
          <el-select v-model="form.zoneType" placeholder="请选择" style="width: 100%">
            <el-option v-for="t in zoneTypes" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item label="容量" prop="capacity">
          <el-input-number v-model="form.capacity" :min="0" :max="99999" style="width: 100%" />
        </el-form-item>
        <el-form-item v-if="form.id" label="当前存栏">
          <span>{{ form.currentStock || 0 }}（自动统计）</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import { createZone, deleteZone, listBarn, pageZone, updateZone } from '../../api'

const rows = ref([])
const total = ref(0)
const barns = ref([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const formRef = ref()

const zoneTypes = ['育肥区', '保育区', '产房', '隔离区', '后备区']

const query = reactive({ current: 1, size: 10, barnId: null, keyword: '' })

const form = reactive({
  id: null,
  barnId: null,
  zoneNo: '',
  location: '',
  zoneType: '',
  capacity: 0,
  currentStock: 0
})

const rules = {
  barnId: [{ required: true, message: '请选择所属栏舍', trigger: 'change' }],
  zoneNo: [{ required: true, message: '请输入分区编号', trigger: 'blur' }]
}

const barnName = (id) => {
  const barn = barns.value.find((b) => b.id === id)
  return barn ? `${barn.barnNo} ${barn.name}` : '-'
}

const usage = (row) => {
  if (!row.capacity) return 0
  return Math.min(100, Math.round(((row.currentStock || 0) / row.capacity) * 100))
}

const loadBarns = async () => {
  barns.value = await listBarn()
}

const load = async () => {
  loading.value = true
  try {
    const data = await pageZone(query)
    rows.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

const search = () => {
  query.current = 1
  load()
}

const reset = () => {
  query.barnId = null
  query.keyword = ''
  search()
}

const openCreate = () => {
  Object.assign(form, {
    id: null,
    barnId: query.barnId || null,
    zoneNo: '',
    location: '',
    zoneType: '育肥区',
    capacity: 0,
    currentStock: 0
  })
  dialogVisible.value = true
}

const openEdit = (row) => {
  Object.assign(form, row)
  dialogVisible.value = true
}

const submit = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      if (form.id) {
        await updateZone({ ...form })
      } else {
        await createZone({ ...form })
      }
      ElMessage.success('保存成功')
      dialogVisible.value = false
      load()
    } finally {
      saving.value = false
    }
  })
}

const remove = async (row) => {
  try {
    await ElMessageBox.confirm(`确认删除分区「${row.zoneNo}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  await deleteZone(row.id)
  ElMessage.success('删除成功')
  load()
}

onMounted(async () => {
  await loadBarns()
  load()
})
</script>
