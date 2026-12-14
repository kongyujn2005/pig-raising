<template>
  <div class="login-page">
    <div class="login-left">
      <div class="brand">{{ APP.name }}</div>
      <div class="brand-en">{{ APP.enName }}</div>
      <div class="brand-slogan">{{ APP.slogan }}</div>
      <ul class="feature-list">
        <li v-for="item in APP.features" :key="item">{{ item }}</li>
      </ul>
      <div class="brand-tip">{{ APP.architecture }}</div>
      <div class="brand-version">{{ APP.version }}</div>
    </div>

    <div class="login-right">
      <el-card class="login-card" shadow="always">
        <div class="card-title">账号登录</div>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @keyup.enter="submit">
          <el-form-item label="账号" prop="username">
            <el-input v-model="form.username" placeholder="请输入账号" :prefix-icon="User" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入密码"
              show-password
              :prefix-icon="Lock"
            />
          </el-form-item>
          <el-button type="primary" :loading="loading" style="width: 100%" @click="submit">
            登 录
          </el-button>
        </el-form>
        <div class="account-tip">
          <div>演示账号（密码均为 123456）：</div>
          <div class="account-list">
            <el-tag v-for="item in accounts" :key="item.username" size="small" class="account-tag" @click="fill(item)">
              {{ item.username }} · {{ item.role }}
            </el-tag>
          </div>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { useUserStore } from '../store/user'
import { useDictStore } from '../store/dict'
import { APP } from '../config'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const dictStore = useDictStore()

const formRef = ref(null)
const loading = ref(false)
const form = reactive({ username: 'admin', password: '123456' })
const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}
const accounts = [
  { username: 'admin', role: '管理员' },
  { username: 'planner', role: '计划员' },
  { username: 'operator', role: '操作工' },
  { username: 'qc', role: '质检员' }
]

function fill (item) {
  form.username = item.username
  form.password = '123456'
}

async function submit () {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await userStore.login(form)
    await dictStore.loadAll(true)
    ElMessage.success('登录成功')
    const redirect = route.query.redirect
    router.push(typeof redirect === 'string' ? redirect : '/dashboard')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  display: flex;
  height: 100vh;
  background: linear-gradient(135deg, #10233f 0%, #17395f 45%, #0f5e8c 100%);
}

.login-left {
  flex: 1.2;
  color: #fff;
  padding: 80px 64px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.brand {
  font-size: 36px;
  font-weight: 700;
  letter-spacing: 2px;
}

.brand-en {
  margin-top: 8px;
  font-size: 14px;
  color: #9fc2e0;
  letter-spacing: 3px;
}

.brand-slogan {
  margin-top: 18px;
  font-size: 15px;
  color: #7fe3c9;
  letter-spacing: 1px;
}

.brand-version {
  margin-top: 6px;
  font-size: 12px;
  color: #6f93b4;
}

.feature-list {
  margin: 40px 0 0;
  padding-left: 18px;
  line-height: 2.2;
  color: #d6e6f5;
  font-size: 15px;
}

.brand-tip {
  margin-top: 48px;
  font-size: 13px;
  color: #7fa6c9;
}

.login-right {
  flex: 0.8;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.04);
}

.login-card {
  width: 380px;
  padding: 10px 6px;
  border-radius: 10px;
}

.card-title {
  font-size: 20px;
  font-weight: 600;
  margin-bottom: 22px;
  text-align: center;
}

.account-tip {
  margin-top: 18px;
  font-size: 12px;
  color: #909399;
}

.account-list {
  margin-top: 8px;
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.account-tag {
  cursor: pointer;
}
</style>
