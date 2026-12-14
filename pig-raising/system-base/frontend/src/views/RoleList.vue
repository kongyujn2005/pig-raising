<template>
  <div class="page">
    <h3 class="page__title">角色定义管理</h3>
    <p class="page__desc">定义角色与菜单权限的组合，用户通过所属角色获得对应菜单的操作权限。</p>

    <div class="toolbar">
      <el-button type="primary" @click="openCreate">新增角色</el-button>
      <el-button :loading="loading" @click="load">刷新</el-button>
      <el-tag type="info" effect="plain">角色编码建议大写字母 + 下划线，如 FARM_MGR</el-tag>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column prop="roleCode" label="角色编码" width="140" />
      <el-table-column prop="roleName" label="角色名称" width="130" />
      <el-table-column prop="description" label="说明" min-width="280" show-overflow-tooltip />
      <el-table-column label="菜单权限数" width="120" align="center">
        <template #default="{ row }">
          <el-tag type="success" effect="plain">{{ row.menuCount }} 项</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="plain">
            {{ row.status === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" width="180" />
      <el-table-column label="操作" width="230" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="success" @click="openAuth(row)">查看授权菜单</el-button>
          <el-button link type="warning" @click="toggle(row)">{{ row.status === 1 ? '停用' : '启用' }}</el-button>
        </template>
      </el-table-column>
    </el-table>

    <p class="page__desc" style="margin: 12px 0 0">共 {{ rows.length }} 个角色，停用角色后其下账号将失去全部菜单权限。</p>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑角色' : '新增角色'" width="520px">
      <el-form :model="form" label-width="96px">
        <el-form-item label="角色编码">
          <el-input v-model="form.roleCode" :disabled="!!form.id" placeholder="如 FARM_MGR" />
        </el-form-item>
        <el-form-item label="角色名称">
          <el-input v-model="form.roleName" placeholder="如 养殖场长" />
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="描述该角色的职责与可用范围" />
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

    <el-dialog v-model="authVisible" title="查看授权菜单" width="560px">
      <el-descriptions :column="2" border size="small" style="margin-bottom: 12px">
        <el-descriptions-item label="角色">{{ authRole.roleName }}</el-descriptions-item>
        <el-descriptions-item label="角色编码">{{ authRole.roleCode }}</el-descriptions-item>
      </el-descriptions>
      <el-tree
        ref="treeRef"
        :data="menuTree"
        node-key="key"
        show-checkbox
        default-expand-all
        :props="{ label: 'label', children: 'children' }"
      />
      <template #footer>
        <el-button @click="authVisible = false">关闭</el-button>
        <el-button type="primary" :loading="saving" @click="saveAuth">保存授权</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { createRole, fetchMenuTree, fetchRoles, updateRole, updateRoleStatus } from '../api/system'

const rows = ref([])
const menuTree = ref([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const authVisible = ref(false)
const treeRef = ref(null)
const authRole = ref({})
const form = reactive({ id: null, roleCode: '', roleName: '', description: '', status: 1 })

function emptyForm() {
  Object.assign(form, { id: null, roleCode: '', roleName: '', description: '', status: 1 })
}

async function load() {
  loading.value = true
  try {
    rows.value = await fetchRoles()
  } finally {
    loading.value = false
  }
}

function openCreate() {
  emptyForm()
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, {
    id: row.id,
    roleCode: row.roleCode,
    roleName: row.roleName,
    description: row.description,
    status: row.status
  })
  dialogVisible.value = true
}

async function openAuth(row) {
  authRole.value = row
  authVisible.value = true
  await nextTick()
  const checked = row.menuKeys ? row.menuKeys.split(',') : []
  if (treeRef.value) treeRef.value.setCheckedKeys(checked)
}

async function submit() {
  if (!form.roleCode || !form.roleName) {
    ElMessage.warning('角色编码与角色名称不能为空')
    return
  }
  saving.value = true
  try {
    const payload = {
      roleCode: form.roleCode,
      roleName: form.roleName,
      description: form.description,
      status: form.status
    }
    if (form.id) {
      await updateRole(form.id, payload)
      ElMessage.success('角色信息已更新')
    } else {
      await createRole({ ...payload, menuKeys: '' })
      ElMessage.success('角色已新增，请继续分配菜单权限')
    }
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function saveAuth() {
  const keys = treeRef.value ? treeRef.value.getCheckedKeys(true) : []
  saving.value = true
  try {
    // 后端 PUT /roles/{id} 要求带上角色编码与名称，这里连同授权一起提交
    await updateRole(authRole.value.id, {
      roleCode: authRole.value.roleCode,
      roleName: authRole.value.roleName,
      description: authRole.value.description,
      menuKeys: keys.join(',')
    })
    ElMessage.success(`已为 ${authRole.value.roleName} 授权 ${keys.length} 项菜单权限`)
    authVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function toggle(row) {
  const next = row.status === 1 ? 0 : 1
  await updateRoleStatus(row.id, next)
  ElMessage.info(`${row.roleName} 已${next === 1 ? '启用' : '停用'}`)
  await load()
}

onMounted(async () => {
  menuTree.value = await fetchMenuTree()
  await load()
})
</script>
