<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :model="queryForm" inline @submit.prevent="handleSearch">
        <el-form-item label="物料类型">
          <el-select v-model="queryForm.itemType" placeholder="全部" clearable style="width: 120px">
            <el-option label="原料" value="MATERIAL" />
            <el-option label="产品" value="PRODUCT" />
          </el-select>
        </el-form-item>
        <el-form-item label="仓库">
          <el-select v-model="queryForm.warehouseId" placeholder="全部" clearable style="width: 150px">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="批次状态">
          <el-select v-model="queryForm.batchStatus" placeholder="全部" clearable style="width: 120px">
            <el-option label="正常" value="ACTIVE" />
            <el-option label="冻结" value="FROZEN" />
            <el-option label="耗尽" value="EXHAUSTED" />
            <el-option label="过期" value="EXPIRED" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键字">
          <el-input v-model="queryForm.keyword" placeholder="批次号/物料名称" clearable style="width: 180px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item class="search-btn-group">
          <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card" style="padding: 0">
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="batchNo" label="批次号" width="140" />
        <el-table-column prop="itemType" label="类型" width="70">
          <template #default="{ row }">
            <el-tag :type="row.itemType === 'MATERIAL' ? 'primary' : 'success'" size="small">
              {{ row.itemType === 'MATERIAL' ? '原料' : '产品' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="itemCode" label="物料编号" width="110" />
        <el-table-column prop="itemName" label="物料名称" min-width="140" />
        <el-table-column prop="warehouseName" label="仓库" width="110" />
        <el-table-column prop="storageLocation" label="库位" width="90" />
        <el-table-column prop="supplierName" label="供应商" min-width="120" show-overflow-tooltip />
        <el-table-column label="初始/当前数量" width="150">
          <template #default="{ row }">
            <span>{{ formatQuantity(row.initialQuantity) }} / <b>{{ formatQuantity(row.currentQuantity) }}</b> {{ row.unit }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="batchStatus" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.batchStatus)" size="small">{{ getStatusName(row.batchStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="daysToExpiry" label="剩余保质期" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.daysToExpiry !== null && row.daysToExpiry !== undefined"
                    :type="row.daysToExpiry <= 30 ? 'danger' : row.daysToExpiry <= 90 ? 'warning' : 'success'" size="small">
              {{ row.daysToExpiry }}天
            </el-tag>
            <span v-else>--</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button class="table-btn table-btn-primary" @click="handleDetail(row)">追踪</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-container">
        <el-pagination v-model:current-page="queryForm.current" v-model:page-size="queryForm.size"
                       :page-sizes="[10, 20, 50]" :total="total"
                       layout="total, sizes, prev, pager, next"
                       @size-change="fetchData" @current-change="fetchData" />
      </div>
    </div>

    <el-drawer v-model="drawerVisible" title="批次追踪详情" size="70%" destroy-on-close>
      <div v-if="currentBatch" class="batch-detail">
        <el-descriptions :column="3" border size="small" class="mb-md">
          <el-descriptions-item label="批次号">{{ currentBatch.batchNo }}</el-descriptions-item>
          <el-descriptions-item label="物料编号">{{ currentBatch.itemCode }}</el-descriptions-item>
          <el-descriptions-item label="物料名称">{{ currentBatch.itemName }}</el-descriptions-item>
          <el-descriptions-item label="仓库">{{ currentBatch.warehouseName }}</el-descriptions-item>
          <el-descriptions-item label="库位">{{ currentBatch.storageLocation }}</el-descriptions-item>
          <el-descriptions-item label="供应商">{{ currentBatch.supplierName || '--' }}</el-descriptions-item>
          <el-descriptions-item label="初始数量">{{ formatQuantity(currentBatch.initialQuantity) }} {{ currentBatch.unit }}</el-descriptions-item>
          <el-descriptions-item label="当前数量"><b style="color:#409eff">{{ formatQuantity(currentBatch.currentQuantity) }} {{ currentBatch.unit }}</b></el-descriptions-item>
          <el-descriptions-item label="批次状态">
            <el-tag :type="getStatusType(currentBatch.batchStatus)" size="small">{{ getStatusName(currentBatch.batchStatus) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="来源类型">{{ getSourceTypeName(currentBatch.sourceType) }}</el-descriptions-item>
          <el-descriptions-item label="来源单号">{{ currentBatch.sourceNo || '--' }}</el-descriptions-item>
          <el-descriptions-item label="单价">{{ formatMoney(currentBatch.unitPrice) }}</el-descriptions-item>
        </el-descriptions>

        <div class="card-header mb-sm">
          <span class="card-title">异动流水链路</span>
        </div>
        <el-table :data="transactions" stripe size="small" max-height="400">
          <el-table-column prop="transactionTime" label="时间" width="160">
            <template #default="{ row }">{{ formatDateTime(row.transactionTime) }}</template>
          </el-table-column>
          <el-table-column prop="transactionType" label="异动类型" width="130">
            <template #default="{ row }">
              <el-tag :type="row.direction === 'IN' ? 'success' : 'warning'" size="small">
                {{ getTxnTypeName(row.transactionType) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="direction" label="方向" width="70">
            <template #default="{ row }">
              <span :style="{ color: row.direction === 'IN' ? '#67c23a' : '#e6a23c' }">
                {{ row.direction === 'IN' ? '入库' : '出库' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column prop="quantity" label="数量" width="100" />
          <el-table-column label="变动前/后" width="160">
            <template #default="{ row }">
              {{ formatQuantity(row.beforeQuantity) }} → <b>{{ formatQuantity(row.afterQuantity) }}</b>
            </template>
          </el-table-column>
          <el-table-column prop="sourceNo" label="来源单号" width="140" />
          <el-table-column prop="warehouseName" label="仓库" width="100" />
          <el-table-column prop="operatorName" label="操作人" width="90" />
          <el-table-column prop="isAbnormal" label="异常" width="80">
            <template #default="{ row }">
              <el-tag v-if="row.isAbnormal === 1" type="danger" size="small">{{ getAbnormalTypeName(row.abnormalType) }}</el-tag>
              <span v-else class="text-muted">正常</span>
            </template>
          </el-table-column>
          <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
        </el-table>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { Search, Refresh } from '@element-plus/icons-vue'
import { getBatches, getBatchDetail, getBatchTransactions } from '@/api/batch'
import { getAllWarehouses } from '@/api/inventory'
import { formatDate, formatDateTime, formatMoney, formatQuantity } from '@/utils'
import { useRoute } from 'vue-router'

const route = useRoute()
const queryForm = reactive({ current: 1, size: 10, itemType: '', warehouseId: null, batchStatus: '', keyword: '' })
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const warehouses = ref([])
const drawerVisible = ref(false)
const currentBatch = ref(null)
const transactions = ref([])

onMounted(() => {
  if (route.query.keyword) queryForm.keyword = route.query.keyword
  if (route.query.itemType) queryForm.itemType = route.query.itemType
  fetchData(); fetchWarehouses()
})

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getBatches(queryForm)
    tableData.value = res.records || []
    total.value = res.total || 0
  } finally { loading.value = false }
}
const fetchWarehouses = async () => { warehouses.value = await getAllWarehouses() || [] }
const handleSearch = () => { queryForm.current = 1; fetchData() }
const handleReset = () => {
  Object.assign(queryForm, { current: 1, size: 10, itemType: '', warehouseId: null, batchStatus: '', keyword: '' })
  handleSearch()
}

const handleDetail = async (row) => {
  currentBatch.value = row
  transactions.value = []
  drawerVisible.value = true
  try {
    const [detail, txns] = await Promise.all([
      getBatchDetail(row.batchNo),
      getBatchTransactions(row.batchNo)
    ])
    currentBatch.value = detail || row
    transactions.value = txns || []
  } catch (e) {
    console.error(e)
  }
}

const getStatusType = (s) => ({ ACTIVE: 'success', FROZEN: 'warning', EXHAUSTED: 'info', EXPIRED: 'danger' }[s] || 'info')
const getStatusName = (s) => ({ ACTIVE: '正常', FROZEN: '冻结', EXHAUSTED: '耗尽', EXPIRED: '过期' }[s] || s)
const getSourceTypeName = (t) => ({
  MATERIAL_ENTRY: '原料入库', PRODUCT_INBOUND: '产品入库',
  INVENTORY_ADJUST: '库存调整', INVENTORY_CHECK: '盘点调整'
}[t] || t || '--')
const getTxnTypeName = (t) => ({
  MATERIAL_IN: '原料入库', PRODUCT_OUT: '产品出库',
  INVENTORY_ADJUST_IN: '调整入库', INVENTORY_ADJUST_OUT: '调整出库',
  INVENTORY_CHECK: '盘点调整', BATCH_TRANSFER: '批次调拨'
}[t] || t)
const getAbnormalTypeName = (t) => ({
  REPEAT_OPERATION: '重复操作', LARGE_FLUCTUATION: '大幅波动',
  NEGATIVE_STOCK: '负库存', UNUSUAL_TIME: '非工作时间'
}[t] || '异常')
</script>
