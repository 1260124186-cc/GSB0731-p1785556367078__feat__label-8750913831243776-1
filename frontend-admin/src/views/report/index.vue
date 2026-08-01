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
        <!-- 库存异动分析专属筛选 -->
        <template v-if="reportType === 'movement'">
          <el-form-item label="物料类型">
            <el-select v-model="queryForm.itemType" placeholder="全部" clearable style="width: 120px" @change="handleItemTypeChange">
              <el-option label="原料" value="MATERIAL" />
              <el-option label="产品" value="PRODUCT" />
            </el-select>
          </el-form-item>
          <el-form-item label="物料">
            <el-select v-model="queryForm.itemId" placeholder="全部" clearable filterable style="width: 160px">
              <el-option v-for="item in itemOptions" :key="item.id" :label="`${item.code} - ${item.name}`" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="仓库">
            <el-select v-model="queryForm.warehouseId" placeholder="全部" clearable style="width: 140px">
              <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="业务类型">
            <el-select v-model="queryForm.movementType" placeholder="全部" clearable style="width: 120px">
              <el-option label="入库" value="ENTRY" />
              <el-option label="出库" value="OUTBOUND" />
              <el-option label="人工调整" value="ADJUST" />
              <el-option label="盘点差异" value="CHECK_DIFF" />
            </el-select>
          </el-form-item>
          <el-form-item label="异常类型">
            <el-select v-model="queryForm.anomalyType" placeholder="全部" clearable style="width: 120px">
              <el-option label="正常" value="NORMAL" />
              <el-option label="异常波动" value="ABNORMAL_FLUCTUATION" />
              <el-option label="重复操作" value="DUPLICATE_OP" />
            </el-select>
          </el-form-item>
          <el-form-item label="操作人">
            <el-select v-model="queryForm.operatorId" placeholder="全部" clearable filterable style="width: 140px">
              <el-option v-for="op in operators" :key="op.operatorId" :label="op.operatorName || ('用户#' + op.operatorId)" :value="op.operatorId" />
            </el-select>
          </el-form-item>
        </template>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="fetchReport">查询</el-button>
          <el-dropdown v-if="reportType === 'movement'" @command="handleExport">
            <el-button :icon="Download">导出<el-icon class="el-icon--right"><ArrowDown /></el-icon></el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="excel">导出 Excel</el-dropdown-item>
                <el-dropdown-item command="pdf">导出 PDF</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
          <el-button v-else :icon="Download" @click="handleExport">导出</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 统计卡片 -->
    <el-row v-if="reportType !== 'movement'" :gutter="16" class="stat-row mb-md">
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

    <!-- 异动分析统计卡片 -->
    <el-row v-else :gutter="16" class="stat-row mb-md">
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-success">
          <div class="stat-value" :title="formatQuantity(summary.totalIn)">{{ formatQuantity(summary.totalIn) }}</div>
          <div class="stat-label">入库/增加数量</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-warning">
          <div class="stat-value" :title="formatQuantity(summary.totalOut)">{{ formatQuantity(summary.totalOut) }}</div>
          <div class="stat-label">出库/减少数量</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-primary">
          <div class="stat-value" :title="String(summary.totalCount || 0)">{{ summary.totalCount || 0 }}</div>
          <div class="stat-label">异动笔数</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-info">
          <div class="stat-value" :title="String(summary.anomalyCount || 0)">{{ summary.anomalyCount || 0 }}</div>
          <div class="stat-label">异常异动笔数</div>
        </div>
      </el-col>
    </el-row>

    <!-- 图表 -->
    <div class="card">
      <div class="card-header">
        <span class="card-title">{{ reportType === 'movement' ? '异动趋势' : '趋势图' }}</span>
      </div>
      <div v-show="hasChartData" ref="chartRef" style="height: 350px"></div>
      <div v-show="!hasChartData" class="chart-empty">
        <el-empty description="暂无数据" :image-size="120" />
      </div>
    </div>

    <!-- 明细表格 -->
    <div class="card" style="padding: 0">
      <!-- 异动明细 -->
      <el-table v-if="reportType === 'movement'" :data="tableData" v-loading="loading" stripe show-summary :summary-method="getMovementSummary">
        <el-table-column prop="movementTime" label="异动时间" width="160">
          <template #default="{ row }">{{ formatDateTime(row.movementTime) }}</template>
        </el-table-column>
        <el-table-column prop="movementType" label="业务类型" width="100">
          <template #default="{ row }">{{ getMovementTypeName(row.movementType) }}</template>
        </el-table-column>
        <el-table-column prop="itemName" label="物料名称" min-width="130" />
        <el-table-column prop="batchNo" label="批次号" width="130" />
        <el-table-column prop="warehouseName" label="仓库" width="110" />
        <el-table-column prop="direction" label="方向" width="80">
          <template #default="{ row }">
            <el-tag :type="row.direction === 'IN' ? 'success' : 'danger'" size="small">{{ row.direction === 'IN' ? '增加' : '减少' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="quantity" label="变化数量" width="110">
          <template #default="{ row }">{{ formatQuantity(row.quantity) }}</template>
        </el-table-column>
        <el-table-column prop="afterQuantity" label="变化后" width="110">
          <template #default="{ row }">{{ row.afterQuantity !== null ? formatQuantity(row.afterQuantity) : '--' }}</template>
        </el-table-column>
        <el-table-column prop="anomalyType" label="异常" width="100">
          <template #default="{ row }">
            <el-tag :type="row.anomalyType === 'NORMAL' ? 'success' : 'danger'" size="small">{{ getAnomalyName(row.anomalyType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="operatorName" label="操作人" width="90" />
        <el-table-column prop="sourceNo" label="来源单号" min-width="140" />
      </el-table>
      <!-- 采购/销售/周转/毛利明细 -->
      <el-table v-else :data="tableData" v-loading="loading" stripe show-summary :summary-method="getSummary">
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
import { Search, Download, ArrowDown } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import { getPurchaseReport, getSalesReport, getTurnoverReport, getProfitReport } from '@/api/system'
import { getAllSuppliers, getMaterials } from '@/api/material'
import { getAllCustomers, getProducts } from '@/api/product'
import { analyzeInventoryMovement, getAllWarehouses, exportInventoryMovementsToExcel, exportInventoryMovementsToPdf, getMovementOperators } from '@/api/inventory'
import { formatMoney, formatQuantity, formatDateTime, downloadBlob } from '@/utils'
import { ElMessage } from 'element-plus'

const reportType = ref('purchase')
const dateRange = ref([])
const queryForm = reactive({ supplierId: null, customerId: null, startDate: '', endDate: '', itemType: '', itemId: null, warehouseId: null, movementType: '', anomalyType: '', operatorId: null })
const loading = ref(false)
const tableData = ref([])
const summary = ref({ totalAmount: 0, totalQuantity: 0, orderCount: 0, avgPrice: 0, profit: 0, totalIn: 0, totalOut: 0, totalCount: 0, anomalyCount: 0 })
const suppliers = ref([])
const customers = ref([])
const warehouses = ref([])
const itemOptions = ref([])
const operators = ref([])
const chartRef = ref(null)
let chart = null
let resizeObserver = null
const chartData = ref([])

const hasChartData = computed(() => chartData.value && chartData.value.length > 0)

const getMovementTypeName = (type) => ({ ENTRY: '入库', OUTBOUND: '出库', ADJUST: '人工调整', CHECK_DIFF: '盘点差异' }[type] || type)
const getAnomalyName = (type) => ({ NORMAL: '正常', ABNORMAL_FLUCTUATION: '异常波动', DUPLICATE_OP: '重复操作' }[type] || type)

const handleResize = () => { if (chart) chart.resize() }

onMounted(async () => {
  window.addEventListener('resize', handleResize)
  const [s, c, w] = await Promise.all([getAllSuppliers(), getAllCustomers(), getAllWarehouses()])
  suppliers.value = s || []
  customers.value = c || []
  warehouses.value = w || []
  operators.value = await getMovementOperators() || []
  await nextTick()
  if (chartRef.value) {
    resizeObserver = new ResizeObserver(() => handleResize())
    resizeObserver.observe(chartRef.value)
  }
  fetchReport()
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  if (resizeObserver) { resizeObserver.disconnect(); resizeObserver = null }
  if (chart) { chart.dispose(); chart = null }
})

const handleReportChange = () => {
  queryForm.supplierId = null
  queryForm.customerId = null
  queryForm.operatorId = null
  fetchReport()
}

const handleItemTypeChange = async (type) => {
  queryForm.itemId = null
  itemOptions.value = []
  if (type === 'MATERIAL') {
    const res = await getMaterials({ current: 1, size: 1000 })
    itemOptions.value = (res.records || []).map(m => ({ id: m.id, code: m.materialCode, name: m.materialName }))
  } else if (type === 'PRODUCT') {
    const res = await getProducts({ current: 1, size: 1000 })
    itemOptions.value = (res.records || []).map(p => ({ id: p.id, code: p.productCode, name: p.productName }))
  }
}

const buildParams = () => {
  if (dateRange.value?.length === 2) {
    queryForm.startDate = dateRange.value[0]
    queryForm.endDate = dateRange.value[1]
  } else {
    queryForm.startDate = ''
    queryForm.endDate = ''
  }
  return { ...queryForm }
}

const fetchReport = async () => {
  const params = buildParams()
  loading.value = true
  try {
    let res
    switch (reportType.value) {
      case 'purchase': res = await getPurchaseReport(params); break
      case 'sales': res = await getSalesReport(params); break
      case 'turnover': res = await getTurnoverReport(params); break
      case 'profit': res = await getProfitReport(params); break
      case 'movement': res = await analyzeInventoryMovement(params); break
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
  if (!chart) chart = echarts.init(chartRef.value)
  const data = chartData.value
  let option
  if (reportType.value === 'movement') {
    option = {
      tooltip: { trigger: 'axis' },
      legend: { data: ['入库/增加', '出库/减少', '异常笔数'] },
      xAxis: { type: 'category', data: data.map(d => d.date) },
      yAxis: { type: 'value' },
      series: [
        { name: '入库/增加', type: 'line', smooth: true, data: data.map(d => Number(d.inQuantity) || 0), areaStyle: { opacity: 0.2 }, itemStyle: { color: '#67c23a' } },
        { name: '出库/减少', type: 'line', smooth: true, data: data.map(d => Number(d.outQuantity) || 0), areaStyle: { opacity: 0.2 }, itemStyle: { color: '#e6a23c' } },
        { name: '异常笔数', type: 'bar', data: data.map(d => Number(d.anomalyCount) || 0), itemStyle: { color: '#f56c6c' } }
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

const getMovementSummary = ({ columns, data }) => {
  const sums = []
  columns.forEach((col, index) => {
    if (index === 0) { sums[index] = '合计'; return }
    if (col.property === 'quantity') {
      sums[index] = data.reduce((sum, row) => sum + (Number(row[col.property]) || 0), 0).toFixed(2)
    } else { sums[index] = '' }
  })
  return sums
}

const handleExport = async (command) => {
  if (reportType.value !== 'movement') {
    ElMessage.info('该报表导出功能开发中')
    return
  }
  try {
    const params = buildParams()
    let blob, filename
    if (command === 'pdf') {
      blob = await exportInventoryMovementsToPdf(params)
      filename = `库存异动流水_${new Date().toISOString().slice(0, 10)}.pdf`
    } else {
      blob = await exportInventoryMovementsToExcel(params)
      filename = `库存异动流水_${new Date().toISOString().slice(0, 10)}.xlsx`
    }
    downloadBlob(blob, filename)
    ElMessage.success('导出成功')
  } catch (e) {
    ElMessage.error('导出失败')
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
