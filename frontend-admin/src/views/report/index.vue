<template>
  <div class="page-container">
    <div class="card">
      <el-radio-group v-model="reportType" @change="handleReportChange">
        <el-radio-button label="purchase">原料采购统计</el-radio-button>
        <el-radio-button label="sales">产品销售统计</el-radio-button>
        <el-radio-button label="turnover">库存周转分析</el-radio-button>
        <el-radio-button label="profit">毛利分析</el-radio-button>
        <el-radio-button label="transaction">库存异动分析</el-radio-button>
      </el-radio-group>
    </div>

    <div class="search-form">
      <el-form :model="queryForm" inline>
        <el-form-item label="时间范围" v-if="reportType !== 'turnover'">
          <el-date-picker v-model="dateRange" type="daterange" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" value-format="YYYY-MM-DD" style="width: 260px" />
        </el-form-item>

        <el-form-item v-if="reportType === 'purchase'" label="供应商">
          <el-select v-model="queryForm.supplierId" placeholder="全部" clearable filterable style="width: 160px">
            <el-option v-for="item in suppliers" :key="item.id" :label="item.supplierName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="reportType === 'sales'" label="客户">
          <el-select v-model="queryForm.customerId" placeholder="全部" clearable filterable style="width: 160px">
            <el-option v-for="item in customers" :key="item.id" :label="item.customerName" :value="item.id" />
          </el-select>
        </el-form-item>

        <el-form-item v-if="showItemType" label="物料类型">
          <el-select v-model="queryForm.itemType" placeholder="全部" clearable style="width: 120px" @change="onItemTypeChange">
            <el-option label="原料" value="MATERIAL" />
            <el-option label="产品" value="PRODUCT" />
          </el-select>
        </el-form-item>

        <el-form-item v-if="showItemSelect" label="物料">
          <el-select v-model="queryForm.itemId" placeholder="全部物料" clearable filterable style="width: 180px">
            <el-option v-for="item in materialOptions" :key="item.id" :label="item.materialName || item.productName" :value="item.id" />
          </el-select>
        </el-form-item>

        <el-form-item v-if="showWarehouse" label="仓库">
          <el-select v-model="queryForm.warehouseId" placeholder="全部" clearable filterable style="width: 150px">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
          </el-select>
        </el-form-item>

        <el-form-item v-if="showOperator" label="操作人">
          <el-select v-model="queryForm.operatorId" placeholder="全部" clearable filterable style="width: 150px">
            <el-option v-for="item in users" :key="item.id" :label="item.realName || item.username" :value="item.id" />
          </el-select>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :icon="Search" @click="fetchReport">查询</el-button>
          <el-button :icon="Download" @click="handleExport" :loading="exporting">导出</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 异动分析专属统计卡片 -->
    <template v-if="reportType === 'transaction'">
      <el-row :gutter="16" class="stat-row mb-md">
        <el-col :xs="12" :sm="6">
          <div class="stat-card stat-card-primary">
            <div class="stat-value">{{ txnSummary.totalCount || 0 }}</div>
            <div class="stat-label">异动总次数</div>
          </div>
        </el-col>
        <el-col :xs="12" :sm="6">
          <div class="stat-card stat-card-success">
            <div class="stat-value">{{ formatQuantity(txnSummary.totalInQuantity) }}</div>
            <div class="stat-label">入库总量</div>
          </div>
        </el-col>
        <el-col :xs="12" :sm="6">
          <div class="stat-card stat-card-warning">
            <div class="stat-value">{{ formatQuantity(txnSummary.totalOutQuantity) }}</div>
            <div class="stat-label">出库总量</div>
          </div>
        </el-col>
        <el-col :xs="12" :sm="6">
          <div class="stat-card stat-card-danger">
            <div class="stat-value">{{ txnSummary.abnormalCount || 0 }}</div>
            <div class="stat-label">异常异动数</div>
          </div>
        </el-col>
      </el-row>
    </template>

    <!-- 通用统计卡片 -->
    <el-row v-else :gutter="16" class="stat-row mb-md">
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-primary">
          <div class="stat-value">{{ formatMoney(summary.totalAmount) }}</div>
          <div class="stat-label">{{ reportType === 'purchase' ? '采购总额' : reportType === 'sales' ? '销售总额' : reportType === 'profit' ? '销售收入' : '库存总值' }}</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-success">
          <div class="stat-value">{{ formatQuantity(summary.totalQuantity) }}</div>
          <div class="stat-label">{{ reportType === 'purchase' ? '采购数量' : reportType === 'sales' ? '销售数量' : '库存数量' }}</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-warning">
          <div class="stat-value">{{ summary.orderCount || 0 }}</div>
          <div class="stat-label">{{ reportType === 'purchase' ? '入库单数' : reportType === 'sales' ? '出库单数' : '物料种类' }}</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-info">
          <div class="stat-value">{{ reportType === 'profit' ? formatMoney(summary.profit) : formatMoney(summary.avgPrice) }}</div>
          <div class="stat-label">{{ reportType === 'profit' ? '毛利润' : '平均单价' }}</div>
        </div>
      </el-col>
    </el-row>

    <div class="card">
      <div class="card-header"><span class="card-title">趋势图</span></div>
      <div v-show="hasChartData" ref="chartRef" style="height: 350px"></div>
      <div v-show="!hasChartData" class="chart-empty"><el-empty description="暂无数据" :image-size="120" /></div>
    </div>

    <!-- 异动分析明细表格 -->
    <div v-if="reportType === 'transaction'" class="card" style="padding: 0">
      <el-table :data="txnDistribution" v-loading="loading" stripe>
        <el-table-column prop="transactionType" label="异动类型" width="140">
          <template #default="{ row }">{{ getTxnTypeName(row.transactionType) }}</template>
        </el-table-column>
        <el-table-column prop="direction" label="方向" width="80">
          <template #default="{ row }">
            <el-tag :type="row.direction === 'IN' ? 'success' : 'warning'" size="small">
              {{ row.direction === 'IN' ? '入库' : '出库' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="count" label="次数" width="100" />
        <el-table-column prop="totalQuantity" label="总数量" width="140">
          <template #default="{ row }">{{ formatQuantity(row.totalQuantity) }}</template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 通用明细表格 -->
    <div v-else class="card" style="padding: 0">
      <el-table :data="tableData" v-loading="loading" stripe show-summary :summary-method="getSummary">
        <el-table-column v-if="reportType === 'purchase'" prop="supplierName" label="供应商" min-width="140" />
        <el-table-column v-if="reportType === 'sales'" prop="customerName" label="客户" min-width="140" />
        <el-table-column v-if="reportType === 'turnover'" prop="itemName" label="物料名称" min-width="140" />
        <el-table-column prop="itemName" :label="reportType === 'purchase' ? '原料名称' : '产品名称'" min-width="140" v-if="reportType !== 'turnover'" />
        <el-table-column prop="quantity" label="数量" width="120">
          <template #default="{ row }">{{ formatQuantity(row.quantity) }}</template>
        </el-table-column>
        <el-table-column prop="amount" label="金额" width="140">
          <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
        </el-table-column>
        <el-table-column v-if="reportType === 'turnover'" prop="turnoverRate" label="周转率" width="100">
          <template #default="{ row }">{{ row.turnoverRate?.toFixed(2) || '--' }}</template>
        </el-table-column>
        <el-table-column v-if="reportType === 'profit'" prop="cost" label="成本" width="140">
          <template #default="{ row }">{{ formatMoney(row.cost) }}</template>
        </el-table-column>
        <el-table-column v-if="reportType === 'profit'" prop="profit" label="毛利" width="140">
          <template #default="{ row }">
            <span :class="{ 'text-success': row.profit > 0, 'text-danger': row.profit < 0 }">{{ formatMoney(row.profit) }}</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { Search, Download } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import {
  getPurchaseReport, getSalesReport, getTurnoverReport, getProfitReport,
  exportPurchaseReport, exportSalesReport, exportTurnoverReport, exportProfitReport,
  getUsers
} from '@/api/system'
import { getTransactionReport, exportTransactions } from '@/api/batch'
import { getAllSuppliers, getAllMaterials } from '@/api/material'
import { getAllProducts, getAllCustomers } from '@/api/product'
import { getAllWarehouses } from '@/api/inventory'
import { formatMoney, formatQuantity, downloadFile } from '@/utils'
import { ElMessage } from 'element-plus'

const reportType = ref('purchase')
const dateRange = ref([])
const queryForm = reactive({
  supplierId: null, customerId: null,
  itemType: '', itemId: null, warehouseId: null, operatorId: null,
  startDate: '', endDate: ''
})
const loading = ref(false)
const exporting = ref(false)
const tableData = ref([])
const summary = ref({ totalAmount: 0, totalQuantity: 0, orderCount: 0, avgPrice: 0, profit: 0 })
const txnSummary = ref({})
const txnDistribution = ref([])
const suppliers = ref([])
const customers = ref([])
const warehouses = ref([])
const users = ref([])
const materials = ref([])
const products = ref([])
const chartRef = ref(null)
let chart = null
let resizeObserver = null
const chartData = ref([])

const hasChartData = computed(() => chartData.value && chartData.value.length > 0)

const showItemType = computed(() => reportType.value === 'transaction' || reportType.value === 'turnover')
const showItemSelect = computed(() => {
  if (reportType.value === 'purchase') return true
  if (reportType.value === 'sales') return true
  if (reportType.value === 'profit') return true
  if (reportType.value === 'transaction' && queryForm.itemType) return true
  if (reportType.value === 'turnover' && queryForm.itemType) return true
  return false
})
const showWarehouse = computed(() => true)
const showOperator = computed(() => reportType.value !== 'turnover')

const materialOptions = computed(() => {
  if (reportType.value === 'purchase') return materials.value
  if (reportType.value === 'sales' || reportType.value === 'profit') return products.value
  if (queryForm.itemType === 'MATERIAL') return materials.value
  if (queryForm.itemType === 'PRODUCT') return products.value
  return [...materials.value, ...products.value]
})

const handleResize = () => chart?.resize()

onMounted(async () => {
  window.addEventListener('resize', handleResize)
  const [s, c, w, u, m, p] = await Promise.all([
    getAllSuppliers(), getAllCustomers(), getAllWarehouses(),
    getUsers({ current: 1, size: 1000 }),
    getAllMaterials(), getAllProducts()
  ])
  suppliers.value = s || []
  customers.value = c || []
  warehouses.value = w || []
  users.value = u?.records || u || []
  materials.value = m || []
  products.value = p || []
  await nextTick()
  if (chartRef.value) {
    resizeObserver = new ResizeObserver(() => handleResize())
    resizeObserver.observe(chartRef.value)
  }
  fetchReport()
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  resizeObserver?.disconnect()
  chart?.dispose()
})

const resetFilters = () => {
  queryForm.supplierId = null
  queryForm.customerId = null
  queryForm.itemType = ''
  queryForm.itemId = null
  queryForm.operatorId = null
}

const handleReportChange = () => {
  resetFilters()
  fetchReport()
}

const onItemTypeChange = () => {
  queryForm.itemId = null
}

const buildParams = () => {
  if (dateRange.value?.length === 2) {
    queryForm.startDate = dateRange.value[0]
    queryForm.endDate = dateRange.value[1]
  } else {
    queryForm.startDate = ''
    queryForm.endDate = ''
  }
  const params = { ...queryForm }
  Object.keys(params).forEach(k => {
    if (params[k] === '' || params[k] === null || params[k] === undefined) delete params[k]
  })
  return params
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
      case 'transaction': res = await getTransactionReport(params); break
    }
    tableData.value = res?.list || []
    summary.value = res?.summary || {}
    chartData.value = res?.chartData || []
    if (reportType.value === 'transaction') {
      txnSummary.value = res?.summary || {}
      txnDistribution.value = res?.distribution || res?.list || []
    }
    await nextTick()
    initChart()
  } finally { loading.value = false }
}

