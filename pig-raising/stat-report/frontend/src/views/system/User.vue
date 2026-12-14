<template>
  <CrudPage
    title="用户管理"
    api="/api/user"
    :columns="columns"
    :fields="fields"
    :search-fields="searchFields"
    :defaults="{ role: 'OPERATOR', status: 1 }"
    :action-width="210"
  >
    <template #actions="{ row }">
      <el-button link type="warning" size="small" @click="resetPassword(row)">重置密码</el-button>
    </template>
  </CrudPage>
</template>

<script setup>
import { ElMessage, ElMessageBox } from 'element-plus'
import CrudPage from '../../components/CrudPage.vue'
import http from '../../api/http'

const roleDict = { ADMIN: '管理员', PLANNER: '计划员', OPERATOR: '操作工', QC: '质检员' }
const roleOptions = Object.entries(roleDict).map(([value, label]) => ({ value, label }))

const columns = [
  { prop: 'username', label: '登录账号', width: 130 },
  { prop: 'realName', label: '姓名', width: 120 },
  { prop: 'role', label: '角色', width: 110, type: 'tag', dict: roleDict },
  { prop: 'phone', label: '手机号', width: 150 },
  { prop: 'status', label: '状态', width: 100, type: 'tag', dict: { 1: '启用', 0: '停用' } },
  { prop: 'createTime', label: '创建时间', width: 170, type: 'datetime' }
]

const fields = [
  { prop: 'username', label: '登录账号', required: true },
  {
    prop: 'password',
    label: '密码',
    type: 'password',
    placeholder: '新增用户默认 123456；编辑时留空表示不修改'
  },
  { prop: 'realName', label: '姓名', required: true },
  { prop: 'role', label: '角色', type: 'select', options: roleOptions, required: true },
  { prop: 'phone', label: '手机号' },
  {
    prop: 'status',
    label: '状态',
    type: 'select',
    options: [
      { label: '启用', value: 1 },
      { label: '停用', value: 0 }
    ]
  }
]

const searchFields = [{ prop: 'realName', label: '姓名' }]

async function resetPassword (row) {
  await ElMessageBox.confirm(`确定将用户 ${row.username} 的密码重置为 123456 吗？`, '重置密码', {
    type: 'warning'
  }).catch(() => Promise.reject())
  await http.post(`/user/${row.id}/reset-password`)
  ElMessage.success('密码已重置为 123456')
}
</script>
