<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2 class="page-title">疫病异常上报</h2>
        <p class="page-desc">登记畜禽异常情况，跟踪待处理 / 已处置状态流转</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreate">上报疫病异常</el-button>
    </div>

    <div class="table-card">
      <div class="toolbar">
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
          <el-option label="待处理" value="PENDING" />
          <el-option label="已处置" value="HANDLED" />
        </el-select>
        <el-input
          v-model="query.keyword"
          placeholder="上报编号 / 批次 / 症状"
          clearable
          style="width: 250px"
          @keyup.enter="search"
        />
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="Refresh" @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" border stripe>
        <el-table-column prop="reportNo" label="上报编号" width="185" />
        <el-table-column prop="batchNo" label="批次" min-width="150">
          <template #default="{ row }">{{ row.batchNo || '-' }}</template>
        </el-table-column>
        <el-table-column label="分区" min-width="150">
          <template #default="{ row }">{{ zoneLabel(row.zoneId) }}</template>
        </el-table-column>
        <el-table-column prop="symptoms" label="症状" min-width="170" show-overflow-tooltip />
        <el-table-column prop="reportTime" label="上报时间" width="170" />
        <el-table-column prop="reporter" label="上报人" width="100" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'HANDLED' ? 'success' : 'warning'" effect="light">
              {{ row.status === 'HANDLED' ? '已处置' : '待处理' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">查看</el-button>
            <el-button link type="primary" :disabled="row.status === 'HANDLED'" @click="openHandle(row)">处置</el-button>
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

    <!-- 上报表单 -->
    <el-dialog v-model="dialogVisible" title="疫病异常上报" width="640px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="95px">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="批次号" prop="batchNo">
              <el-input v-model="form.batchNo" maxlength="50" placeholder="请输入批次号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="所属分区">
              <el-select v-model="form.zoneId" placeholder="请选择" clearable filterable style="width: 100%">
                <el-option v-for="z in zones" :key="z.id" :label="zoneLabel(z.id)" :value="z.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="上报时间">
              <el-date-picker v-model="form.reportTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="症状" prop="symptoms">
          <el-input v-model="form.symptoms" maxlength="255" placeholder="如 食欲下降、精神萎靡、体温升高" />
        </el-form-item>
        <el-form-item label="详细描述">
          <el-input v-model="form.description" type="textarea" :rows="3" maxlength="1000" />
        </el-form-item>
        <el-form-item label="现场照片">
          <el-upload
            list-type="picture-card"
            :limit="3"
            accept="image/*"
            :http-request="uploadPhoto"
            :on-remove="removePhoto"
          >
            <el-icon><Plus /></el-icon>
          </el-upload>
        </el-form-item>
        <el-form-item label="处理建议">
          <el-input v-model="form.suggestion" type="textarea" :rows="2" maxlength="500" />
        </el-form-item>
        <el-form-item label="上报人">
          <el-input v-model="form.reporter" maxlength="50" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">提交上报</el-button>
      </template>
    </el-dialog>

    <!-- 详情 -->
    <el-dialog v-model="detailVisible" title="上报详情" width="600px">
      <el-descriptions v-if="detail" :column="2" border>
        <el-descriptions-item label="上报编号" :span="2">{{ detail.reportNo }}</el-descriptions-item>
        <el-descriptions-item label="批次号" :span="2">{{ detail.batchNo || '-' }}</el-descriptions-item>
        <el-descriptions-item label="分区">{{ zoneLabel(detail.zoneId) }}</el-descriptions-item>
        <el-descriptions-item label="上报人">{{ detail.reporter || '-' }}</el-descriptions-item>
        <el-descriptions-item label="上报时间" :span="2">{{ detail.reportTime }}</el-descriptions-item>
        <el-descriptions-item label="症状" :span="2">{{ detail.symptoms }}</el-descriptions-item>
        <el-descriptions-item label="详细描述" :span="2">{{ detail.description || '-' }}</el-descriptions-item>
        <el-descriptions-item label="处理建议" :span="2">{{ detail.suggestion || '-' }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="detail.status === 'HANDLED' ? 'success' : 'warning'">
            {{ detail.status === 'HANDLED' ? '已处置' : '待处理' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="处置时间">{{ detail.handleTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="处置说明" :span="2">{{ detail.handleRemark || '-' }}</el-descriptions-item>
        <el-descriptions-item v-if="detailPhotos.length" label="现场照片" :span="2">
          <div class="photo-list">
            <el-image
              v-for="(url, idx) in detailPhotos"
              :key="idx"
              :src="url"
              :preview-src-list="detailPhotos"
              :initial-index="idx"
              fit="cover"
              class="photo"
            />
          </div>
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <!-- 处置 -->
    <el-dialog v-model="handleVisible" title="处置疫病上报" width="480px" destroy-on-close>
      <el-alert
        v-if="handleRow"
        :title="`${handleRow.reportNo} ｜ ${handleRow.symptoms}`"
        type="warning"
        :closable="false"
        style="margin-bottom: 14px"
      />
      <el-form label-width="80px">
        <el-form-item label="处置说明" required>
          <el-input v-model="handleRemark" type="textarea" :rows="4" maxlength="500" placeholder="请填写处置措施与结果" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handleVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitHandle">确认处置</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import {
  createDisease,
  getDisease,
  handleDisease,
  listBarn,
  listZone,
  pageDisease,
  uploadFile
} from '../../api'

const route = useRoute()
const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const zones = ref([])
const barns = ref([])

const query = reactive({ current: 1, size: 10, status: '', keyword: '' })

const dialogVisible = ref(false)
const formRef = ref()
const form = reactive({
  batchNo: '',
  zoneId: null,
  symptoms: '',
  reportTime: '',
  description: '',
  suggestion: '',
  reporter: '管理员'
})
const photoUrls = ref([])
const rules = {
  batchNo: [{ required: true, message: '请填写批次号', trigger: 'blur' }],
  symptoms: [{ required: true, message: '请填写症状', trigger: 'blur' }]
}

const detailVisible = ref(false)
const detail = ref(null)
const detailPhotos = computed(() => (detail.value?.photos ? detail.value.photos.split(',').filter(Boolean) : []))

const handleVisible = ref(false)
const handleRow = ref(null)
const handleRemark = ref('')

const zoneLabel = (zoneId) => {
  const zone = zones.value.find((z) => z.id === zoneId)
  if (!zone) return '-'
  const barn = barns.value.find((b) => b.id === zone.barnId)
  return barn ? `${barn.name}-${zone.zoneNo}` : zone.zoneNo
}

const load = async () => {
  loading.value = true
  try {
    const data = await pageDisease(query)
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
  query.status = ''
  query.keyword = ''
  search()
}

const openCreate = () => {
  Object.assign(form, {
    batchNo: '',
    zoneId: null,
    symptoms: '',
    reportTime: '',
    description: '',
    suggestion: '',
    reporter: '管理员'
  })
  photoUrls.value = []
  dialogVisible.value = true
}

const uploadPhoto = async (options) => {
  const formData = new FormData()
  formData.append('file', options.file)
  try {
    const res = await uploadFile(formData)
    photoUrls.value.push(res.url)
    options.onSuccess(res)
  } catch (e) {
    options.onError(e)
  }
}

const removePhoto = (file) => {
  const url = file.response?.url
  if (url) photoUrls.value = photoUrls.value.filter((u) => u !== url)
}

const submit = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      await createDisease({ ...form, photos: photoUrls.value.join(',') })
      ElMessage.success('上报成功')
      dialogVisible.value = false
      load()
    } finally {
      saving.value = false
    }
  })
}

const openDetail = async (row) => {
  detail.value = await getDisease(row.id)
  detailVisible.value = true
}

const openHandle = (row) => {
  handleRow.value = row
  handleRemark.value = ''
  handleVisible.value = true
}

const submitHandle = async () => {
  if (!handleRemark.value.trim()) {
    ElMessage.warning('请填写处置说明')
    return
  }
  saving.value = true
  try {
    await handleDisease(handleRow.value.id, { handleRemark: handleRemark.value })
    ElMessage.success('已处置')
    handleVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  const [zoneList, barnList] = await Promise.all([listZone(), listBarn()])
  zones.value = zoneList
  barns.value = barnList
  if (route.query.status) query.status = String(route.query.status)
  load()
})
</script>

<style scoped>
.photo-list {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.photo {
  width: 78px;
  height: 78px;
  border-radius: 6px;
  border: 1px solid #e5ece7;
}
</style>
