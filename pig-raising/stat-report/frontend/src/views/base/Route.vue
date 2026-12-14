<template>
  <CrudPage
    title="工艺路线"
    api="/api/route"
    :columns="columns"
    :fields="fields"
    :search-fields="searchFields"
    :defaults="{ seqNo: 10, stdHours: 0 }"
  />
</template>

<script setup>
import { computed } from 'vue'
import CrudPage from '../../components/CrudPage.vue'
import { useDictStore } from '../../store/dict'

const dictStore = useDictStore()

const columns = [
  {
    prop: 'materialId',
    label: '产品',
    minWidth: 150,
    formatter: (row) => dictStore.name('material', row.materialId)
  },
  { prop: 'seqNo', label: '工序顺序', width: 110 },
  {
    prop: 'processId',
    label: '工序',
    minWidth: 130,
    formatter: (row) => dictStore.name('process', row.processId)
  },
  { prop: 'stdHours', label: '单件标准工时(h)', width: 140 },
  { prop: 'remark', label: '备注', minWidth: 160 }
]

const materialOptions = computed(() =>
  dictStore.materials
    .filter((item) => item.matType === '成品')
    .map((item) => ({ label: item.name + '（' + item.code + '）', value: item.id }))
)

const fields = computed(() => [
  { prop: 'materialId', label: '产品', type: 'select', options: materialOptions.value, required: true },
  { prop: 'seqNo', label: '工序顺序', type: 'number', required: true },
  { prop: 'processId', label: '工序', type: 'select', options: dictStore.options('process'), required: true },
  { prop: 'stdHours', label: '单件标准工时(h)', type: 'number', precision: 2 },
  { prop: 'remark', label: '备注', type: 'textarea' }
])

const searchFields = computed(() => [
  { prop: 'materialId', label: '产品', type: 'select', options: materialOptions.value }
])
</script>