const initChart = () => {
  if (!chartRef.value || !hasChartData.value) return
  if (!chart) chart = echarts.init(chartRef.value)
  const data = chartData.value

  if (reportType.value === 'transaction') {
    chart.setOption({
      tooltip: { trigger: 'axis' },
      legend: { data: ['入库量', '出库量'] },
      grid: { left: 60, right: 20, top: 40, bottom: 30 },
      xAxis: { type: 'category', data: data.map(d => d.date) },
      yAxis: { type: 'value' },
      series: [
        { name: '入库量', type: 'line', smooth: true, data: data.map(d => d.inQuantity), itemStyle: { color: '#67c23a' }, areaStyle: { opacity: 0.2 } },
        { name: '出库量', type: 'line', smooth: true, data: data.map(d => d.outQuantity), itemStyle: { color: '#e6a23c' }, areaStyle: { opacity: 0.2 } }
      ]
    }, true)
  } else {
    chart.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: data.map(d => d.date) },
      yAxis: { type: 'value' },
      series: [{ name: '金额', type: 'line', smooth: true, data: data.map(d => d.amount), areaStyle: { opacity: 0.3 } }]
    }, true)
  }
}

const getTxnTypeName = (t) => ({
  MATERIAL_IN: '原料入库', PRODUCT_OUT: '产品出库',
  INVENTORY_ADJUST_IN: '调整入库', INVENTORY_ADJUST_OUT: '调整出库',
  INVENTORY_CHECK: '盘点调整', BATCH_TRANSFER: '批次调拨'
}[t] || t || '--')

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
  exporting.value = true
  const params = buildParams()
  const dateStr = new Date().toISOString().slice(0, 10)
  try {
    let blob
    let filename
    switch (reportType.value) {
      case 'purchase':
        blob = await exportPurchaseReport(params)
        filename = `原料采购统计_${dateStr}.xlsx`
        break
      case 'sales':
        blob = await exportSalesReport(params)
        filename = `产品销售统计_${dateStr}.xlsx`
        break
      case 'turnover':
        blob = await exportTurnoverReport(params)
        filename = `库存周转分析_${dateStr}.xlsx`
        break
      case 'profit':
        blob = await exportProfitReport(params)
        filename = `毛利分析_${dateStr}.xlsx`
        break
      case 'transaction':
        blob = await exportTransactions({ ...params, current: 1, size: 10000 })
        filename = `库存异动分析_${dateStr}.xlsx`
        break
    }
    downloadFile(blob, filename)
    ElMessage.success('导出成功')
  } catch (e) {
    ElMessage.error('导出失败')
  } finally {
    exporting.value = false
  }
}
</script>

<style scoped>
.chart-empty { height: 350px; display: flex; align-items: center; justify-content: center; background: #fafbfc; border-radius: 8px; }
.stat-row .el-col { margin-bottom: 16px; }
.stat-card { background: #fff; border-radius: 8px; padding: 20px; box-shadow: 0 2px 8px rgba(0,0,0,0.06); }
.stat-card-primary { border-left: 4px solid #409eff; }
.stat-card-primary .stat-value { color: #409eff; }
.stat-card-success { border-left: 4px solid #67c23a; }
.stat-card-success .stat-value { color: #67c23a; }
.stat-card-warning { border-left: 4px solid #e6a23c; }
.stat-card-warning .stat-value { color: #e6a23c; }
.stat-card-danger { border-left: 4px solid #f56c6c; }
.stat-card-danger .stat-value { color: #f56c6c; }
.stat-card-info { border-left: 4px solid #909399; }
.stat-card-info .stat-value { color: #909399; }
.stat-value { font-size: 24px; font-weight: bold; margin-bottom: 8px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.stat-label { color: #909399; font-size: 13px; }
.mb-md { margin-bottom: 16px; }
</style>
