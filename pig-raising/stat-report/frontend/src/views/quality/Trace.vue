<template>
  <div class="page-card">
    <h3 class="page-title">质量溯源（正向追溯工单 / 反向追溯批次）</h3>
    <el-tabs v-model="tab">
      <el-tab-pane label="按工单号追溯" name="order">
        <div class="page-toolbar">
          <el-select v-model="orderNo" filterable allow-create placeholder="选择或输入工单号" style="width: 280px">
            <el-option v-for="item in orderOptions" :key="item" :label="item" :value="item" />
          </el-select>
          <el-button type="primary" :icon="Search" @click="loadOrder">追溯</el-button>
        </div>

        <template v-if="orderData">
          <el-descriptions :column="4" border size="small">
            <el-descriptions-item label="工单号">{{ orderData.order.orderNo }}</el-descriptions-item>
            <el-descriptions-item label="产品">{{ orderData.order.materialName }}</el-descriptions-item>
            <el-descriptions-item label="报工/计划">
              {{ orderData.order.doneQty }} / {{ orderData.order.planQty }}
            </el-descriptions-item>
            <el-descriptions-item label="良品/不良">
              {{ orderData.order.goodQty }} / {{ orderData.order.badQty }}
            </el-descriptions-item>
          </el-descriptions>

          <h4 class="sub-title">① 领料批次（供应商 → 批次）</h4>
          <el-table :data="orderData.materialIssues" border size="small">
            <el-table-column prop="txnNo" label="流水号" width="170" />
            <el-table-column prop="materialName" label="物料" min-width="130" />
            <el-table-column prop="batchNo" label="批次号" width="160" />
            <el-table-column prop="qty" label="领用数量" width="100" />
            <el-table-column prop="supplier" label="供应商" width="150" />
            <el-table-column prop="operator" label="领料人" width="100" />
            <el-table-column prop="txnTime" label="领料时间" width="170" />
          </el-table>

          <h4 class="sub-title">② 工序执行路径</h4>
          <el-timeline style="margin-left: 6px">
            <el-timeline-item
              v-for="item in orderData.processes"
              :key="item.seqNo"
              :timestamp="`${item.planStart || ''} ~ ${item.planEnd || ''}`"
              :type="item.status === 'DONE' ? 'success' : item.status === 'RUNNING' ? 'primary' : 'info'"
            >
              <b>{{ item.seqNo }}. {{ item.processName }}</b>
              <span class="text-muted">
                　设备：{{ item.deviceName || '未派工' }}　操作工：{{ item.operator || '-' }}　
                完成 {{ item.doneQty }} / {{ item.planQty }}　{{ statusText(item.status) }}
              </span>
            </el-timeline-item>
          </el-timeline>

          <h4 class="sub-title">③ 检验与缺陷</h4>
          <el-empty v-if="!orderData.inspections.length" description="暂无检验记录" :image-size="80" />
          <div v-for="item in orderData.inspections" :key="item.inspection.id" style="margin-bottom: 14px">
            <el-descriptions :column="4" border size="small">
              <el-descriptions-item label="检验单">{{ item.inspection.inspectNo }}</el-descriptions-item>
              <el-descriptions-item label="批次">{{ item.inspection.batchNo }}</el-descriptions-item>
              <el-descriptions-item label="结论">
                <el-tag size="small" :type="item.inspection.result === 'PASS' ? 'success' : 'danger'">
                  {{ statusText(item.inspection.result) }}
                </el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="不良数">{{ item.inspection.defectQty }}</el-descriptions-item>
            </el-descriptions>
            <el-table v-if="item.defects.length" :data="item.defects" border size="small" style="margin-top: 6px">
              <el-table-column prop="defectType" label="缺陷类型" width="150" />
              <el-table-column prop="qty" label="数量" width="80" />
              <el-table-column prop="description" label="描述" min-width="220" />
            </el-table>
          </div>

          <h4 class="sub-title">④ 报工记录</h4>
          <el-table :data="orderData.reports" border size="small">
            <el-table-column prop="reportTime" label="报工时间" width="170" />
            <el-table-column prop="reportQty" label="报工数" width="90" />
            <el-table-column prop="goodQty" label="良品" width="80" />
            <el-table-column prop="badQty" label="不良" width="80" />
            <el-table-column prop="operator" label="报工人" width="100" />
          </el-table>
        </template>
      </el-tab-pane>

      <el-tab-pane label="按物料批次追溯" name="batch">
        <div class="page-toolbar">
          <el-select v-model="batchNo" filterable allow-create placeholder="选择或输入批次号" style="width: 280px">
            <el-option v-for="item in batchOptions" :key="item" :label="item" :value="item" />
          </el-select>
          <el-button type="primary" :icon="Search" @click="loadBatch">追溯</el-button>
        </div>

        <template v-if="batchData">
          <el-descriptions :column="4" border size="small">
            <el-descriptions-item label="批次号">{{ batchData.batch.batchNo }}</el-descriptions-item>
            <el-descriptions-item label="物料">{{ batchData.batch.materialName }}</el-descriptions-item>
            <el-descriptions-item label="供应商">{{ batchData.batch.supplier || '-' }}</el-descriptions-item>
            <el-descriptions-item label="剩余/入库">{{ batchData.batch.remainQty }} / {{ batchData.batch.inQty }}</el-descriptions-item>
          </el-descriptions>

          <h4 class="sub-title">批次流向</h4>
          <el-table :data="batchData.flows" border size="small">
            <el-table-column prop="txnNo" label="流水号" width="170" />
            <el-table-column label="类型" width="80">
              <template #default="{ row }">
                <el-tag size="small" :type="row.txnType === 'IN' ? 'success' : 'warning'">
                  {{ statusText(row.txnType) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="qty" label="数量" width="90" />
            <el-table-column prop="refNo" label="关联单号" width="160" />
            <el-table-column prop="operator" label="操作人" width="110" />
            <el-table-column prop="txnTime" label="时间" width="170" />
            <el-table-column label="去向工单状态" width="130">
              <template #default="{ row }">{{ row.orderStatus ? statusText(row.orderStatus) : '-' }}</template>
            </el-table-column>
            <el-table-column label="该工单检验单数" width="150">
              <template #default="{ row }">{{ row.inspections ? row.inspections.length : '-' }}</template>
            </el-table-column>
          </el-table>
        </template>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { crud, stockApi, traceApi, workOrderApi } from '../../api'
import { statusText } from '../../utils/format'

const tab = ref('order')
const orderNo = ref('')
const batchNo = ref('')
const orderOptions = ref([])
const batchOptions = ref([])
const orderData = ref(null)
const batchData = ref(null)

async function loadOptions () {
  const orderRes = await workOrderApi.page({ page: 1, size: 100 })
  const records = orderRes.data.records || []
  orderOptions.value = records.map((item) => item.orderNo)
  const batchRes = await stockApi.batchList({})
  batchOptions.value = (batchRes.data || []).map((item) => item.batchNo)
  // 默认选中一个正在生产的工单，便于直接展示完整链路
  const running = records.find((item) => item.status === 'RUNNING' || item.status === 'COMPLETED')
  if (running) {
    orderNo.value = running.orderNo
  }
}

async function loadOrder () {
  if (!orderNo.value) {
    ElMessage.warning('请选择工单号')
    return
  }
  const res = await traceApi.byOrder(orderNo.value)
  orderData.value = res.data
}

async function loadBatch () {
  if (!batchNo.value) {
    ElMessage.warning('请选择批次号')
    return
  }
  const res = await traceApi.byBatch(batchNo.value)
  batchData.value = res.data
}

onMounted(async () => {
  await loadOptions()
  if (orderNo.value) {
    await loadOrder()
  }
  if (batchOptions.value.length) {
    batchNo.value = batchOptions.value[0]
  }
})
void crud
</script>

<style scoped>
.sub-title {
  margin: 20px 0 10px;
  font-size: 14px;
  color: #303133;
  border-left: 3px solid #1f6feb;
  padding-left: 8px;
}
</style>
