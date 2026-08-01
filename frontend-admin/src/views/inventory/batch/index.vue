<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :model="queryForm" inline @submit.prevent="handleSearch">
        <el-form-item label="入库时间">
          <el-date-picker v-model="dateRange" type="daterange" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" value-format="YYYY-MM-DD" style="width: 240px" />
        </el-form-item>
        <el-form-item label="物料类型">
          <el-select v-model="queryForm.itemType" placeholder="全部" clearable style="width: 110px">
            <el-option label="原料" value="MATERIAL" />
            <el-option label="产品" value="PRODUCT" />
          </el-select>
        </el-form-item>
        <el-form-item label="批次状态">
          <el-select v-model="queryForm.batchStatus" placeholder="全部" clearable style="width: 120px">
            <el-option label="正常" value="NORMAL" />
            <el-option label="已耗尽" value="CONSUMED" />
            <el-option label="已过期" value="EXPIRED" />
            <el-option label="冻结" value="FROZEN" />
          </el-select>
        </el-form-item>
        <el-form-item label="仓库">
          <el-select v-model="queryForm.warehouseId" placeholder="全部" clearable filterable style="width: 140px">
            <el-option v-for="w in warehouses" :key="w.id" :label="w.warehouseName" :value="w.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="供应商">
          <el-select v-model="queryForm.supplierId" placeholder="全部" clearable filterable style="width: 160px">
            <el-option v-for="s in suppliers" :key="s.id" :label="s.supplierName" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键字">
          <el-input v-model="queryForm.keyword" placeholder="批次号/物料名称" clearable style="width: 160px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item class="search-btn-group">
          <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card" style="padding: 0">
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="batchNo" label="批次号" width="150" />
        <el-table-column prop="itemType" label="类型" width="70">
          <template #default="{ row }">
            <el-tag :type="row.itemType === 'MATERIAL' ? 'primary' : 'success'" size="small">{{ row.itemType === 'MATERIAL' ? '原料' : '产品' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="itemCode" label="物料编号" width="120" />
        <el-table-column prop="itemName" label="物料名称" min-width="150" />
        <el-table-column prop="specification" label="规格" min-width="130" show-overflow-tooltip />
        <el-table-column prop="supplierName" label="供应商" min-width="130" />
        <el-table-column prop="warehouseName" label="仓库" width="110" />
        <el-table-column prop="batchStatus" label="批次状态" width="90">
          <template #default="{ row }">
            <el-tag :type="batchStatusType(row.batchStatus)" size="small">{{ batchStatusName(row.batchStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="currentQuantity" label="当前结存" width="110">
          <template #default="{ row }">{{ formatQuantity(row.currentQuantity) }}</template>
        </el-table-column>
        <el-table-column prop="totalInQuantity" label="累计入库" width="110">
          <template #default="{ row }">{{ formatQuantity(row.totalInQuantity) }}</template>
        </el-table-column>
        <el-table-column prop="totalOutQuantity" label="累计出库" width="110">
          <template #default="{ row }">{{ formatQuantity(row.totalOutQuantity) }}</template>
        </el-table-column>
        <el-table-column prop="expiryDate" label="过期日期" width="110">
          <template #default="{ row }">{{ row.expiryDate ? formatDate(row.expiryDate) : '--' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button class="table-btn table-btn-primary" @click="handleTrace(row)">追踪</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-container">
        <el-pagination v-model:current-page="queryForm.current" v-model:page-size="queryForm.size" :page-sizes="[10, 20, 50]" :total="total" layout="total, sizes, prev, pager, next, jumper" @size-change="fetchData" @current-change="fetchData" />
      </div>
    </div>

    <!-- 批次追踪弹窗 -->
    <el-dialog v-model="traceVisible" :title="`批次追踪 - ${currentBatch?.batchNo || ''}`" width="900px" top="5vh" destroy-on-close>
      <div v-if="currentBatch" class="trace-container">
        <el-descriptions :column="3" border size="small" class="mb-md">
          <el-descriptions-item label="批次号">{{ currentBatch.batchNo }}</el-descriptions-item>
          <el-descriptions-item label="物料">{{ currentBatch.itemName }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="batchStatusType(currentBatch.batchStatus)" size="small">{{ batchStatusName(currentBatch.batchStatus) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="供应商">{{ currentBatch.supplierName || '--' }}</el-descriptions-item>
          <el-descriptions-item label="仓库">{{ currentBatch.warehouseName || '--' }}</el-descriptions-item>
          <el-descriptions-item label="来源入库单">{{ currentBatch.sourceEntryNo || '--' }}</el-descriptions-item>
          <el-descriptions-item label="累计入库">{{ formatQuantity(traceData?.totalIn) }}</el-descriptions-item>
          <el-descriptions-item label="累计出库">{{ formatQuantity(traceData?.totalOut) }}</el-descriptions-item>
          <el-descriptions-item label="当前结存">
            <span class="text-primary" style="font-weight:600">{{ formatQuantity(traceData?.currentBalance) }}</span>
          </el-descriptions-item>
        </el-descriptions>

        <el-tabs v-model="activeTab">
          <el-tab-pane label="异动时间线" name="timeline">
            <el-table :data="traceData?.timeline || []" size="small" max-height="380">
              <el-table-column prop="occurrenceTime" label="时间" width="160">
                <template #default="{ row }">{{ formatDateTime(row.occurrenceTime) }}</template>
              </el-table-column>
              <el-table-column prop="bizType" label="业务类型" width="90">
                <template #default="{ row }">
                  <el-tag size="small" :type="row.direction === 'IN' ? 'success' : 'warning'">{{ bizTypeName(row.bizType) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="changeType" label="异动性质" width="90">
                <template #default="{ row }">
                  <el-tag size="small" :type="changeTagType(row.changeType)">{{ changeTypeName(row.changeType) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="direction" label="方向" width="70">
                <template #default="{ row }">
                  <span :class="row.direction === 'IN' ? 'text-success' : 'text-danger'">{{ row.direction === 'IN' ? '入库' : '出库' }}</span>
                </template>
              </el-table-column>
              <el-table-column prop="quantity" label="数量" width="100">
                <template #default="{ row }">{{ formatQuantity(row.quantity) }}</template>
              </el-table-column>
              <el-table-column prop="beforeQuantity" label="变动前" width="90" />
              <el-table-column prop="afterQuantity" label="变动后" width="90" />
              <el-table-column prop="relatedBillNo" label="关联单据" width="140" />
              <el-table-column prop="operatorName" label="操作人" width="90" />
              <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
            </el-table>
          </el-tab-pane>
          <el-tab-pane :label="`入库记录 (${traceData?.inboundRecords?.length || 0})`" name="inbound">
            <el-table :data="traceData?.inboundRecords || []" size="small" max-height="380">
              <el-table-column prop="occurrenceTime" label="时间" width="160"><template #default="{ row }">{{ formatDateTime(row.occurrenceTime) }}</template></el-table-column>
              <el-table-column prop="quantity" label="数量" width="100" />
              <el-table-column prop="warehouseName" label="仓库" width="110" />
              <el-table-column prop="relatedBillNo" label="入库单号" width="150" />
              <el-table-column prop="operatorName" label="操作人" width="90" />
              <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
            </el-table>
          </el-tab-pane>
          <el-tab-pane :label="`出库记录 (${traceData?.outboundRecords?.length || 0})`" name="outbound">
            <el-table :data="traceData?.outboundRecords || []" size="small" max-height="380">
              <el-table-column prop="occurrenceTime" label="时间" width="160"><template #default="{ row }">{{ formatDateTime(row.occurrenceTime) }}</template></el-table-column>
              <el-table-column prop="quantity" label="数量" width="100" />
              <el-table-column prop="warehouseName" label="仓库" width="110" />
              <el-table-column prop="relatedBillNo" label="出库单号" width="150" />
              <el-table-column prop="operatorName" label="操作人" width="90" />
              <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
            </el-table>
          </el-tab-pane>
          <el-tab-pane :label="`调整记录 (${traceData?.adjustRecords?.length || 0})`" name="adjust">
            <el-table :data="traceData?.adjustRecords || []" size="small" max-height="380">
              <el-table-column prop="occurrenceTime" label="时间" width="160"><template #default="{ row }">{{ formatDateTime(row.occurrenceTime) }}</template></el-table-column>
              <el-table-column prop="direction" label="方向" width="80"><template #default="{ row }">{{ row.direction === 'IN' ? '增加' : '减少' }}</template></el-table-column>
              <el-table-column prop="quantity" label="数量" width="100" />
              <el-table-column prop="relatedBillNo" label="关联单号" width="150" />
              <el-table-column prop="operatorName" label="操作人" width="90" />
              <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
            </el-table>
          </el-tab-pane>
          <el-tab-pane :label="`相关预警 (${traceData?.alerts?.length || 0})`" name="alerts">
            <el-table :data="traceData?.alerts || []" size="small" max-height="380">
              <el-table-column prop="alertTime" label="预警时间" width="160"><template #default="{ row }">{{ formatDateTime(row.alertTime) }}</template></el-table-column>
              <el-table-column prop="alertType" label="类型" width="100"><template #default="{ row }"><el-tag size="small" :type="alertTagType(row.alertType)">{{ alertTypeName(row.alertType) }}</el-tag></template></el-table-column>
              <el-table-column prop="alertLevel" label="级别" width="80"><template #default="{ row }"><el-tag size="small" :type="levelTagType(row.alertLevel)">{{ levelName(row.alertLevel) }}</el-tag></template></el-table-column>
              <el-table-column prop="alertMessage" label="预警信息" min-width="200" show-overflow-tooltip />
              <el-table-column prop="status" label="状态" width="90"><template #default="{ row }">{{ alertStatusName(row.status) }}</template></el-table-column>
            </el-table>
          </el-tab-pane>
          <el-tab-pane :label="`库存分布 (${traceData?.inventoryDistribution?.length || 0})`" name="inventory">
            <el-table :data="traceData?.inventoryDistribution || []" size="small" max-height="380">
              <el-table-column prop="warehouseName" label="仓库" width="130" />
              <el-table-column prop="storageLocation" label="库位" width="110" />
              <el-table-column prop="quantity" label="库存数量" width="120" />
              <el-table-column prop="avgCost" label="平均成本" width="110" />
              <el-table-column prop="totalValue" label="库存价值" width="120" />
            </el-table>
          </el-tab-pane>
        </el-tabs>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { Search, Refresh } from '@element-plus/icons-vue'
import { getBatches, getBatchTrace } from '@/api/trace'
import { getAllWarehouses } from '@/api/inventory'
import { getAllSuppliers } from '@/api/material'
import { formatDate, formatDateTime, formatQuantity } from '@/utils'
import { ElMessage } from 'element-plus'
import { useRoute } from 'vue-router'

const route = useRoute()
const queryForm = reactive({
  current: 1, size: 10, itemType: '', batchStatus: '', warehouseId: null,
  supplierId: null, keyword: '', startDate: '', endDate: ''
})
const dateRange = ref([])
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const warehouses = ref([])
const suppliers = ref([])
const traceVisible = ref(false)
const traceData = ref(null)
const currentBatch = ref(null)
const activeTab = ref('timeline')

onMounted(async () => {
  const [w, s] = await Promise.all([getAllWarehouses(), getAllSuppliers()])
  warehouses.value = w || []
  suppliers.value = s || []
  fetchData()
  // 支持从库存列表跳转自动打开追踪
  if (route.query.batchNo && route.query.itemType && route.query.itemId) {
    openTraceFromQuery()
  }
})

const openTraceFromQuery = async () => {
  const { batchNo, itemType, itemId } = route.query
  currentBatch.value = { batchNo, itemType, itemId: Number(itemId), itemName: route.query.itemName || '' }
  traceVisible.value = true
  activeTab.value = 'timeline'
  traceData.value = await getBatchTrace({ batchNo, itemType, itemId })
}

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
    const res = await getBatches(queryForm)
    tableData.value = res.records || []
    total.value = res.total || 0
  } finally {
    loading.value = false
  }
}
const handleSearch = () => { queryForm.current = 1; fetchData() }
const handleReset = () => {
  queryForm.itemType = ''; queryForm.batchStatus = ''; queryForm.warehouseId = null
  queryForm.supplierId = null; queryForm.keyword = ''; dateRange.value = []
  queryForm.startDate = ''; queryForm.endDate = ''
  handleSearch()
}

const handleTrace = async (row) => {
  currentBatch.value = row
  traceVisible.value = true
  activeTab.value = 'timeline'
  traceData.value = await getBatchTrace({ batchNo: row.batchNo, itemType: row.itemType, itemId: row.itemId })
}

const batchStatusName = (s) => ({ NORMAL: '正常', CONSUMED: '已耗尽', EXPIRED: '已过期', FROZEN: '冻结' }[s] || s)
const batchStatusType = (s) => ({ NORMAL: 'success', CONSUMED: 'info', EXPIRED: 'danger', FROZEN: 'warning' }[s] || 'info')
const bizTypeName = (t) => ({ INBOUND: '入库', OUTBOUND: '出库', ADJUST: '库存调整', CHECK: '盘点差异' }[t] || t)
const changeTypeName = (t) => ({ NORMAL: '正常', MANUAL: '人工调整', ABNORMAL: '异常波动', DUPLICATE: '重复操作' }[t] || t)
const changeTagType = (t) => ({ NORMAL: 'success', MANUAL: 'warning', ABNORMAL: 'danger', DUPLICATE: 'danger' }[t] || 'info')
const alertTypeName = (t) => ({ LOW_STOCK: '库存不足', OVER_STOCK: '库存超限', EXPIRING: '即将过期', ABNORMAL_MOVEMENT: '异常异动' }[t] || t)
const alertTagType = (t) => ({ LOW_STOCK: 'danger', OVER_STOCK: 'warning', EXPIRING: 'warning', ABNORMAL_MOVEMENT: 'danger' }[t] || 'info')
const levelName = (l) => ({ INFO: '提示', WARNING: '警告', CRITICAL: '严重' }[l] || l)
const levelTagType = (l) => ({ INFO: 'info', WARNING: 'warning', CRITICAL: 'danger' }[l] || 'info')
const alertStatusName = (s) => ({ PENDING: '待处理', PROCESSING: '处理中', RESOLVED: '已解决', IGNORED: '已忽略' }[s] || s)
</script>
