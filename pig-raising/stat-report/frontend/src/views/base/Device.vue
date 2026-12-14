<template>
  <CrudPage
    title="设备台账"
    api="/api/device"
    :columns="columns"
    :fields="fields"
    :search-fields="searchFields"
    :defaults="{ status: 'IDLE' }"
  />
</template>

<script setup>
import { computed } from 'vue'
import CrudPage from '../../components/CrudPage.vue'
import { useDictStore } from '../../store/dict'

const dictStore = useDictStore()
const statusOptions = [
  { label: '运行中', value: 'RUNNING' },
  { label: '待机', value: 'IDLE' },
  { label: '故障', value: 'FAULT' },
  { label: '离线', value: 'OFFLINE' }
]
const statusDict = { RUNNING: '运行中', IDLE: '待机', FAULT: '故障', OFFLINE: '离线' }

const columns = [
  { prop: 'code', label: '设备编码', width: 110 },
  { prop: 'name', label: '设备名称', minWidth: 150 },
  { prop: 'lineId', label: '所属产线', width: 130, formatter: (row) => dictStore.name('line', row.lineId) },
  { prop: 'devType', label: '设备类型', width: 110 },
  { prop: 'model', label: '规格型号', width: 120 },
  {
    prop: 'status',
    label: '状态',
    width: 100,
    type: 'tag',
    device: true,
    dict: statusDict
  },
  { prop: 'ip', label: '采集网关 IP', width: 140 },
  { prop: 'installDate', label: '投用日期', width: 120, type: 'date' }
]

const fields = computed(() => [
  { prop: 'code', label: '设备编码', required: true },
  { prop: 'name', label: '设备名称', required: true },
  { prop: 'lineId', label: '所属产线', type: 'select', options: dictStore.options('line') },
  { prop: 'devType', label: '设备类型' },
  { prop: 'model', label: '规格型号' },
  { prop: 'status', label: '状态', type: 'select', options: statusOptions },
  { prop: 'ip', label: '采集网关 IP' },
  { prop: 'installDate', label: '投用日期', type: 'date' },
  { prop: 'remark', label: '备注', type: 'textarea' }
])

const searchFields = computed(() => [
  { prop: 'name', label: '设备名称' },
  { prop: 'status', label: '状态', type: 'select', options: statusOptions },
  { prop: 'lineId', label: '所属产线', type: 'select', options: dictStore.options('line') }
])
</script>
