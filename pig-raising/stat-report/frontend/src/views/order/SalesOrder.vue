<template>
  <CrudPage
    ref="crudRef"
    title="销售订单"
    api="/api/sales-order"
    :columns="columns"
    :fields="fields"
    :search-fields="searchFields"
    :defaults="{ qty: 100, status: 'NEW' }"
  >
    <template #actions="{ row }">
      <el-button
        v-if="row.status !== 'DONE'"
        link
        type="warning"
        size="small"
        @click="toWorkOrder(row)"
      >
        生成工单
      </el-button>
    </template>
  </CrudPage>
</template>

<script setup>
import { computed, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRouter } from 'vue-router'
import CrudPage from '../../components/CrudPage.vue'
import { useDictStore } from '../../store/dict'
import { workOrderApi } from '../../api'
import { statusText, statusType } from '../../utils/format'

const dictStore = useDictStore()
const router = useRouter()
const crudRef = ref(null)

const statusOptions = [
  { label: '新建', value: 'NEW' },
  { label: '生产中', value: 'PRODUCING' },
  { label: '已完成', value: 'DONE' }
]

const columns = [
  { prop: 'orderNo', label: '订单号', width: 150 },
  {
    prop: 'customerId',
    label: '客户',
    minWidth: 170,
    formatter: (row) => dictStore.name('customer', row.customerId)
  },
  {
    prop: 'materialId',
    label: '产品',
    minWidth: 140,
    formatter: (row) => dictStore.name('material', row.materialId)
  },
  { prop: 'qty', label: '数量', width: 90 },
  { prop: 'deliveryDate', label: '交期', width: 120, type: 'date' },
  {
    prop: 'status',
    label: '状态',
    width: 100,
    type: 'tag',
    formatter: (row) => statusText(row.status)
  }
]

const fields = computed(() => [
  { prop: 'orderNo', label: '订单号', required: true },
  { prop: 'customerId', label: '客户', type: 'select', options: dictStore.options('customer'), required: true },
  {
    prop: 'materialId',
    label: '产品',
    type: 'select',
    options: dictStore.materials
      .filter((item) => item.matType === '成品')
      .map((item) => ({ label: item.name + '（' + item.code + '）', value: item.id })),
    required: true
  },
  { prop: 'qty', label: '数量', type: 'number', min: 1, required: true },
  { prop: 'deliveryDate', label: '交期', type: 'date' },
  { prop: 'status', label: '状态', type: 'select', options: statusOptions },
  { prop: 'remark', label: '备注', type: 'textarea' }
])

const searchFields = computed(() => [
  { prop: 'orderNo', label: '订单号' },
  { prop: 'status', label: '状态', type: 'select', options: statusOptions },
  { prop: 'customerId', label: '客户', type: 'select', options: dictStore.options('customer') }
])

async function toWorkOrder (row) {
  await ElMessageBox.confirm(`确定根据订单 ${row.orderNo} 生成生产工单吗？`, '生成工单', {
    type: 'info'
  }).catch(() => Promise.reject())
  const res = await workOrderApi.fromSalesOrder(row.id)
  ElMessage.success('已生成工单 ' + res.data.orderNo)
  crudRef.value.reload()
  router.push('/work/order')
}
void statusType
</script>
