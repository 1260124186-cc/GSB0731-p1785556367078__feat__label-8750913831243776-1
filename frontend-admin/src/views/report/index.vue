<template>
  <div class="page-container">
    <!-- 报表类型选择 -->
    <div class="card">
      <el-radio-group v-model="reportType" @change="handleReportChange">
        <el-radio-button label="purchase">原料采购统计</el-radio-button>
        <el-radio-button label="sales">产品销售统计</el-radio-button>
        <el-radio-button label="turnover">库存周转分析</el-radio-button>
        <el-radio-button label="profit">毛利分析</el-radio-button>
        <el-radio-button label="movement">库存异动分析</el-radio-button>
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
        <el-form-item v-if="reportType === 'movement'" label="物料类型">
          <el-select v-model="queryForm.itemType" placeholder="全部" clearable style="width: 120px">
            <el-option label="原料" value="MATERIAL" />
            <el-option label="产品" value="PRODUCT" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="reportType === 'movement'" label="仓库">
          <el-select v-model="queryForm.warehouseId" placeholder="全部" clearable filterable style="width: 140px">
            <el-option v-for="w in warehouses" :key="w.id" :label="w.warehouseName" :value="w.id" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="reportType === 'movement'" label="业务类型">
          <el-select v-model="queryForm.bizType" placeholder="全部" clearable style="width: 120px">
            <el-option label="入库" value="INBOUND" />
            <el-option label="出库" value="OUTBOUND" />
            <el-option label="库存调整" value="ADJUST" />
            <el-option label="盘点差异" value="CHECK" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="reportType === 'movement'" label="异动性质">
          <el-select v-model="queryForm.changeType" placeholder="全部" clearable style="width: 120px">
            <el-option label="正常" value="NORMAL" />
            <el-option label="人工调整" value="MANUAL" />
            <el-option label="异常波动" value="ABNORMAL" />
            <el-option label="重复操作" value="DUPLICATE" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="reportType === 'movement'" label="操作人">
          <el-select v-model="queryForm.operatorId" placeholder="全部" clearable filterable style="width: 130px">
            <el-option v-for="op in operators" :key="op.operatorId" :label="op.operatorName" :value="op.operatorId" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="reportType === 'movement'" label="供应商">
          <el-select v-model="queryForm.supplierId" placeholder="全部" clearable filterable style="width: 150px">
            <el-option v-for="s in suppliers" :key="s.id" :label="s.supplierName" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="reportType === 'movement'" label="批次状态">
          <el-select v-model="queryForm.batchStatus" placeholder="全部" clearable style="width: 120px">
            <el-option label="正常" value="NORMAL" />
            <el-option label="已耗尽" value="CONSUMED" />
            <el-option label="已过期" value="EXPIRED" />
            <el-option label="冻结" value="FROZEN" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="reportType === 'movement'" label="批次号">
          <el-input v-model="queryForm.batchNo" placeholder="批次号" clearable style="width: 140px" @keyup.enter="fetchReport" />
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
          <div class="stat-value" :title="formatMoney(summary.totalAmount)">{{ reportType === 'movement' ? (summary.orderCount || 0) : formatMoney(summary.totalAmount) }}</div>
          <div class="stat-label">{{ movementLabel(0) }}</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-success">
          <div class="stat-value" :title="formatQuantity(summary.totalQuantity)">{{ reportType === 'movement' ? formatQuantity(summary.totalInQuantity) : formatQuantity(summary.totalQuantity) }}</div>
          <div class="stat-label">{{ movementLabel(1) }}</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-warning">
          <div class="stat-value" :title="String(summary.orderCount || 0)">{{ reportType === 'movement' ? formatQuantity(summary.totalOutQuantity) : (summary.orderCount || 0) }}</div>
          <div class="stat-label">{{ movementLabel(2) }}</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-info">
          <div class="stat-value" :title="reportType === 'movement' ? (summary.abnormalCount || 0) : (reportType === 'profit' ? formatMoney(summary.profit) : formatMoney(summary.avgPrice))">{{ reportType === 'movement' ? (summary.abnormalCount || 0) : (reportType === 'profit' ? formatMoney(summary.profit) : formatMoney(summary.avgPrice)) }}</div>
          <div class="stat-label">{{ reportType === 'movement' ? '异常笔数' : (reportType === 'profit' ? '毛利润' : '平均单价') }}</div>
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
      <el-table :data="tableData" v-loading="loading" stripe :show-summary="reportType !== 'movement' && reportType !== 'turnover'" :summary-method="getSummary">
        <el-table-column v-if="reportType === 'purchase'" prop="supplierName" label="供应商" min-width="140" />
        <el-table-column v-if="reportType === 'sales'" prop="customerName" label="客户" min-width="140" />
        <el-table-column v-if="reportType === 'turnover'" prop="itemName" label="物料名称" min-width="140" />
        <el-table-column prop="itemName" v-if="reportType !== 'turnover' && reportType !== 'movement'" :label="reportType === 'purchase' ? '原料名称' : '产品名称'" min-width="140" />
        <el-table-column v-if="reportType !== 'movement'" prop="quantity" label="数量" width="120">
          <template #default="{ row }">{{ formatQuantity(row.quantity) }}</template>
        </el-table-column>
        <el-table-column v-if="reportType !== 'movement'" prop="amount" label="金额" width="140" >
          <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
        </el-table-column>
        <el-table-column v-if="reportType === 'turnover'" prop="turnoverRate" label="周转率" width="100">
          <template #default="{ row }">{{ row.turnoverRate?.toFixed(2) || '--' }}</template>
        </el-table-column>
        <template v-if="reportType === 'movement'">
          <el-table-column prop="itemCode" label="物料编号" width="120" />
          <el-table-column prop="itemName" label="物料名称" min-width="150" show-overflow-tooltip />
          <el-table-column prop="specification" label="规格" min-width="120" show-overflow-tooltip />
          <el-table-column prop="inQuantity" label="入库量" width="110">
            <template #default="{ row }">{{ formatQuantity(row.inQuantity) }}</template>
          </el-table-column>
          <el-table-column prop="outQuantity" label="出库量" width="110">
            <template #default="{ row }">{{ formatQuantity(row.outQuantity) }}</template>
          </el-table-column>
          <el-table-column label="净变动" width="110">
            <template #default="{ row }">
              <span :class="Number(row.inQuantity) - Number(row.outQuantity) >= 0 ? 'text-success' : 'text-danger'">
                {{ formatQuantity(Number(row.inQuantity) - Number(row.outQuantity)) }}
              </span>
            </template>
          </el-table-column>
          <el-table-column prop="movementCount" label="异动笔数" width="100" />
        </template>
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
import { getPurchaseReport, getSalesReport, getTurnoverReport, getProfitReport, getMovementReport } from '@/api/system'
import { getAllSuppliers } from '@/api/material'
import { getAllCustomers } from '@/api/product'
import { getAllWarehouses } from '@/api/inventory'
import { getMovementOperators, exportMovements } from '@/api/trace'
import { formatMoney, formatQuantity, downloadFile } from '@/utils'
import { ElMessage } from 'element-plus'

