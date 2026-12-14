<template>
  <div class="page-card">
    <h3 class="page-title">物料批次</h3>
    <div class="page-toolbar">
      <el-select v-model="query.materialId" placeholder="物料" clearable filterable style="width: 200px" @change="search">
        <el-option
          v-for="item in dictStore.materials"
          :key="item.id"
          :label="item.name + '（' + item.code + '）'"
          :value="item.id"
        />
      </el-select>
      <el-input v-model="query.batchNo" placeholder="批次号" clearable style="width: 180px" @keyup.enter="search" />
      <el-button type="primary" :icon="Search" @click="search">查询</el-button>
      <el-button :icon="Refresh" @click="reset">重置</el-button>
    </div>

    <el-table :data="rows" border stripe v-loading="loading">
      <el-table-column prop="batchNo" label="批次号" width="170" />
      <el-table-column label="物料" min-width="160">
        <template #default="{ row }">{{ dictStore.name('material', row.materialId) }}</template>
      </el-table-column>
      <el-table-column prop="supplier" label="供应商" min-width="140" />
      <el-table-column prop="inQty" label="入库数量" width="110" />
      <el-table-column prop="remainQty" label="剩余数量" width="110">
        <template #default="{ row }">
          <span :style="{ color: row.remainQty > 0 ? '#00b96b' : '#909399' }">{{ row.remainQty }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="inDate" label="入库时间" width="170" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag size="small" :type="row.status === 'NORMAL' ? 'success' : 'warning'">
            {{ statusText(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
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
const query = reactive({ page: 1, size: 10, materialId: '', batchNo: '' })

async function load () {
  loading.value = true
  try {
    const params = { page: query.page, size: query.size }
    if (query.materialId) params.materialId = query.materialId
    const res = await stockApi.batchPage(params)
    let records = res.data.records || []
    if (query.batchNo) {
      records = records.filter((item) => item.batchNo.includes(query.batchNo))
    }
    rows.value = records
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
  query.batchNo = ''
  search()
}

onMounted(load)
</script>
