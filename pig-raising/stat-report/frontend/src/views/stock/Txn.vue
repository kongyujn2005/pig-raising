<template>
  <div class="page-card">
    <h3 class="page-title">出入库流水</h3>
    <div class="page-toolbar">
      <el-select v-model="query.materialId" placeholder="物料" clearable filterable style="width: 200px" @change="search">
        <el-option
          v-for="item in dictStore.materials"
          :key="item.id"
          :label="item.name + '（' + item.code + '）'"
          :value="item.id"
        />
      </el-select>
      <el-select v-model="query.txnType" placeholder="类型" clearable style="width: 130px" @change="search">
        <el-option label="入库" value="IN" />
        <el-option label="出库" value="OUT" />
      </el-select>
      <el-input v-model="query.refNo" placeholder="关联单号（工单号）" clearable style="width: 200px" @keyup.enter="search" />
      <el-button type="primary" :icon="Search" @click="search">查询</el-button>
      <el-button :icon="Refresh" @click="reset">重置</el-button>
    </div>

    <el-table :data="rows" border stripe v-loading="loading">
      <el-table-column prop="txnNo" label="流水号" width="180" />
      <el-table-column label="物料" min-width="150">
        <template #default="{ row }">{{ dictStore.name('material', row.materialId) }}</template>
      </el-table-column>
      <el-table-column label="类型" width="90">
        <template #default="{ row }">
          <el-tag size="small" :type="row.txnType === 'IN' ? 'success' : 'warning'">
            {{ statusText(row.txnType) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="qty" label="数量" width="100" />
      <el-table-column prop="batchNo" label="批次号" width="170" />
      <el-table-column prop="refNo" label="关联单号" width="160" />
      <el-table-column label="仓库" width="120">
        <template #default="{ row }">{{ dictStore.name('warehouse', row.warehouseId) }}</template>
      </el-table-column>
      <el-table-column prop="operator" label="操作人" width="100" />
      <el-table-column prop="txnTime" label="发生时间" width="170" />
      <el-table-column prop="remark" label="备注" min-width="140" />
    </el-table>

    <el-pagination
      v-model:current-page="query.page"
      v-model:page-size="query.size"
      :total="total"
      :page-sizes="[10, 20, 50]"
      layout="total, sizes, prev, pager, next"
      style="margin-top: 14px; justify-content: flex-end"
      @size-change="load"
      @current-change="load"
    />
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Refresh, Search } from '@element-plus/icons-vue'
import { stockApi } from '../../api'
import { useDictStore } from '../../store/dict'
import { statusText } from '../../utils/format'

const dictStore = useDictStore()
const rows = ref([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ page: 1, size: 10, materialId: '', txnType: '', refNo: '' })

async function load () {
  loading.value = true
  try {
    const params = { page: query.page, size: query.size }
    if (query.materialId) params.materialId = query.materialId
    if (query.txnType) params.txnType = query.txnType
    if (query.refNo) params.refNo = query.refNo
    const res = await stockApi.txnPage(params)
    rows.value = res.data.records || []
    total.value = res.data.total || 0
  } finally {
    loading.value = false
  }
}

function search () {
  query.page = 1
  load()
}

function reset () {
  query.materialId = ''
  query.txnType = ''
  query.refNo = ''
  search()
}

onMounted(load)
</script>
