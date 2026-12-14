<template>
  <div>
    <div class="page-card">
      <h3 class="page-title">质量检验</h3>
      <div class="page-toolbar">
        <el-input v-model="query.inspectNo" placeholder="检验单号" clearable style="width: 180px" @keyup.enter="search" />
        <el-select v-model="query.result" placeholder="检验结论" clearable style="width: 140px" @change="search">
          <el-option label="合格" value="PASS" />
          <el-option label="不合格" value="FAIL" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="Refresh" @click="reset">重置</el-button>
        <div style="flex: 1" />
        <el-button type="primary" :icon="Plus" @click="openCreate">新增检验单</el-button>
      </div>

      <el-table :data="rows" border stripe v-loading="loading">
        <el-table-column prop="inspectNo" label="检验单号" width="160" />
        <el-table-column label="工单" width="150">
          <template #default="{ row }">{{ orderNo(row.workOrderId) }}</template>
        </el-table-column>
        <el-table-column label="产品" min-width="130">
          <template #default="{ row }">{{ dictStore.name('material', row.materialId) }}</template>
        </el-table-column>
        <el-table-column prop="batchNo" label="生产批次" width="160" />
        <el-table-column prop="inspectQty" label="检验数" width="90" />
        <el-table-column prop="qualifiedQty" label="合格数" width="90" />
        <el-table-column label="不良数" width="90">
          <template #default="{ row }">
            <span :style="{ color: row.defectQty > 0 ? '#f5222d' : '#303133' }">{{ row.defectQty }}</span>
          </template>
        </el-table-column>
        <el-table-column label="合格率" width="100">
          <template #default="{ row }">{{ passRate(row) }}%</template>
        </el-table-column>
        <el-table-column label="结论" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.result === 'PASS' ? 'success' : 'danger'">
              {{ statusText(row.result) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="inspector" label="检验员" width="100" />
        <el-table-column prop="inspectTime" label="检验时间" width="170" />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openDetail(row)">缺陷明细</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        style="margin-top: 14px; justify-content: flex-end"
        @size-change="load"
        @current-change="load"
      />
    </div>

    <el-dialog v-model="createVisible" title="新增检验单" width="720px">
      <el-form :model="form" label-width="110px">
        <el-form-item label="生产工单" required>
          <el-select v-model="form.workOrderId" filterable style="width: 100%" @change="onOrderChange">
            <el-option
              v-for="item in workOrders"
              :key="item.id"
              :value="item.id"
              :label="`${item.orderNo} · ${dictStore.name('material', item.materialId)}`"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="生产批次">
          <el-input v-model="form.batchNo" placeholder="例如 PRD-20261208-01" />
        </el-form-item>
        <el-form-item label="检验数量" required>
          <el-input-number v-model="form.inspectQty" :min="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="合格数量" required>
          <el-input-number v-model="form.qualifiedQty" :min="0" :max="form.inspectQty" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="缺陷记录">
          <div style="width: 100%">
            <el-table :data="form.defects" size="small" border>
              <el-table-column label="缺陷类型" min-width="130">
                <template #default="{ row }">
                  <el-select v-model="row.defectType" size="small" filterable allow-create style="width: 100%">
                    <el-option v-for="t in defectTypes" :key="t" :label="t" :value="t" />
                  </el-select>
                </template>
              </el-table-column>
              <el-table-column label="数量" width="120">
                <template #default="{ row }">
                  <el-input-number v-model="row.qty" :min="1" size="small" style="width: 100%" />
                </template>
              </el-table-column>
              <el-table-column label="描述" min-width="170">
                <template #default="{ row }">
                  <el-input v-model="row.description" size="small" />
                </template>
              </el-table-column>
              <el-table-column width="70" align="center">
                <template #default="{ $index }">
                  <el-button link type="danger" size="small" @click="form.defects.splice($index, 1)">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
            <el-button size="small" style="margin-top: 8px" @click="addDefect">+ 添加缺陷</el-button>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">提交检验</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="检验单详情" width="620px">
      <template v-if="detail">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="检验单号">{{ detail.inspection.inspectNo }}</el-descriptions-item>
          <el-descriptions-item label="结论">
            <el-tag size="small" :type="detail.inspection.result === 'PASS' ? 'success' : 'danger'">
              {{ statusText(detail.inspection.result) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="检验数量">{{ detail.inspection.inspectQty }}</el-descriptions-item>
          <el-descriptions-item label="合格数量">{{ detail.inspection.qualifiedQty }}</el-descriptions-item>
          <el-descriptions-item label="检验员">{{ detail.inspection.inspector }}</el-descriptions-item>
          <el-descriptions-item label="检验时间">{{ detail.inspection.inspectTime }}</el-descriptions-item>
        </el-descriptions>
        <h4 style="margin: 18px 0 8px">缺陷明细</h4>
        <el-table :data="detail.defects" border size="small">
          <el-table-column prop="defectType" label="缺陷类型" width="140" />
          <el-table-column prop="qty" label="数量" width="80" />
          <el-table-column prop="description" label="描述" min-width="220" />
        </el-table>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import { inspectionApi, workOrderApi } from '../../api'
import { useDictStore } from '../../store/dict'
import { statusText } from '../../utils/format'

const dictStore = useDictStore()
const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const query = reactive({ page: 1, size: 10, inspectNo: '', result: '' })

const createVisible = ref(false)
const workOrders = ref([])
const defectTypes = ['外观划伤', '尺寸超差', '焊接不良', '功能不良', '装配错漏', '包装破损']
const form = reactive({
  workOrderId: null,
  materialId: null,
  batchNo: '',
  inspectQty: 100,
  qualifiedQty: 100,
  remark: '',
  defects: []
})

const detailVisible = ref(false)
const detail = ref(null)
const orderMap = ref({})

async function load () {
  loading.value = true
  try {
    const params = { page: query.page, size: query.size }
    if (query.inspectNo) params.inspectNo = query.inspectNo
    if (query.result) params.result = query.result
    const res = await inspectionApi.page(params)
    rows.value = res.data.records || []
    total.value = res.data.total || 0
    const orderRes = await workOrderApi.page({ page: 1, size: 200 })
    const map = {}
    ;(orderRes.data.records || []).forEach((item) => {
      map[item.id] = item.orderNo
    })
    orderMap.value = map
  } finally {
    loading.value = false
  }
}

function orderNo (id) {
  return orderMap.value[id] || '-'
}

function passRate (row) {
  if (!row.inspectQty) return '0.0'
  return (((row.qualifiedQty || 0) / row.inspectQty) * 100).toFixed(1)
}

function search () {
  query.page = 1
  load()
}

function reset () {
  query.inspectNo = ''
  query.result = ''
  search()
}

async function openCreate () {
  const res = await workOrderApi.page({ page: 1, size: 200 })
  workOrders.value = res.data.records || []
  form.workOrderId = workOrders.value.length ? workOrders.value[0].id : null
  form.materialId = null
  form.batchNo = 'PRD-' + new Date().toISOString().slice(0, 10).replace(/-/g, '') + '-01'
  form.inspectQty = 100
  form.qualifiedQty = 100
  form.remark = ''
  form.defects = []
  onOrderChange(form.workOrderId)
  createVisible.value = true
}

function onOrderChange (id) {
  const order = workOrders.value.find((item) => item.id === id)
  form.materialId = order ? order.materialId : null
}

function addDefect () {
  form.defects.push({ defectType: '外观划伤', qty: 1, description: '' })
}

async function submit () {
  if (!form.workOrderId) {
    ElMessage.warning('请选择生产工单')
    return
  }
  if (form.qualifiedQty > form.inspectQty) {
    ElMessage.warning('合格数量不能大于检验数量')
    return
  }
  saving.value = true
  try {
    await inspectionApi.create({ ...form, defects: form.defects.filter((item) => item.qty > 0) })
    ElMessage.success('检验单已保存')
    createVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function openDetail (row) {
  const res = await inspectionApi.detail(row.id)
  detail.value = res.data
  detailVisible.value = true
}

onMounted(load)
</script>
