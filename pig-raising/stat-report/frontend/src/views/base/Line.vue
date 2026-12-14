<template>
  <CrudPage
    title="产线管理"
    api="/api/line"
    :columns="columns"
    :fields="fields"
    :search-fields="searchFields"
    :defaults="{ status: 1 }"
  />
</template>

<script setup>
import { computed } from 'vue'
import CrudPage from '../../components/CrudPage.vue'
import { useDictStore } from '../../store/dict'

const dictStore = useDictStore()

const columns = [
  { prop: 'code', label: '产线编码', width: 120 },
  { prop: 'name', label: '产线名称', minWidth: 150 },
  {
    prop: 'workshopId',
    label: '所属车间',
    width: 140,
    formatter: (row) => dictStore.name('workshop', row.workshopId)
  },
  { prop: 'leader', label: '线长', width: 110 },
  { prop: 'status', label: '状态', width: 90, type: 'tag', dict: { 1: '启用', 0: '停用' } },
  { prop: 'createTime', label: '创建时间', width: 170, type: 'datetime' }
]

const fields = computed(() => [
  { prop: 'code', label: '产线编码', required: true },
  { prop: 'name', label: '产线名称', required: true },
  { prop: 'workshopId', label: '所属车间', type: 'select', options: dictStore.options('workshop'), required: true },
  { prop: 'leader', label: '线长' },
  {
    prop: 'status',
    label: '状态',
    type: 'select',
    options: [
      { label: '启用', value: 1 },
      { label: '停用', value: 0 }
    ]
  },
  { prop: 'remark', label: '备注', type: 'textarea' }
])

const searchFields = computed(() => [
  { prop: 'name', label: '产线名称' },
  { prop: 'workshopId', label: '所属车间', type: 'select', options: dictStore.options('workshop') }
])
</script>
