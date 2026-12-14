<template>
  <CrudPage
    title="工序管理"
    api="/api/process"
    :columns="columns"
    :fields="fields"
    :search-fields="searchFields"
    :defaults="{ stdHours: 0 }"
  />
</template>

<script setup>
import { computed } from 'vue'
import CrudPage from '../../components/CrudPage.vue'
import { useDictStore } from '../../store/dict'

const dictStore = useDictStore()

const columns = [
  { prop: 'code', label: '工序编码', width: 110 },
  { prop: 'name', label: '工序名称', minWidth: 140 },
  { prop: 'procType', label: '工序类型', width: 110 },
  { prop: 'stdHours', label: '标准工时(h)', width: 120 },
  {
    prop: 'workshopId',
    label: '所属车间',
    width: 130,
    formatter: (row) => dictStore.name('workshop', row.workshopId)
  },
  { prop: 'remark', label: '备注', minWidth: 160 }
]

const fields = computed(() => [
  { prop: 'code', label: '工序编码', required: true },
  { prop: 'name', label: '工序名称', required: true },
  { prop: 'procType', label: '工序类型' },
  { prop: 'stdHours', label: '标准工时(h)', type: 'number', precision: 2 },
  { prop: 'workshopId', label: '所属车间', type: 'select', options: dictStore.options('workshop') },
  { prop: 'remark', label: '备注', type: 'textarea' }
])

const searchFields = [{ prop: 'name', label: '工序名称' }]
</script>
