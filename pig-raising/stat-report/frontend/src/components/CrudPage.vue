<template>
  <div class="crud-page">
    <div class="page-card">
      <h3 class="page-title">{{ title }}</h3>

      <div class="page-toolbar">
        <template v-for="field in searchFields" :key="field.prop">
          <el-select
            v-if="field.type === 'select'"
            v-model="query[field.prop]"
            :placeholder="field.label"
            clearable
            style="width: 170px"
            @change="search"
          >
            <el-option
              v-for="opt in field.options || []"
              :key="opt.value"
              :label="opt.label"
              :value="opt.value"
            />
          </el-select>
          <el-input
            v-else
            v-model="query[field.prop]"
            :placeholder="field.label"
            clearable
            style="width: 190px"
            @keyup.enter="search"
          />
        </template>
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="Refresh" @click="reset">重置</el-button>
        <div style="flex: 1" />
        <slot name="toolbar" :reload="reload" />
        <el-button v-if="!hideCreate" type="primary" :icon="Plus" @click="openCreate">
          {{ createText }}
        </el-button>
      </div>

      <el-table v-loading="loading" :data="rows" border stripe size="default" style="width: 100%">
        <el-table-column
          v-for="col in columns"
          :key="col.prop"
          :prop="col.prop"
          :label="col.label"
          :width="col.width"
          :min-width="col.minWidth || 110"
          :align="col.align || 'left'"
          :fixed="col.fixed"
          show-overflow-tooltip
        >
          <template #default="{ row }">
            <slot :name="'col-' + col.prop" :row="row" :value="row[col.prop]">
              <el-tag v-if="col.type === 'tag'" :type="tagType(col, row[col.prop])" size="small">
                {{ tagText(col, row[col.prop]) }}
              </el-tag>
              <span v-else-if="col.type === 'progress'">
                <el-progress :percentage="Number(row[col.prop]) || 0" :stroke-width="12" />
              </span>
              <span v-else>{{ renderCell(col, row) }}</span>
            </slot>
          </template>
        </el-table-column>
        <el-table-column label="操作" :width="actionWidth" fixed="right" align="center">
          <template #default="{ row }">
            <slot name="actions" :row="row" :reload="reload" />
            <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" size="small" @click="removeRow(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        :total="total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        style="margin-top: 14px; justify-content: flex-end"
        @size-change="reload"
        @current-change="reload"
      />
    </div>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="620px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item
          v-for="field in fields"
          :key="field.prop"
          :label="field.label"
          :prop="field.prop"
        >
          <el-input
            v-if="!field.type || field.type === 'input'"
            v-model="form[field.prop]"
            :placeholder="'请输入' + field.label"
            clearable
          />
          <el-input
            v-else-if="field.type === 'password'"
            v-model="form[field.prop]"
            type="password"
            :placeholder="field.placeholder || '请输入' + field.label"
            show-password
          />
          <el-input-number
            v-else-if="field.type === 'number'"
            v-model="form[field.prop]"
            :min="field.min ?? 0"
            :max="field.max"
            :precision="field.precision"
            style="width: 100%"
          />
          <el-select
            v-else-if="field.type === 'select'"
            v-model="form[field.prop]"
            :placeholder="'请选择' + field.label"
            clearable
            filterable
            style="width: 100%"
          >
            <el-option
              v-for="opt in field.options || []"
              :key="opt.value"
              :label="opt.label"
              :value="opt.value"
            />
          </el-select>
          <el-date-picker
            v-else-if="field.type === 'date'"
            v-model="form[field.prop]"
            type="date"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
          <el-date-picker
            v-else-if="field.type === 'datetime'"
            v-model="form[field.prop]"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
          />
          <el-input
            v-else-if="field.type === 'textarea'"
            v-model="form[field.prop]"
            type="textarea"
            :rows="3"
            :placeholder="'请输入' + field.label"
          />
          <span v-else-if="field.type === 'text'" class="text-muted">{{ form[field.prop] }}</span>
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
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import http from '../api/http'
import { fmtDate, fmtDateTime, statusText, statusType } from '../utils/format'

const props = defineProps({
  title: { type: String, default: '数据管理' },
  api: { type: String, required: true },
  columns: { type: Array, default: () => [] },
  fields: { type: Array, default: () => [] },
  searchFields: { type: Array, default: () => [] },
  defaults: { type: Object, default: () => ({}) },
  hideCreate: { type: Boolean, default: false },
  createText: { type: String, default: '新增' },
  actionWidth: { type: [Number, String], default: 180 },
  beforeSubmit: { type: Function, default: null },
  deleteConfirmText: { type: String, default: '确定删除该记录吗？' }
})

const emit = defineEmits(['saved', 'row-click'])

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const editing = ref(false)
const formRef = ref(null)
const form = reactive({})
const query = reactive({ page: 1, size: 10 })

props.searchFields.forEach((field) => {
  query[field.prop] = ''
})

const dialogTitle = computed(() => (editing.value ? '编辑' : '新增') + props.title)
const rules = computed(() => {
  const result = {}
  props.fields.forEach((field) => {
    if (field.required) {
      result[field.prop] = [{ required: true, message: '请输入' + field.label, trigger: 'blur' }]
    }
  })
  return result
})

function cleanParams () {
  const params = { page: query.page, size: query.size }
  Object.keys(query).forEach((key) => {
    if (key === 'page' || key === 'size') return
    const value = query[key]
    if (value !== '' && value !== null && value !== undefined) {
      params[key] = value
    }
  })
  return params
}

async function reload () {
  loading.value = true
  try {
    const res = await http.get(`${props.api}/page`, { params: cleanParams() })
    rows.value = res.data.records || []
    total.value = res.data.total || 0
  } finally {
    loading.value = false
  }
}

function search () {
  query.page = 1
  reload()
}

function reset () {
  props.searchFields.forEach((field) => {
    query[field.prop] = ''
  })
  query.page = 1
  reload()
}

function renderCell (col, row) {
  const value = row[col.prop]
  if (value === null || value === undefined || value === '') return '-'
  if (col.dict) return col.dict[value] || value
  if (col.type === 'datetime') return fmtDateTime(value)
  if (col.type === 'date') return fmtDate(value)
  if (col.type === 'money') return Number(value).toFixed(2)
  if (col.formatter) return col.formatter(row)
  return value
}

function tagText (col, value) {
  if (col.dict) return col.dict[value] || value
  return statusText(value)
}

function tagType (col, value) {
  if (col.dict) return 'info'
  return statusType(value, col.device)
}

function resetForm () {
  Object.keys(form).forEach((key) => delete form[key])
  Object.assign(form, JSON.parse(JSON.stringify(props.defaults)))
  props.fields.forEach((field) => {
    if (!(field.prop in form)) {
      form[field.prop] = field.type === 'number' ? 0 : ''
    }
  })
}

function openCreate () {
  editing.value = false
  resetForm()
  dialogVisible.value = true
}

function openEdit (row) {
  editing.value = true
  resetForm()
  props.fields.forEach((field) => {
    if (row[field.prop] !== undefined) {
      form[field.prop] = row[field.prop]
    }
  })
  form.id = row.id
  dialogVisible.value = true
}

async function submit () {
  if (formRef.value) {
    const valid = await formRef.value.validate().catch(() => false)
    if (!valid) return
  }
  let payload = { ...form }
  if (props.beforeSubmit) {
    payload = props.beforeSubmit(payload, editing.value) || payload
  }
  saving.value = true
  try {
    if (editing.value) {
      await http.put(`${props.api}/update`, payload)
      ElMessage.success('修改成功')
    } else {
      await http.post(`${props.api}/save`, payload)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    emit('saved')
    reload()
  } finally {
    saving.value = false
  }
}

async function removeRow (row) {
  await ElMessageBox.confirm(props.deleteConfirmText, '提示', { type: 'warning' }).catch(() => Promise.reject())
  await http.delete(`${props.api}/${row.id}`)
  ElMessage.success('删除成功')
  reload()
}

onMounted(reload)

defineExpose({ reload, openCreate })
</script>
