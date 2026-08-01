<template>
  <div class="page-container">
    <!-- 报表类型选择 -->
    <div class="card">
      <el-radio-group v-model="reportType" @change="handleReportChange">
        <el-radio-button label="purchase">原料采购统计</el-radio-button>
        <el-radio-button label="sales">产品销售统计</el-radio-button>
        <el-radio-button label="turnover">库存周转分析</el-radio-button>
        <el-radio-button label="profit">毛利分析</el-radio-button>
      </el-radio-group>
    </div>

    <!-- 筛选条件 -->
    <div class="search-form">
      <el-form :model="queryForm" inline>
        <el-form-item label="时间范围">
          <el-date-picker v-model="dateRange" type="daterange" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" value-format="YYYY-MM-DD" style="width: 260px" />
        </el-form-item>
        <el-form-item v-if="reportType === 'purchase'" label="供应商">
          <el-select v-model="queryForm.supplierId" placeholder="全部" clearable style="width: 160px">
            <el-option v-for="item in suppliers" :key="item.id" :label="item.supplierName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="reportType === 'sales'" label="客户">
          <el-select v-model="queryForm.customerId" placeholder="全部" clearable style="width: 160px">
            <el-option v-for="item in customers" :key="item.id" :label="item.customerName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="fetchReport">查询</el-button>
          <el-button :icon="Download" @click="handleExport">导出</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 统计卡片 -->
    <el-row :gutter="16" class="stat-row mb-md">
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-primary">
          <div class="stat-value" :title="formatMoney(summary.totalAmount)">{{ formatMoney(summary.totalAmount) }}</div>
          <div class="stat-label">{{ reportType === 'purchase' ? '采购总额' : reportType === 'sales' ? '销售总额' : '库存总值' }}</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-success">
          <div class="stat-value" :title="formatQuantity(summary.totalQuantity)">{{ formatQuantity(summary.totalQuantity) }}</div>
          <div class="stat-label">{{ reportType === 'purchase' ? '采购数量' : reportType === 'sales' ? '销售数量' : '库存数量' }}</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-warning">
          <div class="stat-value" :title="String(summary.orderCount || 0)">{{ summary.orderCount || 0 }}</div>
          <div class="stat-label">{{ reportType === 'purchase' ? '入库单数' : reportType === 'sales' ? '出库单数' : '物料种类' }}</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-info">
          <div class="stat-value" :title="reportType === 'profit' ? formatMoney(summary.profit) : formatMoney(summary.avgPrice)">{{ reportType === 'profit' ? formatMoney(summary.profit) : formatMoney(summary.avgPrice) }}</div>
          <div class="stat-label">{{ reportType === 'profit' ? '毛利润' : '平均单价' }}</div>
        </div>
      </el-col>
    </el-row>

    <!-- 图表 -->
    <div class="card">
      <div class="card-header">
        <span class="card-title">趋势图</span>
      </div>
      <div v-show="hasChartData" ref="chartRef" style="height: 350px"></div>
      <div v-show="!hasChartData" class="chart-empty">
        <el-empty description="暂无数据" :image-size="120" />
      </div>
    </div>

    <!-- 明细表格 -->
    <div class="card" style="padding: 0">
      <el-table :data="tableData" v-loading="loading" stripe show-summary :summary-method="getSummary">
        <el-table-column v-if="reportType === 'purchase'" prop="supplierName" label="供应商" min-width="140" />
        <el-table-column v-if="reportType === 'sales'" prop="customerName" label="客户" min-width="140" />
        <el-table-column v-if="reportType === 'turnover'" prop="itemName" label="物料名称" min-width="140" />
        <el-table-column prop="itemName" :label="reportType === 'purchase' ? '原料名称' : '产品名称'" min-width="140" v-if="reportType !== 'turnover'" />
        <el-table-column prop="quantity" label="数量" width="120">
          <template #default="{ row }">{{ formatQuantity(row.quantity) }}</template>
        </el-table-column>
        <el-table-column prop="amount" label="金额" width="140" >
          <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
        </el-table-column>
        <el-table-column v-if="reportType === 'turnover'" prop="turnoverRate" label="周转率" width="100">
          <template #default="{ row }">{{ row.turnoverRate?.toFixed(2) || '--' }}</template>
        </el-table-column>
        <el-table-column v-if="reportType === 'profit'" prop="cost" label="成本" width="140" >
          <template #default="{ row }">{{ formatMoney(row.cost) }}</template>
        </el-table-column>
        <el-table-column v-if="reportType === 'profit'" prop="profit" label="毛利" width="140" >
          <template #default="{ row }">
            <span :class="{ 'text-success': row.profit > 0, 'text-danger': row.profit < 0 }">{{ formatMoney(row.profit) }}</span>
          </template>
        </el-table-column>
        <el-table-column v-if="reportType === 'profit'" prop="profitRate" label="毛利率" width="100" >
          <template #default="{ row }">{{ row.profitRate ? (row.profitRate * 100).toFixed(1) + '%' : '--' }}</template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { Search, Download } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import { getPurchaseReport, getSalesReport, getTurnoverReport, getProfitReport } from '@/api/system'
