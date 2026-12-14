<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">畜禽档案管理</h2>
        <p class="page-desc">维护畜禽个体 / 批次档案，支持批量导入、转栏、出栏、死亡登记与档案溯源</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增档案</el-button>
    </div>

    <div class="table-card">
      <div class="toolbar">
        <el-input v-model="query.earTag" placeholder="耳标" clearable style="width: 170px" @keyup.enter="search" />
        <el-input v-model="query.batchNo" placeholder="批次号" clearable style="width: 170px" @keyup.enter="search" />
        <el-select v-model="query.category" placeholder="全部品类" clearable style="width: 140px" @change="onQueryCategoryChange">
          <el-option v-for="c in categories" :key="c.code" :label="c.name" :value="c.code" />
        </el-select>
        <el-select v-model="query.variety" placeholder="全部品种" clearable filterable style="width: 140px">
          <el-option v-for="v in queryVarieties" :key="v" :label="v" :value="v" />
        </el-select>
        <el-select v-model="query.zoneId" placeholder="全部分区" clearable filterable style="width: 190px">
          <el-option v-for="z in zones" :key="z.id" :label="zoneLabel(z.id)" :value="z.id" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 130px">
          <el-option label="在栏" value="ACTIVE" />
          <el-option label="已出栏" value="EXIT" />
          <el-option label="死亡" value="DEATH" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="Refresh" @click="reset">重置</el-button>
        <span class="spacer"></span>
        <el-button :icon="Right" :disabled="!selection.length" @click="openTransfer(null)">批量转栏</el-button>
        <el-button :icon="Upload" @click="importVisible = true">批量导入</el-button>
        <el-button :icon="Download" @click="exportExcel">导出</el-button>
        <el-button link type="primary" @click="downloadTemplate">下载模板</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" border stripe @selection-change="onSelectionChange">
        <el-table-column type="selection" width="46" />
        <el-table-column prop="earTag" label="耳标" width="145" />
        <el-table-column prop="batchNo" label="批次号" width="145" />
        <el-table-column label="品类" width="100">
          <template #default="{ row }">{{ categoryName(row.category) }}</template>
        </el-table-column>
        <el-table-column prop="variety" label="品种" width="95" />
        <el-table-column prop="breed" label="品系" width="95" />
        <el-table-column prop="gender" label="性别" width="70" />
        <el-table-column label="日龄" width="80">
          <template #default="{ row }">
            <span v-if="ageDaysOf(row.entryTime) !== null">{{ ageDaysOf(row.entryTime) }} 天</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="entryTime" label="入栏时间" width="165" />
        <el-table-column prop="source" label="来源" width="110" show-overflow-tooltip />
        <el-table-column label="归属分区" min-width="150">
          <template #default="{ row }">{{ zoneLabel(row.zoneId) }}</template>
        </el-table-column>
        <el-table-column prop="weight" label="体重(kg)" width="95" />
        <el-table-column label="状态" width="95">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" effect="light">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <div class="row-actions">
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="primary" :disabled="row.status !== 'ACTIVE'" @click="openTransfer(row)">转栏</el-button>
              <el-dropdown @command="(cmd) => handleCommand(cmd, row)">
                <el-button link type="primary">更多<el-icon class="el-icon--right"><ArrowDown /></el-icon></el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="history">档案溯源</el-dropdown-item>
                    <el-dropdown-item command="exit" :disabled="row.status !== 'ACTIVE'">出栏登记</el-dropdown-item>
                    <el-dropdown-item command="death" :disabled="row.status !== 'ACTIVE'">死亡登记</el-dropdown-item>
                    <el-dropdown-item command="delete" divided>删除档案</el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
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

    <!-- 新增 / 编辑 -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑畜禽档案' : '新增畜禽档案'" width="640px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="95px">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="耳标" prop="earTag">
              <el-input v-model="form.earTag" maxlength="50" placeholder="个体耳标" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="批次号">
              <el-input v-model="form.batchNo" maxlength="50" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="品类" required>
              <el-select v-model="form.category" placeholder="请选择品类" style="width: 100%" @change="onFormCategoryChange">
                <el-option v-for="c in categories" :key="c.code" :label="c.name" :value="c.code" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="品种" required>
              <el-select v-model="form.variety" placeholder="请选择品种" filterable allow-create default-first-option style="width: 100%">
                <el-option v-for="v in formVarieties" :key="v" :label="v" :value="v" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="品系">
              <el-input v-model="form.breed" placeholder="细分品系，可选" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="性别">
              <el-radio-group v-model="form.gender">
                <el-radio value="公">公</el-radio>
                <el-radio value="母">母</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="出生日期">
              <el-date-picker v-model="form.birthDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="入栏时间">
              <el-date-picker
                v-model="form.entryTime"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="来源">
              <el-input v-model="form.source" maxlength="100" placeholder="如 基地自繁 / 外购" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="归属分区">
              <el-select v-model="form.zoneId" placeholder="请选择分区" clearable filterable style="width: 100%">
                <el-option v-for="z in zones" :key="z.id" :label="zoneLabel(z.id)" :value="z.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="体重(kg)">
              <el-input-number v-model="form.weight" :min="0" :max="2000" :precision="2" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="基础信息">
          <el-input v-model="form.remark" type="textarea" :rows="3" maxlength="500" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <!-- 转栏 -->
    <el-dialog v-model="transferVisible" title="转栏登记" width="480px" destroy-on-close>
      <el-alert
        :title="`已选择 ${transferIds.length} 只畜禽`"
        type="info"
        :closable="false"
        style="margin-bottom: 16px"
      />
      <el-form :model="transferForm" label-width="90px">
        <el-form-item label="目标分区" required>
          <el-select v-model="transferForm.targetZoneId" placeholder="请选择目标分区" filterable style="width: 100%">
            <el-option v-for="z in zones" :key="z.id" :label="zoneLabel(z.id)" :value="z.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="转栏原因">
          <el-input v-model="transferForm.reason" maxlength="255" placeholder="如 调整存栏密度" />
        </el-form-item>
        <el-form-item label="操作人">
          <el-input v-model="transferForm.operator" maxlength="50" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="transferVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitTransfer">确认转栏</el-button>
      </template>
    </el-dialog>

    <!-- 出栏 / 死亡 -->
    <el-dialog v-model="statusVisible" :title="statusType === 'EXIT' ? '出栏登记' : '死亡登记'" width="480px" destroy-on-close>
      <el-alert :title="`已选择 ${statusIds.length} 只畜禽`" type="warning" :closable="false" style="margin-bottom: 16px" />
      <el-form :model="statusForm" label-width="90px">
        <el-form-item label="原因">
          <el-input v-model="statusForm.reason" maxlength="255" :placeholder="statusType === 'EXIT' ? '如 达到出栏标准' : '如 疾病死亡'" />
        </el-form-item>
        <el-form-item label="操作人">
          <el-input v-model="statusForm.operator" maxlength="50" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="statusVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitStatus">确认登记</el-button>
      </template>
    </el-dialog>

    <!-- 档案溯源 -->
    <el-dialog v-model="historyVisible" title="档案溯源" width="560px">
      <div class="history-head" v-if="historyRow">
        耳标 <b>{{ historyRow.earTag }}</b> ｜ 品种 {{ historyRow.breed || '-' }} ｜ 当前分区 {{ zoneLabel(historyRow.zoneId) }}
      </div>
      <el-empty v-if="!historyList.length" description="暂无生命周期记录" />
      <el-timeline v-else style="padding-left: 6px">
        <el-timeline-item
          v-for="(item, idx) in historyList"
          :key="idx"
          :timestamp="item.time"
          :type="eventTypeColor(item.eventType)"
        >
          <div class="history-item">
            <el-tag size="small" :type="eventTypeColor(item.eventType)">{{ item.title }}</el-tag>
            <span class="muted" style="margin-left: 10px">{{ item.desc }}</span>
          </div>
          <div class="muted" style="font-size: 12px; margin-top: 4px">操作人：{{ item.operator || '-' }}</div>
        </el-timeline-item>
      </el-timeline>
    </el-dialog>

    <!-- 批量导入 -->
    <el-dialog v-model="importVisible" title="批量导入畜禽档案" width="560px" destroy-on-close>
      <el-alert
        type="info"
        :closable="false"
        title="请先下载模板，按模板格式填写后上传；分区编号需与系统内分区一致。"
        style="margin-bottom: 14px"
      />
      <el-upload
        drag
        :auto-upload="false"
        :limit="1"
        accept=".xlsx,.xls"
        :file-list="fileList"
        :on-change="onFileChange"
        :on-remove="() => (fileList = [])"
      >
        <el-icon style="font-size: 42px; color: #2f9e5f"><UploadFilled /></el-icon>
        <div style="margin-top: 8px">将 Excel 文件拖到此处，或点击选择</div>
        <template #tip>
          <div class="el-upload__tip">仅支持 .xlsx / .xls 文件</div>
        </template>
      </el-upload>
      <div v-if="importResult" style="margin-top: 14px">
        <el-alert
          :title="`导入完成：成功 ${importResult.success} 条，失败 ${importResult.fail} 条`"
          :type="importResult.fail ? 'warning' : 'success'"
          :closable="false"
        />
        <ul v-if="importResult.errors && importResult.errors.length" class="import-errors">
          <li v-for="(e, i) in importResult.errors" :key="i">{{ e }}</li>
        </ul>
      </div>
      <template #footer>
        <el-button @click="importVisible = false">关闭</el-button>
        <el-button type="primary" :loading="saving" :disabled="!importFile" @click="submitImport">开始导入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowDown, Download, Plus, Refresh, Right, Search, Upload, UploadFilled } from '@element-plus/icons-vue'
