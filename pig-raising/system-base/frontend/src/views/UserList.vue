<template>
  <div class="page">
    <h3 class="page__title">人员权限管理</h3>
    <p class="page__desc">维护平台账号、所属角色与启用状态，支持重置登录密码。</p>

    <div class="toolbar">
      <el-button type="primary" @click="openCreate">新增用户</el-button>
      <el-button :loading="loading" @click="load">刷新</el-button>
      <el-input v-model="query.keyword" placeholder="按账号 / 姓名 / 手机号搜索" clearable style="width: 240px" />
      <el-select v-model="query.roleId" placeholder="全部角色" clearable style="width: 150px">
        <el-option v-for="role in roles" :key="role.id" :label="role.roleName" :value="role.id" />
      </el-select>
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 130px">
        <el-option label="启用" :value="1" />
        <el-option label="停用" :value="0" />
      </el-select>
      <el-button type="primary" plain @click="load">查询</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column prop="username" label="账号" width="130" />
      <el-table-column prop="realName" label="姓名" width="110" />
      <el-table-column prop="phone" label="手机号" width="140" />
      <el-table-column prop="roleName" label="所属角色" width="130" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="plain">
            {{ row.status === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="lastLoginTime" label="最近登录" width="180" />
      <el-table-column label="操作" width="230" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="warning" @click="toggle(row)">{{ row.status === 1 ? '停用' : '启用' }}</el-button>
          <el-button link type="danger" @click="resetPassword(row)">重置密码</el-button>
        </template>
      </el-table-column>
    </el-table>

    <p class="page__desc" style="margin: 12px 0 0">共 {{ rows.length }} 个账号，停用后该账号将无法登录平台。</p>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑用户' : '新增用户'" width="520px">
      <el-form :model="form" label-width="96px">
        <el-form-item label="账号">
          <el-input v-model="form.username" :disabled="!!form.id" placeholder="如 wangjianjun" />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="form.realName" placeholder="如 王建军" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="form.phone" maxlength="11" placeholder="11 位手机号" />
        </el-form-item>
        <el-form-item label="所属角色">
          <el-select v-model="form.roleId" style="width: 100%">
            <el-option
              v-for="role in roles"
              :key="role.id"
              :label="`${role.roleName}（${role.roleCode}）`"
              :value="role.id"
              :disabled="role.status !== 1"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :label="1">启用</el-radio>
            <el-radio :label="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createUser, fetchRoles, fetchUsers, resetUserPassword, updateUser, updateUserStatus } from '../api/system'

const rows = ref([])
const roles = ref([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const query = reactive({ keyword: '', roleId: '', status: '' })
const form = reactive({ id: null, username: '', realName: '', phone: '', roleId: '', status: 1 })

function emptyForm() {
  Object.assign(form, { id: null, username: '', realName: '', phone: '', roleId: '', status: 1 })
}

async function load() {
  loading.value = true
  try {
    rows.value = await fetchUsers(query)
  } finally {
    loading.value = false
  }
}

async function loadRoles() {
  roles.value = await fetchRoles()
}

function openCreate() {
  emptyForm()
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, { id: row.id, username: row.username, realName: row.realName, phone: row.phone, roleId: row.roleId, status: row.status })
  dialogVisible.value = true
}

async function submit() {
  if (!form.username || !form.realName || !form.phone || !form.roleId) {
    ElMessage.warning('账号、姓名、手机号与所属角色不能为空')
    return
  }
  if (!/^1\d{10}$/.test(form.phone)) {
    ElMessage.warning('手机号格式不正确')
    return
  }
  saving.value = true
  try {
    const payload = { username: form.username, realName: form.realName, phone: form.phone, roleId: form.roleId, status: form.status }
    if (form.id) {
      await updateUser(form.id, payload)
      ElMessage.success('用户信息已更新')
    } else {
      await createUser(payload)
      ElMessage.success('新增成功，初始密码 Pig@2026')
    }
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function toggle(row) {
  const next = row.status === 1 ? 0 : 1
  await updateUserStatus(row.id, next)
  ElMessage.info(`${row.username} 已${next === 1 ? '启用' : '停用'}`)
  await load()
}

async function resetPassword(row) {
  await ElMessageBox.confirm(`确认重置账号 ${row.username} 的登录密码？`, '重置密码', { type: 'warning' })
  const data = await resetUserPassword(row.id)
  ElMessage.success(`密码已重置为 ${data.password}，请通知本人首次登录后修改`)
}

onMounted(async () => {
  await loadRoles()
  await load()
})
</script>
