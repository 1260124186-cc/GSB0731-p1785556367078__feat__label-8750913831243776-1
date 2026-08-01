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
          <el-select v-model="queryForm.itemType" placeholder="全部" clearable style="width: 110px" @change="handleItemTypeChange">
            <el-option label="原料" value="MATERIAL" />
            <el-option label="产品" value="PRODUCT" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="reportType === 'movement'" label="物料">
          <el-select v-model="queryForm.itemId" placeholder="全部" clearable filterable style="width: 180px">
            <el-option v-for="item in itemOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="reportType === 'movement'" label="仓库">
          <el-select v-model="queryForm.warehouseId" placeholder="全部" clearable style="width: 150px">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="reportType === 'movement'" label="业务类型">
          <el-select v-model="queryForm.bizType" placeholder="全部" clearable style="width: 130px">
            <el-option label="原料入库" value="MATERIAL_ENTRY" />
            <el-option label="产品出库" value="PRODUCT_OUTBOUND" />
            <el-option label="手动调整" value="MANUAL_ADJUST" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="reportType === 'movement'" label="操作人">
          <el-select v-model="queryForm.operatorId" placeholder="全部" clearable filterable style="width: 130px">
            <el-option v-for="item in operators" :key="item.operatorId" :label="item.operatorName" :value="item.operatorId" />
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
          <div class="stat-value" :title="reportType === 'movement' ? formatQuantity(summary.totalIn) : formatMoney(summary.totalAmount)">
            {{ reportType === 'movement' ? formatQuantity(summary.totalIn) : formatMoney(summary.totalAmount) }}
          </div>
          <div class="stat-label">{{ reportType === 'purchase' ? '采购总额' : reportType === 'sales' ? '销售总额' : reportType === 'movement' ? '入库总量' : '库存总值' }}</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-success">
          <div class="stat-value" :title="reportType === 'movement' ? formatQuantity(summary.totalOut) : formatQuantity(summary.totalQuantity)">
            {{ reportType === 'movement' ? formatQuantity(summary.totalOut) : formatQuantity(summary.totalQuantity) }}
          </div>
          <div class="stat-label">{{ reportType === 'purchase' ? '采购数量' : reportType === 'sales' ? '销售数量' : reportType === 'movement' ? '出库总量' : '库存数量' }}</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-warning">
          <div class="stat-value" :title="String(reportType === 'movement' ? summary.transCount : (summary.orderCount || 0))">
            {{ reportType === 'movement' ? (summary.transCount || 0) : (summary.orderCount || 0) }}
          </div>
          <div class="stat-label">{{ reportType === 'purchase' ? '入库单数' : reportType === 'sales' ? '出库单数' : reportType === 'movement' ? '异动次数' : '物料种类' }}</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-info">
          <div class="stat-value" :title="reportType === 'profit' ? formatMoney(summary.profit) : reportType === 'movement' ? String(summary.abnormalCount || 0) : formatMoney(summary.avgPrice)">
            {{ reportType === 'profit' ? formatMoney(summary.profit) : reportType === 'movement' ? (summary.abnormalCount || 0) : formatMoney(summary.avgPrice) }}
          </div>
          <div class="stat-label">{{ reportType === 'profit' ? '毛利润' : reportType === 'movement' ? '异常/重复次数' : '平均单价' }}</div>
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
        <el-table-column v-if="reportType === 'turnover' || reportType === 'movement'" prop="itemName" label="物料名称" min-width="140" />
        <el-table-column v-if="reportType === 'movement'" prop="itemType" label="物料类型" width="100">
          <template #default="{ row }">
            <el-tag :type="row.itemType === 'MATERIAL' ? 'primary' : 'success'" size="small">{{ itemTypeName(row.itemType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="itemName" :label="reportType === 'purchase' ? '原料名称' : '产品名称'" min-width="140" v-if="reportType !== 'turnover' && reportType !== 'movement'" />
        <template v-if="reportType === 'movement'">
          <el-table-column prop="inQty" label="入库量" width="110">
            <template #default="{ row }"><span class="text-success">{{ formatQuantity(row.inQty) }}</span></template>
          </el-table-column>
          <el-table-column prop="outQty" label="出库量" width="110">
            <template #default="{ row }"><span class="text-danger">{{ formatQuantity(row.outQty) }}</span></template>
          </el-table-column>
          <el-table-column prop="adjustQty" label="调整量" width="110">
            <template #default="{ row }">{{ formatQuantity(row.adjustQty) }}</template>
          </el-table-column>
          <el-table-column prop="netQty" label="净变动" width="110">
            <template #default="{ row }">
              <span :class="{ 'text-success': row.netQty > 0, 'text-danger': row.netQty < 0 }">{{ formatQuantity(row.netQty) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="transCount" label="异动次数" width="100" />
          <el-table-column prop="abnormalCount" label="异常/重复" width="100">
            <template #default="{ row }">
              <el-tag v-if="row.abnormalCount > 0" type="danger" size="small">{{ row.abnormalCount }}</el-tag>
              <span v-else>0</span>
            </template>
          </el-table-column>
        </template>
        <el-table-column v-if="reportType !== 'movement'" prop="quantity" label="数量" width="120">
          <template #default="{ row }">{{ formatQuantity(row.quantity) }}</template>
        </el-table-column>
        <el-table-column v-if="reportType !== 'movement'" prop="amount" label="金额" width="140" >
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
import { getPurchaseReport, getSalesReport, getTurnoverReport, getProfitReport, getStockMovementReport, exportStockMovementReport } from '@/api/system'
import { getAllSuppliers, getAllMaterials } from '@/api/material'
import { getAllCustomers, getAllProducts } from '@/api/product'
import { getAllWarehouses, getTransactionOperators } from '@/api/inventory'
import { formatMoney, formatQuantity, itemTypeName, downloadBlob } from '@/utils'
import { ElMessage } from 'element-plus'

const reportType = ref('purchase')
const dateRange = ref([])
const queryForm = reactive({ supplierId: null, customerId: null, itemType: '', itemId: null, warehouseId: null, bizType: '', operatorId: null, startDate: '', endDate: '' })
const loading = ref(false)
const tableData = ref([])
const summary = ref({ totalAmount: 0, totalQuantity: 0, orderCount: 0, avgPrice: 0, profit: 0, totalIn: 0, totalOut: 0, transCount: 0, abnormalCount: 0 })
const suppliers = ref([])
const customers = ref([])
const warehouses = ref([])
const operators = ref([])
const itemOptions = ref([])
const materialOptions = ref([])
const productOptions = ref([])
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
  const [s, c, w, m, p, o] = await Promise.all([getAllSuppliers(), getAllCustomers(), getAllWarehouses(), getAllMaterials(), getAllProducts(), getTransactionOperators()])
  suppliers.value = s || []
  customers.value = c || []
  warehouses.value = w || []
  operators.value = o || []
  materialOptions.value = (m || []).map(x => ({ id: x.id, name: `${x.materialCode} - ${x.materialName}` }))
  productOptions.value = (p || []).map(x => ({ id: x.id, name: `${x.productCode} - ${x.productName}` }))
  handleItemTypeChange('')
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
  queryForm.itemId = null
  queryForm.warehouseId = null
  queryForm.bizType = ''
  queryForm.operatorId = null
  handleItemTypeChange('')
  fetchReport()
}

// 物料下拉按物料类型联动
const handleItemTypeChange = (type) => {
  queryForm.itemId = null
  if (type === 'MATERIAL') itemOptions.value = materialOptions.value
  else if (type === 'PRODUCT') itemOptions.value = productOptions.value
  else itemOptions.value = [...materialOptions.value, ...productOptions.value]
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
      case 'movement': res = await getStockMovementReport(queryForm); break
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
      legend: { data: ['入库量', '出库量', '调整量'] },
      xAxis: { type: 'category', data: data.map(d => d.date) },
      yAxis: { type: 'value' },
      series: [
        { name: '入库量', type: 'line', smooth: true, data: data.map(d => d.inQty), areaStyle: { opacity: 0.2 } },
        { name: '出库量', type: 'line', smooth: true, data: data.map(d => d.outQty), areaStyle: { opacity: 0.2 } },
        { name: '调整量', type: 'line', smooth: true, data: data.map(d => d.adjustQty) }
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
    if (['quantity', 'amount', 'cost', 'profit', 'inQty', 'outQty', 'adjustQty', 'netQty', 'transCount', 'abnormalCount'].includes(col.property)) {
      sums[index] = data.reduce((sum, row) => sum + (Number(row[col.property]) || 0), 0).toFixed(2)
    } else { sums[index] = '' }
  })
  return sums
}

const handleExport = async () => {
  if (reportType.value !== 'movement') {
    ElMessage.info('导出功能开发中')
    return
  }
  // 与查询保持同一口径：同步时间范围筛选后导出
  const params = { ...queryForm }
  if (dateRange.value?.length === 2) {
    params.startDate = dateRange.value[0]
    params.endDate = dateRange.value[1]
  } else {
    params.startDate = ''
    params.endDate = ''
  }
  try {
    const blob = await exportStockMovementReport(params)
    downloadBlob(blob, `库存异动分析_${new Date().toISOString().slice(0, 10)}.xlsx`)
  } catch {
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
