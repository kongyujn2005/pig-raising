<template>
  <CrudPage
    title="车间管理"
    api="/api/workshop"
    :columns="columns"
    :fields="fields"
    :search-fields="searchFields"
    :defaults="{ status: 1 }"
  />
</template>

<script setup>
import CrudPage from '../../components/CrudPage.vue'

const columns = [
  { prop: 'code', label: '车间编码', width: 120 },
  { prop: 'name', label: '车间名称', minWidth: 150 },
  { prop: 'manager', label: '负责人', width: 110 },
  { prop: 'status', label: '状态', width: 90, type: 'tag', dict: { 1: '启用', 0: '停用' } },
  { prop: 'remark', label: '备注', minWidth: 180 },
  { prop: 'createTime', label: '创建时间', width: 170, type: 'datetime' }
]

const fields = [
  { prop: 'code', label: '车间编码', required: true },
  { prop: 'name', label: '车间名称', required: true },
  { prop: 'manager', label: '负责人' },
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
]

const searchFields = [{ prop: 'name', label: '车间名称' }]
</script>
