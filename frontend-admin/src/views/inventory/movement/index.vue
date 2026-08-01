<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :model="queryForm" inline @submit.prevent="handleSearch">
        <el-form-item label="时间范围">
          <el-date-picker v-model="dateRange" type="daterange" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" value-format="YYYY-MM-DD" style="width: 260px" />
        </el-form-item>
        <el-form-item label="物料类型">
          <el-select v-model="queryForm.itemType" placeholder="全部" clearable style="width: 110px">
            <el-option label="原料" value="MATERIAL" />
            <el-option label="产品" value="PRODUCT" />
          </el-select>
        </el-form-item>
        <el-form-item label="仓库">
          <el-select v-model="queryForm.warehouseId" placeholder="全部" clearable filterable style="width: 150px">
            <el-option v-for="w in warehouses" :key="w.id" :label="w.warehouseName" :value="w.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="批次号">
          <el-input v-model="queryForm.batchNo" placeholder="批次号" clearable style="width: 140px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="业务类型">
          <el-select v-model="queryForm.bizType" placeholder="全部" clearable style="width: 120px">
            <el-option label="入库" value="INBOUND" />
            <el-option label="出库" value="OUTBOUND" />
            <el-option label="库存调整" value="ADJUST" />
            <el-option label="盘点差异" value="CHECK" />
          </el-select>
        </el-form-item>
        <el-form-item label="异动性质">
          <el-select v-model="queryForm.changeType" placeholder="全部" clearable style="width: 120px">
            <el-option label="正常" value="NORMAL" />
            <el-option label="人工调整" value="MANUAL" />
            <el-option label="异常波动" value="ABNORMAL" />
            <el-option label="重复操作" value="DUPLICATE" />
          </el-select>
        </el-form-item>
        <el-form-item label="操作人">
          <el-select v-model="queryForm.operatorId" placeholder="全部" clearable filterable style="width: 130px">
            <el-option v-for="op in operators" :key="op.operatorId" :label="op.operatorName" :value="op.operatorId" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键字">
          <el-input v-model="queryForm.keyword" placeholder="单号/物料" clearable style="width: 150px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item class="search-btn-group">
          <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
          <el-button type="success" :icon="Download" @click="handleExport">导出</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 统计卡片 -->
    <el-row :gutter="16" class="stat-row mb-md">
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-primary">
          <div class="stat-value">{{ analysis.totalMovements || 0 }}</div>
          <div class="stat-label">异动总笔数</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-success">
          <div class="stat-value">{{ formatQuantity(analysis.totalInQuantity) }}</div>
          <div class="stat-label">入库总量</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-warning">
          <div class="stat-value">{{ formatQuantity(analysis.totalOutQuantity) }}</div>
          <div class="stat-label">出库总量</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card" :class="Number(analysis.abnormalCount) > 0 ? 'stat-card-danger' : 'stat-card-info'">
          <div class="stat-value">{{ analysis.abnormalCount || 0 }} / {{ analysis.duplicateCount || 0 }}</div>
          <div class="stat-label">异常 / 重复 (笔)</div>
        </div>
      </el-col>
    </el-row>

    <!-- 趋势图 -->
    <div class="card mb-md">
      <div class="card-header">
        <span class="card-title">库存异动趋势</span>
      </div>
      <div ref="chartRef" style="height: 320px"></div>
    </div>

    <!-- 异动明细表 -->
    <div class="card" style="padding: 0">
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="movementNo" label="异动单号" width="170" />
        <el-table-column prop="occurrenceTime" label="异动时间" width="160">
          <template #default="{ row }">{{ formatDateTime(row.occurrenceTime) }}</template>
        </el-table-column>
        <el-table-column prop="itemType" label="类型" width="70">
          <template #default="{ row }">
            <el-tag :type="row.itemType === 'MATERIAL' ? 'primary' : 'success'" size="small">{{ row.itemType === 'MATERIAL' ? '原料' : '产品' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="itemName" label="物料名称" min-width="130" show-overflow-tooltip />
        <el-table-column prop="specification" label="规格" min-width="110" show-overflow-tooltip />
        <el-table-column prop="batchNo" label="批次号" width="130" />
        <el-table-column prop="warehouseName" label="仓库" width="100" />
        <el-table-column prop="bizType" label="业务类型" width="90">
          <template #default="{ row }">{{ bizTypeName(row.bizType) }}</template>
        </el-table-column>
        <el-table-column prop="changeType" label="异动性质" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="changeTagType(row.changeType)">{{ changeTypeName(row.changeType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="direction" label="方向" width="60">
          <template #default="{ row }">
            <span :class="row.direction === 'IN' ? 'text-success' : 'text-danger'">{{ row.direction === 'IN' ? '入库' : '出库' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="quantity" label="数量" width="110">
          <template #default="{ row }">{{ formatQuantity(row.quantity) }}</template>
        </el-table-column>
        <el-table-column prop="beforeQuantity" label="变动前" width="90" />
        <el-table-column prop="afterQuantity" label="变动后" width="90" />
        <el-table-column prop="relatedBillNo" label="关联单据" width="150" />
        <el-table-column prop="operatorName" label="操作人" width="90" />
      </el-table>
      <div class="pagination-container">
        <el-pagination v-model:current-page="queryForm.current" v-model:page-size="queryForm.size" :page-sizes="[10, 20, 50, 100]" :total="total" layout="total, sizes, prev, pager, next, jumper" @size-change="fetchData" @current-change="fetchData" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { Search, Refresh, Download } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import { getMovements, getMovementAnalysis, exportMovements, getMovementOperators } from '@/api/trace'
import { getAllWarehouses } from '@/api/inventory'
import { formatDateTime, formatQuantity, downloadFile } from '@/utils'

const queryForm = reactive({ current: 1, size: 10, itemType: '', warehouseId: null, batchNo: '', bizType: '', changeType: '', operatorId: null, keyword: '' })
const dateRange = ref([])
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const warehouses = ref([])
const operators = ref([])
const analysis = ref({})
const chartRef = ref(null)
let chart = null

onMounted(async () => {
  const [w, ops] = await Promise.all([getAllWarehouses(), getMovementOperators()])
  warehouses.value = w || []
  operators.value = ops || []
  fetchData()
  fetchAnalysis()
  window.addEventListener('resize', handleResize)
})
onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  chart?.dispose()
})

const buildParams = (withPaging = true) => {
  const params = { ...queryForm }
  if (dateRange.value?.length === 2) {
    params.startDate = dateRange.value[0]
    params.endDate = dateRange.value[1]
  }
  if (!withPaging) {
    delete params.current
    delete params.size
  }
  return params
}

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getMovements(buildParams(true))
    tableData.value = res.records || []
    total.value = res.total || 0
  } finally { loading.value = false }
}

const fetchAnalysis = async () => {
  analysis.value = await getMovementAnalysis(buildParams(false))
  await nextTick()
  initChart()
}

const initChart = () => {
  if (!chartRef.value) return
  if (!chart) chart = echarts.init(chartRef.value)
  const data = analysis.value.trend || []
  chart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['入库量', '出库量'] },
    grid: { left: 60, right: 30, top: 40, bottom: 40 },
    xAxis: { type: 'category', data: data.map(d => d.date) },
    yAxis: { type: 'value' },
    series: [
      { name: '入库量', type: 'line', smooth: true, areaStyle: { opacity: 0.2 }, itemStyle: { color: '#52C41A' }, data: data.map(d => d.inQuantity) },
      { name: '出库量', type: 'line', smooth: true, areaStyle: { opacity: 0.2 }, itemStyle: { color: '#FAAD14' }, data: data.map(d => d.outQuantity) }
    ]
  }, true)
}

