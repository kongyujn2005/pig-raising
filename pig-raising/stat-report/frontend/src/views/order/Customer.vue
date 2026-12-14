<template>
  <CrudPage
    title="客户管理"
    api="/api/customer"
    :columns="columns"
    :fields="fields"
    :search-fields="searchFields"
  />
</template>

<script setup>
import CrudPage from '../../components/CrudPage.vue'

const columns = [
  { prop: 'code', label: '客户编码', width: 110 },
  { prop: 'name', label: '客户名称', minWidth: 180 },
  { prop: 'contact', label: '联系人', width: 110 },
  { prop: 'phone', label: '联系电话', width: 140 },
  { prop: 'address', label: '地址', minWidth: 200 },
  { prop: 'createTime', label: '创建时间', width: 170, type: 'datetime' }
]

const fields = [
  { prop: 'code', label: '客户编码', required: true },
  { prop: 'name', label: '客户名称', required: true },
  { prop: 'contact', label: '联系人' },
  { prop: 'phone', label: '联系电话' },
  { prop: 'address', label: '地址' },
  { prop: 'remark', label: '备注', type: 'textarea' }
]

const searchFields = [
  { prop: 'name', label: '客户名称' },
  { prop: 'contact', label: '联系人' }
]
</script>