import {
  createLivestock,
  deathLivestock,
  deleteLivestock,
  dictCategories,
  exitLivestock,
  importLivestock,
  listBarn,
  listZone,
  livestockHistory,
  pageLivestock,
  transferLivestock,
  updateLivestock
} from '../../api'

const route = useRoute()
const rows = ref([])
const total = ref(0)
const zones = ref([])
const barns = ref([])
const selection = ref([])
const loading = ref(false)
const saving = ref(false)

const query = reactive({ current: 1, size: 10, earTag: '', batchNo: '', zoneId: null, status: '', category: '', variety: '' })
const categories = ref([])
const categoryName = (code) => {
  const c = categories.value.find((x) => x.code === code)
  return c ? c.name : code || '-'
}
const varietiesOf = (code) => (categories.value.find((x) => x.code === code)?.varieties) || []
const queryVarieties = computed(() => varietiesOf(query.category))
const formVarieties = computed(() => varietiesOf(form.category))
const onQueryCategoryChange = () => {
  query.variety = ''
  search()
}
const onFormCategoryChange = () => {
  form.variety = ''
}

const dialogVisible = ref(false)
const formRef = ref()
const form = reactive({
  id: null,
  earTag: '',
  batchNo: '',
  category: 'LIVESTOCK',
  variety: '',
  breed: '',
  gender: '母',
  birthDate: '',
  entryTime: '',
  source: '',
  zoneId: null,
  weight: null,
  remark: ''
})
const rules = {
  earTag: [{ required: true, message: '请输入耳标', trigger: 'blur' }]
}

