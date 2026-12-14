<template>
  <CrudPage
    title="物料管理"
    api="/api/material"
    :columns="columns"
    :fields="fields"
    :search-fields="searchFields"
    :defaults="{ matType: '半成品', safetyStock: 0 }"
  />
</template>

<script setup>
import CrudPage from '../../components/CrudPage.vue'

const typeOptions = [
  { label: '成品', value: '成品' },
  { label: '半成品', value: '半成品' },
  { label: '辅料', value: '辅料' }
]

const columns = [
  { prop: 'code', label: '物料编码', width: 110 },
  { prop: 'name', label: '物料名称', minWidth: 140 },
  { prop: 'spec', label: '规格', width: 120 },
  { prop: 'unit', label: '单位', width: 70 },
  { prop: 'matType', label: '类型', width: 90 },
  { prop: 'safetyStock', label: '安全库存', width: 100 },
  { prop: 'price', label: '单价(元)', width: 100, type: 'money' }
]

const fields = [
  { prop: 'code', label: '物料编码', required: true },
  { prop: 'name', label: '物料名称', required: true },
  { prop: 'spec', label: '规格' },
  { prop: 'unit', label: '单位' },
  { prop: 'matType', label: '物料类型', type: 'select', options: typeOptions },
  { prop: 'safetyStock', label: '安全库存', type: 'number' },
  { prop: 'price', label: '单价(元)', type: 'number', precision: 2 },
  { prop: 'remark', label: '备注', type: 'textarea' }
]

const searchFields = [
  { prop: 'name', label: '物料名称' },
  { prop: 'matType', label: '物料类型', type: 'select', options: typeOptions }
]
</script>