const handleResize = () => chart?.resize()
const handleSearch = () => { queryForm.current = 1; fetchData(); fetchAnalysis() }
const handleReset = () => {
  queryForm.itemType = ''; queryForm.warehouseId = null; queryForm.batchNo = ''
  queryForm.bizType = ''; queryForm.changeType = ''; queryForm.operatorId = null
  queryForm.keyword = ''; dateRange.value = []
  handleSearch()
}

const handleExport = async () => {
  const blob = await exportMovements(buildParams(false))
  downloadFile(blob, `库存异动_${Date.now()}.xlsx`)
}

const bizTypeName = (t) => ({ INBOUND: '入库', OUTBOUND: '出库', ADJUST: '库存调整', CHECK: '盘点差异' }[t] || t)
const changeTypeName = (t) => ({ NORMAL: '正常', MANUAL: '人工调整', ABNORMAL: '异常波动', DUPLICATE: '重复操作' }[t] || t)
const changeTagType = (t) => ({ NORMAL: 'success', MANUAL: 'warning', ABNORMAL: 'danger', DUPLICATE: 'danger' }[t] || 'info')
</script>

<style scoped>
.stat-row .el-col { margin-bottom: 16px; }
.stat-card {
  background: #fff; border-radius: 8px; padding: 20px; text-align: center;
  border-left: 4px solid #909399;
}
.stat-card .stat-value { font-size: 24px; font-weight: 700; color: #262626; }
.stat-card .stat-label { font-size: 13px; color: #8c8c8c; margin-top: 6px; }
.stat-card-primary { border-left-color: #409eff; }
.stat-card-primary .stat-value { color: #409eff; }
.stat-card-success { border-left-color: #67c23a; }
.stat-card-success .stat-value { color: #67c23a; }
.stat-card-warning { border-left-color: #e6a23c; }
.stat-card-warning .stat-value { color: #e6a23c; }
.stat-card-danger { border-left-color: #f56c6c; }
.stat-card-danger .stat-value { color: #f56c6c; }
.stat-card-info { border-left-color: #909399; }
</style>
