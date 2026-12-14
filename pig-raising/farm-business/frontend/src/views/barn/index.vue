<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">养殖栏舍管理</h2>
        <p class="page-desc">维护栏舍基础信息，存在分区的栏舍不允许删除</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增栏舍</el-button>
    </div>

    <div class="table-card">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="栏舍编号 / 名称 / 负责人"
          clearable
          style="width: 240px"
          @keyup.enter="search"
        />
        <el-select v-model="query.category" placeholder="全部品类" clearable style="width: 140px">
          <el-option label="畜禽养殖" value="LIVESTOCK" />
          <el-option label="水产养殖" value="AQUATIC" />
          <el-option label="设施种植" value="GREENHOUSE" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
          <el-option label="启用" value="ENABLED" />
          <el-option label="隔离栏" value="ISOLATED" />
          <el-option label="停用" value="DISABLED" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="Refresh" @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" border stripe>
        <el-table-column prop="barnNo" label="栏舍编号" width="120" />
        <el-table-column prop="name" label="栏舍名称" min-width="140" />
        <el-table-column label="品类" width="110">
          <template #default="{ row }">{{ categoryMap[row.category] || row.category || '-' }}</template>
        </el-table-column>
        <el-table-column prop="address" label="地址" min-width="200" show-overflow-tooltip />
        <el-table-column prop="manager" label="负责人" width="110" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag
              :type="row.status === 'ENABLED' ? 'success' : row.status === 'ISOLATED' ? 'warning' : 'info'"
              effect="light"
            >
              {{ row.status === 'ENABLED' ? '启用' : row.status === 'ISOLATED' ? '隔离栏' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="150" show-overflow-tooltip />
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

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑栏舍' : '新增栏舍'" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="栏舍编号" prop="barnNo">
          <el-input v-model="form.barnNo" maxlength="50" placeholder="如 B001" />
        </el-form-item>
        <el-form-item label="栏舍名称" prop="name">
          <el-input v-model="form.name" maxlength="100" placeholder="如 一号育肥舍" />
        </el-form-item>
        <el-form-item label="品类">
          <el-select v-model="form.category" style="width: 100%">
            <el-option label="畜禽养殖" value="LIVESTOCK" />
            <el-option label="水产养殖" value="AQUATIC" />
            <el-option label="设施种植" value="GREENHOUSE" />
          </el-select>
        </el-form-item>
        <el-form-item label="地址">
          <el-input v-model="form.address" maxlength="255" />
        </el-form-item>
        <el-form-item label="负责人">
          <el-input v-model="form.manager" maxlength="50" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio value="ENABLED">启用</el-radio>
            <el-radio value="ISOLATED">隔离栏</el-radio>
            <el-radio value="DISABLED">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="3" maxlength="500" />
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
import { createBarn, deleteBarn, pageBarn, updateBarn } from '../../api'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const formRef = ref()

const categoryMap = { LIVESTOCK: '畜禽养殖', AQUATIC: '水产养殖', GREENHOUSE: '设施种植' }

const query = reactive({ current: 1, size: 10, keyword: '', status: '', category: '' })

const form = reactive({
  id: null,
  barnNo: '',
  name: '',
  category: 'LIVESTOCK',
  address: '',
  manager: '',
  status: 'ENABLED',
  remark: ''
})

const rules = {
  barnNo: [{ required: true, message: '请输入栏舍编号', trigger: 'blur' }],
  name: [{ required: true, message: '请输入栏舍名称', trigger: 'blur' }]
}

const load = async () => {
  loading.value = true
  try {
    const data = await pageBarn(query)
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
  query.keyword = ''
  query.status = ''
  query.category = ''
  search()
}

const openCreate = () => {
  Object.assign(form, {
    id: null,
    barnNo: '',
    name: '',
    category: 'LIVESTOCK',
    address: '',
    manager: '',
    status: 'ENABLED',
    remark: ''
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
        await updateBarn({ ...form })
      } else {
        await createBarn({ ...form })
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
    await ElMessageBox.confirm(`确认删除栏舍「${row.name}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  await deleteBarn(row.id)
  ElMessage.success('删除成功')
  load()
}

onMounted(load)
</script>
