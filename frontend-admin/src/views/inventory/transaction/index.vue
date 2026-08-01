<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :model="queryForm" inline @submit.prevent="handleSearch">
        <el-form-item label="时间范围">
          <el-date-picker v-model="dateRange" type="daterange" range-separator="至"
                          start-placeholder="开始" end-placeholder="结束" value-format="YYYY-MM-DD" style="width: 240px" />
        </el-form-item>
        <el-form-item label="物料类型">
          <el-select v-model="queryForm.itemType" placeholder="全部" clearable style="width: 110px" @change="onItemTypeChange">
            <el-option label="原料" value="MATERIAL" />
            <el-option label="产品" value="PRODUCT" />
          </el-select>
        </el-form-item>
        <el-form-item label="物料">
          <el-select v-model="queryForm.itemId" placeholder="全部" clearable filterable style="width: 180px">
            <el-option v-for="item in materialOptions" :key="item.id"
                       :label="item.materialName || item.productName"
                       :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="仓库">
          <el-select v-model="queryForm.warehouseId" placeholder="全部" clearable style="width: 140px">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="操作人">
          <el-select v-model="queryForm.operatorId" placeholder="全部" clearable filterable style="width: 130px">
            <el-option v-for="u in users" :key="u.id" :label="u.realName || u.username" :value="u.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="异动类型">
          <el-select v-model="queryForm.transactionType" placeholder="全部" clearable style="width: 130px">
            <el-option label="原料入库" value="MATERIAL_IN" />
            <el-option label="产品出库" value="PRODUCT_OUT" />
            <el-option label="调整入库" value="INVENTORY_ADJUST_IN" />
            <el-option label="调整出库" value="INVENTORY_ADJUST_OUT" />
            <el-option label="盘点调整" value="INVENTORY_CHECK" />
          </el-select>
        </el-form-item>
        <el-form-item label="异常">
          <el-select v-model="queryForm.isAbnormal" placeholder="全部" clearable style="width: 100px">
            <el-option label="正常" :value="0" />
            <el-option label="异常" :value="1" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键字">
          <el-input v-model="queryForm.keyword" placeholder="批次号/单据号" clearable style="width: 150px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
          <el-button type="success" :icon="Download" @click="handleExport">导出Excel</el-button>
        </el-form-item>
      </el-form>
    </div>

    <el-row :gutter="16" class="stat-row mb-md">
      <el-col :xs="12" :sm="6">
        <div class="stat-card stat-card-primary">
          <div class="stat-value">{{ stats.totalCount || 0 }}</div>
          <div class="stat-label">异动总次数</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="stat-card stat-card-success">
          <div class="stat-value">{{ formatQuantity(stats.totalInQuantity) }}</div>
          <div class="stat-label">入库总量</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="stat-card stat-card-warning">
          <div class="stat-value">{{ formatQuantity(stats.totalOutQuantity) }}</div>
          <div class="stat-label">出库总量</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="stat-card stat-card-danger">
          <div class="stat-value">{{ stats.abnormalCount || 0 }}</div>
          <div class="stat-label">异常异动数</div>
        </div>
      </el-col>
    </el-row>

    <div class="card mb-md">
      <div class="card-header"><span class="card-title">库存变化趋势</span></div>
      <div ref="chartRef" style="height: 300px"></div>
    </div>

    <div class="card" style="padding: 0">
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="transactionTime" label="时间" width="160">
          <template #default="{ row }">{{ formatDateTime(row.transactionTime) }}</template>
        </el-table-column>
        <el-table-column prop="batchNo" label="批次号" width="130" />
        <el-table-column prop="itemType" label="类型" width="70">
          <template #default="{ row }">
            <el-tag :type="row.itemType === 'MATERIAL' ? 'primary' : 'success'" size="small">
              {{ row.itemType === 'MATERIAL' ? '原料' : '产品' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="itemName" label="物料名称" min-width="130" />
        <el-table-column prop="warehouseName" label="仓库" width="100" />
        <el-table-column prop="transactionType" label="异动类型" width="110">
          <template #default="{ row }">
            <el-tag :type="row.direction === 'IN' ? 'success' : 'warning'" size="small">
              {{ getTxnTypeName(row.transactionType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="direction" label="方向" width="60">
          <template #default="{ row }">
            <span :style="{ color: row.direction === 'IN' ? '#67c23a' : '#e6a23c', fontWeight: 'bold' }">
              {{ row.direction === 'IN' ? '+' : '-' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="quantity" label="数量" width="100" />
        <el-table-column label="变动前/后" width="150">
          <template #default="{ row }">
            {{ formatQuantity(row.beforeQuantity) }} → <b>{{ formatQuantity(row.afterQuantity) }}</b>
          </template>
        </el-table-column>
        <el-table-column prop="sourceNo" label="来源单号" width="140" />
        <el-table-column prop="operatorName" label="操作人" width="90" />
        <el-table-column prop="isAbnormal" label="状态" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.isAbnormal === 1" type="danger" size="small">{{ getAbnormalTypeName(row.abnormalType) }}</el-tag>
            <el-tag v-else type="success" size="small">正常</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
      </el-table>
      <div class="pagination-container">
        <el-pagination v-model:current-page="queryForm.current" v-model:page-size="queryForm.size"
                       :page-sizes="[10, 20, 50]" :total="total"
                       layout="total, sizes, prev, pager, next"
                       @size-change="fetchData" @current-change="fetchData" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { Search, Refresh, Download } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import { getInventoryTransactions, getTransactionStatistics, getDailyTrend, exportTransactions } from '@/api/batch'
import { getAllWarehouses } from '@/api/inventory'
import { getMaterials } from '@/api/material'
import { getProducts } from '@/api/product'
import { getUsers } from '@/api/system'
import { formatDateTime, formatQuantity, downloadFile } from '@/utils'
import { ElMessage } from 'element-plus'

const queryForm = reactive({
  current: 1, size: 10, itemType: '', itemId: null, warehouseId: null,
  operatorId: null, transactionType: '', direction: '', isAbnormal: null, keyword: ''
})
const dateRange = ref([])
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const warehouses = ref([])
const users = ref([])
const materialOptions = ref([])
const stats = ref({})
const chartRef = ref(null)
let chart = null

onMounted(async () => {
  const [w, u] = await Promise.all([getAllWarehouses(), getUsers({ current: 1, size: 1000 })])
  warehouses.value = w || []
  users.value = u?.records || u || []
  await loadMaterialOptions()
  fetchData()
  fetchStats()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  chart?.dispose()
})

const handleResize = () => chart?.resize()

const onItemTypeChange = async () => {
  queryForm.itemId = null
  await loadMaterialOptions()
  handleSearch()
}

const loadMaterialOptions = async () => {
  if (queryForm.itemType === 'MATERIAL') {
    const res = await getMaterials({ current: 1, size: 10000 })
    materialOptions.value = res?.records || []
  } else if (queryForm.itemType === 'PRODUCT') {
    const res = await getProducts({ current: 1, size: 10000 })
    materialOptions.value = res?.records || []
  } else {
    const [m, p] = await Promise.all([
      getMaterials({ current: 1, size: 10000 }),
      getProducts({ current: 1, size: 10000 })
    ])
    materialOptions.value = [...(m?.records || []), ...(p?.records || [])]
  }
}

const buildParams = () => {
  const params = { ...queryForm }
  if (dateRange.value?.length === 2) {
    params.startDate = dateRange.value[0]
    params.endDate = dateRange.value[1]
  }
  return params
}

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getInventoryTransactions(buildParams())
    tableData.value = res.records || []
    total.value = res.total || 0
  } finally { loading.value = false }
}

const fetchStats = async () => {
  const params = buildParams()
  delete params.current
  delete params.size
  const [s, trend] = await Promise.all([
    getTransactionStatistics(params),
    getDailyTrend(params)
  ])
  stats.value = s || {}
  initChart(trend || [])
}

const initChart = (data) => {
  if (!chartRef.value) return
  if (!chart) chart = echarts.init(chartRef.value)
  chart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['入库量', '出库量'] },
    grid: { left: 50, right: 20, top: 40, bottom: 30 },
    xAxis: { type: 'category', data: data.map(d => d.date) },
    yAxis: { type: 'value' },
    series: [
      { name: '入库量', type: 'line', smooth: true, data: data.map(d => d.inQuantity), itemStyle: { color: '#67c23a' }, areaStyle: { opacity: 0.2 } },
      { name: '出库量', type: 'line', smooth: true, data: data.map(d => d.outQuantity), itemStyle: { color: '#e6a23c' }, areaStyle: { opacity: 0.2 } }
    ]
  }, true)
}

const handleSearch = () => { queryForm.current = 1; fetchData(); fetchStats() }
const handleReset = () => {
  Object.assign(queryForm, { current: 1, size: 10, itemType: '', itemId: null, warehouseId: null, operatorId: null, transactionType: '', direction: '', isAbnormal: null, keyword: '' })
  dateRange.value = []
  loadMaterialOptions().then(handleSearch)
}

const getTxnTypeName = (t) => ({
  MATERIAL_IN: '原料入库', PRODUCT_OUT: '产品出库',
  INVENTORY_ADJUST_IN: '调整入库', INVENTORY_ADJUST_OUT: '调整出库',
  INVENTORY_CHECK: '盘点调整', BATCH_TRANSFER: '批次调拨'
}[t] || t)
const getAbnormalTypeName = (t) => ({
  REPEAT_OPERATION: '重复操作', LARGE_FLUCTUATION: '大幅波动',
  NEGATIVE_STOCK: '负库存', UNUSUAL_TIME: '非工作时间'
}[t] || '异常')

const handleExport = async () => {
  try {
    const params = buildParams()
    const blob = await exportTransactions(params)
    downloadFile(blob, `库存异动记录_${new Date().toISOString().slice(0,10)}.xlsx`)
    ElMessage.success('导出成功')
  } catch (e) {
    ElMessage.error('导出失败')
  }
}
</script>

<style scoped>
.stat-row .el-col { margin-bottom: 16px }
.stat-card {
  background: #fff; border-radius: 8px; padding: 20px; text-align: center;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
}
.stat-card-primary { border-top: 3px solid #409eff }
.stat-card-primary .stat-value { color: #409eff }
.stat-card-success { border-top: 3px solid #67c23a }
.stat-card-success .stat-value { color: #67c23a }
.stat-card-warning { border-top: 3px solid #e6a23c }
.stat-card-warning .stat-value { color: #e6a23c }
.stat-card-danger { border-top: 3px solid #f56c6c }
.stat-card-danger .stat-value { color: #f56c6c }
.stat-value { font-size: 24px; font-weight: bold; margin-bottom: 8px }
.stat-label { color: #909399; font-size: 13px }
</style>