import { getAllSuppliers } from '@/api/material'
import { getAllCustomers } from '@/api/product'
import { formatMoney, formatQuantity } from '@/utils'
import { ElMessage } from 'element-plus'

const reportType = ref('purchase')
const dateRange = ref([])
const queryForm = reactive({ supplierId: null, customerId: null, startDate: '', endDate: '' })
const loading = ref(false)
const tableData = ref([])
const summary = ref({ totalAmount: 0, totalQuantity: 0, orderCount: 0, avgPrice: 0, profit: 0 })
const suppliers = ref([])
const customers = ref([])
const chartRef = ref(null)
let chart = null
let resizeObserver = null
const chartData = ref([])

const hasChartData = computed(() => chartData.value && chartData.value.length > 0)

const handleResize = () => {
  if (chart) {
    chart.resize()
  }
}

onMounted(async () => {
  window.addEventListener('resize', handleResize)
  const [s, c] = await Promise.all([getAllSuppliers(), getAllCustomers()])
  suppliers.value = s || []
  customers.value = c || []
  await nextTick()
  // 使用 ResizeObserver 监听容器大小变化
  if (chartRef.value) {
    resizeObserver = new ResizeObserver(() => {
      handleResize()
    })
    resizeObserver.observe(chartRef.value)
  }
  fetchReport()
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  if (resizeObserver) {
    resizeObserver.disconnect()
    resizeObserver = null
  }
  if (chart) {
    chart.dispose()
    chart = null
  }
})

const handleReportChange = () => {
  queryForm.supplierId = null
  queryForm.customerId = null
  fetchReport()
}

const fetchReport = async () => {
  if (dateRange.value?.length === 2) {
    queryForm.startDate = dateRange.value[0]
    queryForm.endDate = dateRange.value[1]
  } else {
    queryForm.startDate = ''
    queryForm.endDate = ''
  }

  loading.value = true
  try {
    let res
    switch (reportType.value) {
      case 'purchase': res = await getPurchaseReport(queryForm); break
      case 'sales': res = await getSalesReport(queryForm); break
      case 'turnover': res = await getTurnoverReport(queryForm); break
      case 'profit': res = await getProfitReport(queryForm); break
    }
    tableData.value = res?.list || []
    summary.value = res?.summary || {}
    chartData.value = res?.chartData || []
    await nextTick()
    initChart()
  } finally { loading.value = false }
}

const initChart = () => {
  if (!chartRef.value || !hasChartData.value) return
  if (!chart) {
    chart = echarts.init(chartRef.value)
  }
  const data = chartData.value
  const option = {
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: data.map(d => d.date) },
    yAxis: { type: 'value' },
    series: [{ name: '金额', type: 'line', smooth: true, data: data.map(d => d.amount), areaStyle: { opacity: 0.3 } }]
  }
  chart.setOption(option, true)
}

const getSummary = ({ columns, data }) => {
  const sums = []
  columns.forEach((col, index) => {
    if (index === 0) { sums[index] = '合计'; return }
    if (['quantity', 'amount', 'cost', 'profit'].includes(col.property)) {
      sums[index] = data.reduce((sum, row) => sum + (Number(row[col.property]) || 0), 0).toFixed(2)
    } else { sums[index] = '' }
  })
  return sums
}

const handleExport = () => { ElMessage.info('导出功能开发中') }
</script>

<style scoped>
.chart-empty {
  height: 350px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fafbfc;
  border-radius: 8px;
}

.stat-row .el-col {
  margin-bottom: 16px;
}

.stat-card .stat-value {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 100%;
}

.stat-card-primary {
  border-left: 4px solid #409eff;
}

.stat-card-primary .stat-value {
  color: #409eff;
}

.stat-card-success {
  border-left: 4px solid #67c23a;
}

.stat-card-success .stat-value {
  color: #67c23a;
}

.stat-card-warning {
  border-left: 4px solid #e6a23c;
}

.stat-card-warning .stat-value {
  color: #e6a23c;
}

.stat-card-info {
  border-left: 4px solid #909399;
}

.stat-card-info .stat-value {
  color: #909399;
}
</style>
