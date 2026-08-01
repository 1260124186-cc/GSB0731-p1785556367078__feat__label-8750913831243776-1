<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :model="queryForm" inline @submit.prevent="handleSearch">
        <el-form-item label="物料类型">
          <el-select v-model="queryForm.itemType" placeholder="请选择" clearable style="width: 130px">
            <el-option label="原料" value="MATERIAL" />
            <el-option label="产品" value="PRODUCT" />
          </el-select>
        </el-form-item>
        <el-form-item label="仓库">
          <el-select v-model="queryForm.warehouseId" placeholder="请选择" clearable style="width: 150px">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="规格">
          <el-input v-model="queryForm.spec" placeholder="规格" clearable style="width: 140px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="供应商">
          <el-select v-model="queryForm.supplierId" placeholder="全部" clearable filterable style="width: 160px">
            <el-option v-for="item in suppliers" :key="item.id" :label="item.supplierName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="入库时间">
          <el-date-picker v-model="dateRange" type="daterange" range-separator="至" start-placeholder="开始" end-placeholder="结束" value-format="YYYY-MM-DD" style="width: 240px" />
        </el-form-item>
        <el-form-item label="有效状态">
          <el-select v-model="queryForm.batchStatus" placeholder="全部" clearable style="width: 120px">
            <el-option label="正常" value="NORMAL" />
            <el-option label="临期" value="NEAR_EXPIRY" />
            <el-option label="已过期" value="EXPIRED" />
            <el-option label="已耗尽" value="DEPLETED" />
          </el-select>
        </el-form-item>
        <el-form-item label="批次号">
          <el-input v-model="queryForm.keyword" placeholder="批次号" clearable style="width: 150px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item class="search-btn-group">
          <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card" style="padding: 0">
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="itemType" label="类型" width="70">
          <template #default="{ row }">
            <el-tag :type="row.itemType === 'MATERIAL' ? 'primary' : 'success'" size="small">{{ row.itemType === 'MATERIAL' ? '原料' : '产品' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="itemCode" label="编号" width="110" />
        <el-table-column prop="itemName" label="名称" min-width="130" />
        <el-table-column prop="warehouseName" label="仓库" width="110" />
        <el-table-column prop="storageLocation" label="库位" width="90" />
        <el-table-column prop="batchNo" label="批次号" width="140" />
        <el-table-column prop="quantity" label="当前数量" width="120">
          <template #default="{ row }">{{ formatQuantity(row.quantity) }} {{ row.unit }}</template>
        </el-table-column>
        <el-table-column prop="expiryDate" label="过期日期" width="110">
          <template #default="{ row }">{{ row.expiryDate ? formatDate(row.expiryDate) : '--' }}</template>
        </el-table-column>
        <el-table-column prop="batchStatus" label="批次状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getBatchStatusTagType(resolveBatchStatus(row))" size="small">{{ getBatchStatusName(resolveBatchStatus(row)) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button class="table-btn table-btn-primary" @click="handleTrace(row)">追踪</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-container">
        <el-pagination v-model:current-page="queryForm.current" v-model:page-size="queryForm.size" :page-sizes="[10, 20, 50]" :total="total" layout="total, sizes, prev, pager, next" @size-change="fetchData" @current-change="fetchData" />
      </div>
    </div>

    <!-- 批次追踪详情 -->
    <el-dialog v-model="traceVisible" title="批次追踪" width="860px" v-loading="traceLoading">
      <el-descriptions :column="3" border size="small">
        <el-descriptions-item label="物料名称">{{ trace.itemName }}</el-descriptions-item>
        <el-descriptions-item label="批次号">{{ trace.batchNo }}</el-descriptions-item>
        <el-descriptions-item label="批次状态">
          <el-tag :type="getBatchStatusTagType(trace.batchStatus)" size="small">{{ getBatchStatusName(trace.batchStatus) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="规格">{{ trace.spec || '--' }}</el-descriptions-item>
        <el-descriptions-item label="供应商">{{ trace.supplierName || '--' }}</el-descriptions-item>
        <el-descriptions-item label="首次入库">{{ trace.firstEntryDate ? formatDate(trace.firstEntryDate) : '--' }}</el-descriptions-item>
        <el-descriptions-item label="累计入库">{{ formatQuantity(trace.totalInQuantity) }} {{ trace.unit }}</el-descriptions-item>
        <el-descriptions-item label="累计出库">{{ formatQuantity(trace.totalOutQuantity) }} {{ trace.unit }}</el-descriptions-item>
        <el-descriptions-item label="当前库存">{{ formatQuantity(trace.currentQuantity) }} {{ trace.unit }}</el-descriptions-item>
        <el-descriptions-item label="过期日期">{{ trace.expiryDate ? formatDate(trace.expiryDate) : '--' }}</el-descriptions-item>
        <el-descriptions-item label="预警状态">
          <el-tag :type="trace.hasAlert ? 'danger' : 'success'" size="small">{{ trace.hasAlert ? '存在未处理预警' : '无预警' }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="异常状态">
          <el-tag :type="trace.hasAnomaly ? 'warning' : 'success'" size="small">{{ trace.hasAnomaly ? '存在异常异动' : '正常' }}</el-tag>
        </el-descriptions-item>
      </el-descriptions>

      <div class="card-title" style="margin: 16px 0 8px">异动链路（入库 / 出库 / 调整）</div>
      <el-table :data="trace.movements || []" stripe max-height="260" size="small">
        <el-table-column prop="movementTime" label="时间" width="150">
          <template #default="{ row }">{{ formatDateTime(row.movementTime) }}</template>
        </el-table-column>
        <el-table-column prop="movementType" label="异动类型" width="100">
          <template #default="{ row }">{{ getMovementTypeName(row.movementType) }}</template>
        </el-table-column>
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
        <el-table-column prop="sourceNo" label="来源单号" min-width="140" />
        <el-table-column prop="anomalyType" label="异常" width="90">
          <template #default="{ row }">
            <el-tag :type="row.anomalyType === 'NORMAL' ? 'success' : 'danger'" size="small">{{ getAnomalyName(row.anomalyType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="operatorName" label="操作人" width="90" />
      </el-table>

      <div class="card-title" style="margin: 16px 0 8px">当前库存分布</div>
      <el-table :data="trace.distribution || []" stripe max-height="180" size="small">
        <el-table-column prop="warehouseName" label="仓库" min-width="120" />
        <el-table-column prop="storageLocation" label="库位" width="110" />
        <el-table-column prop="quantity" label="数量" width="120">
          <template #default="{ row }">{{ formatQuantity(row.quantity) }} {{ row.unit }}</template>
        </el-table-column>
        <el-table-column prop="expiryDate" label="过期日期" width="120">
          <template #default="{ row }">{{ row.expiryDate ? formatDate(row.expiryDate) : '--' }}</template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
import { Search, Refresh } from '@element-plus/icons-vue'
import { getInventory, getAllWarehouses, getBatchTrace } from '@/api/inventory'
import { getAllSuppliers } from '@/api/material'
import { formatDate, formatDateTime, formatQuantity } from '@/utils'
import { useRoute } from 'vue-router'

const route = useRoute()
const queryForm = reactive({ current: 1, size: 10, itemType: '', warehouseId: null, keyword: '', spec: '', supplierId: null, batchStatus: '', startDate: '', endDate: '' })
const dateRange = ref([])
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const warehouses = ref([])
const suppliers = ref([])

const traceVisible = ref(false)
const traceLoading = ref(false)
const trace = ref({})

const getMovementTypeName = (type) => ({ ENTRY: '入库', OUTBOUND: '出库', ADJUST: '人工调整', CHECK_DIFF: '盘点差异' }[type] || type)
const getAnomalyName = (type) => ({ NORMAL: '正常', ABNORMAL_FLUCTUATION: '异常波动', DUPLICATE_OP: '重复操作' }[type] || type)
const getBatchStatusName = (status) => ({ NORMAL: '正常', NEAR_EXPIRY: '临期', EXPIRED: '已过期', DEPLETED: '已耗尽' }[status] || status || '正常')
const getBatchStatusTagType = (status) => ({ NORMAL: 'success', NEAR_EXPIRY: 'warning', EXPIRED: 'danger', DEPLETED: 'info' }[status] || 'success')

// 列表行的批次状态（由数量+剩余天数推导，与后端口径一致）
const resolveBatchStatus = (row) => {
  if (row.quantity == null || Number(row.quantity) <= 0) return 'DEPLETED'
  if (row.daysToExpiry != null) {
    if (row.daysToExpiry < 0) return 'EXPIRED'
    if (row.daysToExpiry <= 30) return 'NEAR_EXPIRY'
  }
  return 'NORMAL'
}

onMounted(() => {
  if (route.query.itemType) queryForm.itemType = route.query.itemType
  if (route.query.keyword) queryForm.keyword = route.query.keyword
  fetchData()
  fetchWarehouses()
  fetchSuppliers()
})

const fetchData = async () => {
  loading.value = true
  try {
    if (dateRange.value?.length === 2) {
      queryForm.startDate = dateRange.value[0]
      queryForm.endDate = dateRange.value[1]
    } else {
      queryForm.startDate = ''
      queryForm.endDate = ''
    }
    const res = await getInventory(queryForm)
    tableData.value = res.records || []
    total.value = res.total || 0
  } finally { loading.value = false }
}
const fetchWarehouses = async () => { warehouses.value = await getAllWarehouses() || [] }
const fetchSuppliers = async () => { suppliers.value = await getAllSuppliers() || [] }
const handleSearch = () => { queryForm.current = 1; fetchData() }
const handleReset = () => {
  Object.assign(queryForm, { itemType: '', warehouseId: null, keyword: '', spec: '', supplierId: null, batchStatus: '', startDate: '', endDate: '' })
  dateRange.value = []
  handleSearch()
}

const handleTrace = async (row) => {
  traceVisible.value = true
  traceLoading.value = true
  trace.value = {}
  try {
    trace.value = await getBatchTrace({
      itemType: row.itemType,
      itemId: row.itemId,
      batchNo: row.batchNo,
      warehouseId: row.warehouseId,
      storageLocation: row.storageLocation
    }) || {}
  } finally {
    traceLoading.value = false
  }
}
</script>