const transferVisible = ref(false)
const transferIds = ref([])
const transferForm = reactive({ targetZoneId: null, reason: '', operator: '管理员' })

const statusVisible = ref(false)
const statusType = ref('EXIT')
const statusIds = ref([])
const statusForm = reactive({ reason: '', operator: '管理员' })

const historyVisible = ref(false)
const historyRow = ref(null)
const historyList = ref([])

const importVisible = ref(false)
const importFile = ref(null)
const fileList = ref([])
const importResult = ref(null)

const statusText = (status) => ({ ACTIVE: '在栏', EXIT: '已出栏', DEATH: '死亡' }[status] || status)
const statusTagType = (status) => ({ ACTIVE: 'success', EXIT: 'warning', DEATH: 'danger' }[status] || 'info')
// 日龄：由入栏时间到当前系统时间计算，满 24 小时记 1 天（不足一天向下取整）
const ageDaysOf = (entryTime) => {
  if (!entryTime) return null
  const start = new Date(String(entryTime).replace(' ', 'T'))
  if (Number.isNaN(start.getTime())) return null
  const diff = Date.now() - start.getTime()
  if (diff < 0) return 0
  return Math.floor(diff / 86400000)
}
const eventTypeColor = (type) =>
  ({ ENTRY: 'success', TRANSFER: 'primary', EXIT: 'warning', DEATH: 'danger', DISEASE: 'danger' }[type] || 'info')

const zoneLabel = (zoneId) => {
  const zone = zones.value.find((z) => z.id === zoneId)
  if (!zone) return '-'
  const barn = barns.value.find((b) => b.id === zone.barnId)
  return barn ? `${barn.name}-${zone.zoneNo}` : zone.zoneNo
}

