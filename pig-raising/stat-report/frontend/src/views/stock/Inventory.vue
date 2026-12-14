<template>
  <div>
    <div class="page-card">
      <h3 class="page-title">库存查询</h3>
      <div class="page-toolbar">
        <el-select v-model="query.materialId" placeholder="物料" clearable filterable style="width: 200px" @change="load">
          <el-option
            v-for="item in dictStore.materials"
            :key="item.id"
            :label="item.name + '（' + item.code + '）'"
            :value="item.id"
          />
        </el-select>
        <el-select v-model="query.warehouseId" placeholder="仓库" clearable style="width: 160px" @change="load">
          <el-option v-for="item in dictStore.warehouses" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="load">查询</el-button>
        <div style="flex: 1" />
        <el-button type="warning" :icon="Upload" @click="openIssue">生产领料</el-button>
        <el-button type="success" :icon="Download" @click="openReceive">物料入库</el-button>
      </div>

      <el-alert
        v-if="alerts.length"
        type="warning"
        :closable="false"
        style="margin-bottom: 12px"
        :title="`库存预警：${alerts.map((item) => item.materialName + '（缺 ' + item.gap + '）').join('、')}`"
      />

      <el-table :data="rows" border stripe v-loading="loading">
        <el-table-column prop="materialCode" label="物料编码" width="110" />
        <el-table-column prop="materialName" label="物料名称" min-width="140" />
        <el-table-column prop="spec" label="规格" width="120" />
        <el-table-column prop="warehouseName" label="仓库" width="130" />
        <el-table-column prop="qty" label="库存数量" width="110">
          <template #default="{ row }">
            <span :style="{ color: row.safetyStock > 0 && row.qty < row.safetyStock ? '#f5222d' : '#303133' }">
              {{ row.qty }} {{ row.unit || '' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="safetyStock" label="安全库存" width="110" />
        <el-table-column prop="updateTime" label="更新时间" width="170" />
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

    <el-dialog v-model="issueVisible" title="生产领料" width="520px">
      <el-form label-width="100px">
        <el-form-item label="生产工单">
          <el-select v-model="issueForm.workOrderId" filterable style="width: 100%">
            <el-option
              v-for="item in workOrders"
              :key="item.id"
              :value="item.id"
              :label="`${item.orderNo} · ${dictStore.name('material', item.materialId)}`"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="物料" required>
          <el-select v-model="issueForm.materialId" filterable style="width: 100%" @change="loadBatches">
            <el-option
              v-for="item in dictStore.materials"
              :key="item.id"
              :label="item.name + '（' + item.code + '）'"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="仓库" required>
          <el-select v-model="issueForm.warehouseId" style="width: 100%">
            <el-option v-for="item in dictStore.warehouses" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="批次号">
          <el-select v-model="issueForm.batchNo" clearable filterable allow-create style="width: 100%">
            <el-option v-for="item in batches" :key="item.batchNo" :label="item.batchNo + `（剩 ${item.remainQty}）`" :value="item.batchNo" />
          </el-select>
        </el-form-item>
        <el-form-item label="领料数量" required>
          <el-input-number v-model="issueForm.qty" :min="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="issueForm.remark" placeholder="生产领料" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="issueVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitIssue">确认领料</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="receiveVisible" title="物料入库" width="520px">
      <el-form label-width="100px">
        <el-form-item label="物料" required>
          <el-select v-model="receiveForm.materialId" filterable style="width: 100%">
            <el-option
              v-for="item in dictStore.materials"
              :key="item.id"
              :label="item.name + '（' + item.code + '）'"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="仓库" required>
          <el-select v-model="receiveForm.warehouseId" style="width: 100%">
            <el-option v-for="item in dictStore.warehouses" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="批次号">
          <el-input v-model="receiveForm.batchNo" placeholder="留空表示不按批次管理" />
        </el-form-item>
        <el-form-item label="入库数量" required>
          <el-input-number v-model="receiveForm.qty" :min="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="关联单号">
          <el-input v-model="receiveForm.refNo" placeholder="采购单号 / 工单号" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="receiveForm.remark" placeholder="采购入库 / 完工入库" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="receiveVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitReceive">确认入库</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Download, Search, Upload } from '@element-plus/icons-vue'
import { stockApi, workOrderApi } from '../../api'
import { useDictStore } from '../../store/dict'

const dictStore = useDictStore()
const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const alerts = ref([])
const query = reactive({ page: 1, size: 10, materialId: '', warehouseId: '' })

const workOrders = ref([])
const batches = ref([])
const issueVisible = ref(false)
const receiveVisible = ref(false)
const issueForm = reactive({ workOrderId: null, materialId: null, warehouseId: 1, batchNo: '', qty: 100, remark: '' })
const receiveForm = reactive({ materialId: null, warehouseId: 1, batchNo: '', qty: 100, refNo: '', remark: '' })

async function load () {
  loading.value = true
  try {
    const params = { page: query.page, size: query.size }
    if (query.materialId) params.materialId = query.materialId
    if (query.warehouseId) params.warehouseId = query.warehouseId
    const res = await stockApi.inventoryPage(params)
    rows.value = res.data.records || []
    total.value = res.data.total || 0
    const alertRes = await stockApi.alerts()
    alerts.value = alertRes.data || []
  } finally {
    loading.value = false
  }
}

async function openIssue () {
  const res = await workOrderApi.page({ page: 1, size: 100 })
  workOrders.value = (res.data.records || []).filter((item) => item.status !== 'CLOSED')
  issueForm.workOrderId = workOrders.value.length ? workOrders.value[0].id : null
  issueForm.materialId = null
  issueForm.warehouseId = 1
  issueForm.batchNo = ''
  issueForm.qty = 100
  issueForm.remark = ''
  batches.value = []
  issueVisible.value = true
}

async function loadBatches () {
  const res = await stockApi.batchList({ materialId: issueForm.materialId })
  batches.value = res.data || []
}

function openReceive () {
  receiveForm.materialId = null
  receiveForm.warehouseId = 1
  receiveForm.batchNo = ''
  receiveForm.qty = 100
  receiveForm.refNo = ''
  receiveForm.remark = ''
  receiveVisible.value = true
}

async function submitIssue () {
  if (!issueForm.materialId) {
    ElMessage.warning('请选择领料物料')
    return
  }
  saving.value = true
  try {
    await stockApi.issue({ ...issueForm })
    ElMessage.success('领料出库成功')
    issueVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function submitReceive () {
  if (!receiveForm.materialId) {
    ElMessage.warning('请选择入库物料')
    return
  }
  saving.value = true
  try {
    await stockApi.receive({ ...receiveForm })
    ElMessage.success('入库成功')
    receiveVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>
