<template>
  <CrudPage
    title="仓库管理"
    api="/api/warehouse"
    :columns="columns"
    :fields="fields"
    :search-fields="searchFields"
  />
</template>

<script setup>
import CrudPage from '../../components/CrudPage.vue'

const whTypeOptions = [
  { label: '原料库', value: '原料库' },
  { label: '半成品库', value: '半成品库' },
  { label: '成品库', value: '成品库' },
  { label: '线边库', value: '线边库' }
]

const columns = [
  { prop: 'code', label: '仓库编码', width: 120 },
  { prop: 'name', label: '仓库名称', minWidth: 140 },
  { prop: 'whType', label: '仓库类型', width: 120 },
  { prop: 'location', label: '库位', minWidth: 160 },
  { prop: 'createTime', label: '创建时间', width: 170, type: 'datetime' }
]

const fields = [
  { prop: 'code', label: '仓库编码', required: true },
  { prop: 'name', label: '仓库名称', required: true },
  { prop: 'whType', label: '仓库类型', type: 'select', options: whTypeOptions },
  { prop: 'location', label: '库位' },
  { prop: 'remark', label: '备注', type: 'textarea' }
]

const searchFields = [{ prop: 'name', label: '仓库名称' }]
</script>