const loadDictionaries = async () => {
  const [zoneList, barnList, catList] = await Promise.all([listZone(), listBarn(), dictCategories()])
  zones.value = zoneList
  barns.value = barnList
  categories.value = catList
}

const load = async () => {
  loading.value = true
  try {
    const data = await pageLivestock(query)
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
  Object.assign(query, { current: 1, size: 10, earTag: '', batchNo: '', zoneId: null, status: '', category: '', variety: '' })
  load()
}

const onSelectionChange = (val) => {
  selection.value = val
}

const openCreate = () => {
  Object.assign(form, {
    id: null,
    earTag: '',
    batchNo: '',
    category: query.category || 'LIVESTOCK',
    variety: '',
    breed: '',
    gender: '母',
    birthDate: '',
    entryTime: '',
    source: '',
    zoneId: query.zoneId || null,
    weight: null,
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
        await updateLivestock({ ...form })
      } else {
        await createLivestock({ ...form })
      }
      ElMessage.success('保存成功')
      dialogVisible.value = false
      load()
    } finally {
      saving.value = false
    }
  })
}

const openTransfer = (row) => {
  transferIds.value = row ? [row.id] : selection.value.map((r) => r.id)
  if (!transferIds.value.length) {
    ElMessage.warning('请先选择畜禽')
    return
  }
  transferForm.targetZoneId = null
  transferForm.reason = ''
  transferForm.operator = '管理员'
  transferVisible.value = true
}

const submitTransfer = async () => {
  if (!transferForm.targetZoneId) {
    ElMessage.warning('请选择目标分区')
    return
  }
  saving.value = true
  try {
    const count = await transferLivestock({ ids: transferIds.value, ...transferForm })
    ElMessage.success(`已转栏 ${count} 只`)
    transferVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

const openStatus = (type, row) => {
  statusType.value = type
  statusIds.value = row ? [row.id] : selection.value.map((r) => r.id)
  if (!statusIds.value.length) {
    ElMessage.warning('请先选择畜禽')
    return
  }
  statusForm.reason = ''
  statusForm.operator = '管理员'
  statusVisible.value = true
}

const submitStatus = async () => {
  saving.value = true
  try {
    const payload = { ids: statusIds.value, ...statusForm }
    const count = statusType.value === 'EXIT' ? await exitLivestock(payload) : await deathLivestock(payload)
    ElMessage.success(`已登记 ${count} 只`)
    statusVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

const openHistory = async (row) => {
  historyRow.value = row
  historyList.value = await livestockHistory(row.id)
  historyVisible.value = true
}

const handleCommand = (cmd, row) => {
  if (cmd === 'history') openHistory(row)
  else if (cmd === 'exit') openStatus('EXIT', row)
  else if (cmd === 'death') openStatus('DEATH', row)
  else if (cmd === 'delete') remove(row)
}

const remove = async (row) => {
  try {
    await ElMessageBox.confirm(`确认删除耳标「${row.earTag}」的档案吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  await deleteLivestock(row.id)
  ElMessage.success('删除成功')
  load()
}

const exportExcel = () => {
  window.open('/api/livestock/export', '_blank')
}

const downloadTemplate = () => {
  window.open('/api/livestock/template', '_blank')
}

const onFileChange = (file) => {
  importFile.value = file.raw
  fileList.value = [file]
  importResult.value = null
}

const submitImport = async () => {
  if (!importFile.value) return
  saving.value = true
  try {
    importResult.value = await importLivestock(importFile.value)
    if (importResult.value.success > 0) load()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  await loadDictionaries()
  if (route.query.category) query.category = String(route.query.category)
  load()
})
</script>

<style scoped>
.row-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  white-space: nowrap;
}

.row-actions :deep(.el-button) {
  margin-left: 0;
  padding: 0;
}

.history-head {
  background: #f5f9f6;
  border: 1px solid #e3ede6;
  border-radius: 8px;
  padding: 10px 12px;
  margin-bottom: 16px;
  font-size: 13px;
  color: #4d5f53;
}

.history-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
}

.import-errors {
  margin: 10px 0 0;
  padding-left: 18px;
  color: #c45656;
  font-size: 12px;
  max-height: 140px;
  overflow-y: auto;
}
</style>