const reportType = ref('purchase')
const dateRange = ref([])
const queryForm = reactive({
  supplierId: null, customerId: null, itemType: '', warehouseId: null,
  bizType: '', changeType: '', operatorId: null, batchNo: '',
  batchStatus: '', startDate: '', endDate: ''
})
const loading = ref(false)
const tableData = ref([])
const summary = ref({ totalAmount: 0, totalQuantity: 0, orderCount: 0, avgPrice: 0, profit: 0 })
const suppliers = ref([])
const customers = ref([])
const warehouses = ref([])
const operators = ref([])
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
  const [s, c, w, ops] = await Promise.all([
    getAllSuppliers(), getAllCustomers(), getAllWarehouses(), getMovementOperators()
  ])
  suppliers.value = s || []
  customers.value = c || []
  warehouses.value = w || []
  operators.value = ops || []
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
  queryForm.itemType = ''
  queryForm.warehouseId = null
  queryForm.bizType = ''
  queryForm.changeType = ''
  queryForm.operatorId = null
  queryForm.batchNo = ''
  queryForm.batchStatus = ''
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
      case 'movement': res = await getMovementReport(queryForm); break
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
  let option
  if (reportType.value === 'movement') {
    option = {
      tooltip: { trigger: 'axis' },
      legend: { data: ['入库量', '出库量'] },
      grid: { left: 60, right: 30, top: 40, bottom: 40 },
      xAxis: { type: 'category', data: data.map(d => d.date) },
      yAxis: { type: 'value' },
      series: [
        { name: '入库量', type: 'line', smooth: true, areaStyle: { opacity: 0.2 }, itemStyle: { color: '#52C41A' }, data: data.map(d => d.inQuantity) },
        { name: '出库量', type: 'line', smooth: true, areaStyle: { opacity: 0.2 }, itemStyle: { color: '#FAAD14' }, data: data.map(d => d.outQuantity) }
      ]
    }
  } else {
    option = {
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: data.map(d => d.date) },
      yAxis: { type: 'value' },
      series: [{ name: '金额', type: 'line', smooth: true, data: data.map(d => d.amount), areaStyle: { opacity: 0.3 } }]
    }
  }
  chart.setOption(option, true)
}

const movementLabel = (idx) => {
  if (reportType.value !== 'movement') {
    return [
      reportType.value === 'purchase' ? '采购总额' : reportType.value === 'sales' ? '销售总额' : '库存总值',
      reportType.value === 'purchase' ? '采购数量' : reportType.value === 'sales' ? '销售数量' : '库存数量',
      reportType.value === 'purchase' ? '入库单数' : reportType.value === 'sales' ? '出库单数' : '物料种类'
    ][idx]
  }
  return ['异动笔数', '入库总量', '出库总量'][idx]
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

const handleExport = async () => {
  if (reportType.value === 'movement') {
    const params = { ...queryForm }
    if (dateRange.value?.length === 2) {
      params.startDate = dateRange.value[0]
      params.endDate = dateRange.value[1]
    }
    const blob = await exportMovements(params)
    downloadFile(blob, `库存异动分析_${Date.now()}.xlsx`)
  } else {
    ElMessage.info('该报表导出请使用对应业务页面的导出功能')
  }
}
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
