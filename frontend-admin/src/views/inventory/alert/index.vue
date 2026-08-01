<template>
  <div class="page-container">
    <el-row :gutter="16" class="stat-row mb-md">
      <el-col :xs="12" :sm="6">
        <div class="stat-card stat-card-danger">
          <div class="stat-value">{{ alertStats.totalUnhandled || 0 }}</div>
          <div class="stat-label">待处理预警</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="stat-card stat-card-critical">
          <div class="stat-value">{{ alertStats.criticalCount || 0 }}</div>
          <div class="stat-label">紧急预警</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="stat-card stat-card-warning">
          <div class="stat-value">{{ alertStats.lowStockCount || 0 }}</div>
          <div class="stat-label">库存不足</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="stat-card stat-card-info">
          <div class="stat-value">{{ alertStats.expiringCount || 0 }}</div>
          <div class="stat-label">即将过期</div>
        </div>
      </el-col>
    </el-row>

    <div class="search-form">
      <el-form :model="queryForm" inline @submit.prevent="handleSearch">
        <el-form-item label="预警类型">
          <el-select v-model="queryForm.alertType" placeholder="全部" clearable style="width: 130px">
            <el-option label="库存不足" value="LOW_STOCK" />
            <el-option label="库存超限" value="OVER_STOCK" />
            <el-option label="即将过期" value="EXPIRING" />
          </el-select>
        </el-form-item>
        <el-form-item label="预警级别">
          <el-select v-model="queryForm.alertLevel" placeholder="全部" clearable style="width: 110px">
            <el-option label="紧急" value="CRITICAL" />
            <el-option label="高" value="HIGH" />
            <el-option label="中" value="MEDIUM" />
            <el-option label="低" value="LOW" />
          </el-select>
        </el-form-item>
        <el-form-item label="处理状态">
          <el-select v-model="queryForm.handleStatus" placeholder="全部" clearable style="width: 120px">
            <el-option label="待处理" value="PENDING" />
            <el-option label="处理中" value="PROCESSING" />
            <el-option label="已解决" value="RESOLVED" />
            <el-option label="已忽略" value="IGNORED" />
          </el-select>
        </el-form-item>
        <el-form-item class="search-btn-group">
          <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
          <el-button type="warning" :icon="Bell" @click="handleTriggerCheck">手动检查</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card" style="padding: 0">
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="alertLevel" label="级别" width="80">
          <template #default="{ row }">
            <el-tag :type="getLevelType(row.alertLevel)" size="small">{{ getLevelName(row.alertLevel) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="alertType" label="预警类型" width="100">
          <template #default="{ row }">
            <el-tag :type="getAlertTagType(row.alertType)" size="small">{{ getAlertTypeName(row.alertType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="itemType" label="物料类型" width="80">
          <template #default="{ row }">{{ row.itemType === 'MATERIAL' ? '原料' : '产品' }}</template>
        </el-table-column>
        <el-table-column prop="itemName" label="物料名称" min-width="140" />
        <el-table-column prop="batchNo" label="批次号" width="130" />
        <el-table-column prop="warehouseName" label="仓库" width="100" />
        <el-table-column label="阈值/当前" width="130">
          <template #default="{ row }">
            <span v-if="row.thresholdValue != null">{{ formatQuantity(row.thresholdValue) }} / <b :class="{ 'text-danger': row.alertType === 'LOW_STOCK' }">{{ formatQuantity(row.currentValue) }}</b></span>
            <span v-else>--</span>
          </template>
        </el-table-column>
        <el-table-column prop="alertMessage" label="预警信息" min-width="200" show-overflow-tooltip />
        <el-table-column prop="alertTime" label="预警时间" width="160">
          <template #default="{ row }">{{ formatDateTime(row.alertTime) }}</template>
        </el-table-column>
        <el-table-column prop="handleStatus" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="getHandleStatusType(row.handleStatus)" size="small">{{ getHandleStatusName(row.handleStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.handleStatus === 'PENDING' || !row.isHandled" class="table-btn table-btn-primary" @click="handleProcess(row)">处理</el-button>
            <el-button v-else class="table-btn" @click="handleViewDetail(row)">详情</el-button>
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

    <el-dialog v-model="dialogVisible" title="处理预警" width="560px" destroy-on-close>
      <el-descriptions :column="2" border size="small" class="mb-md">
        <el-descriptions-item label="预警类型">{{ getAlertTypeName(currentAlert.alertType) }}</el-descriptions-item>
        <el-descriptions-item label="预警级别">
          <el-tag :type="getLevelType(currentAlert.alertLevel)" size="small">{{ getLevelName(currentAlert.alertLevel) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="物料" :span="2">{{ currentAlert.itemName }}</el-descriptions-item>
        <el-descriptions-item label="批次号">{{ currentAlert.batchNo || '--' }}</el-descriptions-item>
        <el-descriptions-item label="仓库">{{ currentAlert.warehouseName || '--' }}</el-descriptions-item>
        <el-descriptions-item label="预警信息" :span="2">{{ currentAlert.alertMessage }}</el-descriptions-item>
      </el-descriptions>
      <el-form :model="form" label-width="90px">
        <el-form-item label="处理状态">
          <el-select v-model="form.handleStatus" style="width: 100%">
            <el-option label="处理中" value="PROCESSING" />
            <el-option label="已解决" value="RESOLVED" />
            <el-option label="已忽略" value="IGNORED" />
          </el-select>
        </el-form-item>
        <el-form-item label="处理动作">
          <el-select v-model="form.handleAction" style="width: 100%">
            <el-option label="确认" value="CONFIRM" />
            <el-option label="补货" value="SUPPLEMENT" />
            <el-option label="调拨" value="TRANSFER" />
            <el-option label="报废" value="EXPIRE" />
            <el-option label="忽略" value="IGNORE" />
            <el-option label="其他" value="OTHER" />
          </el-select>
        </el-form-item>
        <el-form-item label="处理备注">
          <el-input v-model="form.handleRemark" type="textarea" :rows="3" placeholder="请输入处理备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">确认处理</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" title="预警详情与处理记录" size="50%">
      <div v-if="currentAlert.id">
        <el-descriptions :column="2" border size="small" class="mb-md">
          <el-descriptions-item label="预警类型">{{ getAlertTypeName(currentAlert.alertType) }}</el-descriptions-item>
          <el-descriptions-item label="预警级别">{{ getLevelName(currentAlert.alertLevel) }}</el-descriptions-item>
          <el-descriptions-item label="物料">{{ currentAlert.itemName }}</el-descriptions-item>
          <el-descriptions-item label="批次号">{{ currentAlert.batchNo || '--' }}</el-descriptions-item>
          <el-descriptions-item label="触发阈值">{{ formatQuantity(currentAlert.thresholdValue) }}</el-descriptions-item>
          <el-descriptions-item label="当前值">{{ formatQuantity(currentAlert.currentValue) }}</el-descriptions-item>
          <el-descriptions-item label="预警时间" :span="2">{{ formatDateTime(currentAlert.alertTime) }}</el-descriptions-item>
          <el-descriptions-item label="预警信息" :span="2">{{ currentAlert.alertMessage }}</el-descriptions-item>
        </el-descriptions>
        <div class="card-header mb-sm"><span class="card-title">处理记录</span></div>
        <el-timeline>
          <el-timeline-item v-for="record in handleRecords" :key="record.id"
                            :timestamp="formatDateTime(record.handleTime)" placement="top">
            <el-card shadow="never">
              <p><b>{{ record.handlerName || '系统' }}</b>
                <el-tag size="small" class="ml-2">{{ getHandleStatusName(record.handleStatus) }}</el-tag>
                <el-tag size="small" type="info" class="ml-2">{{ getActionName(record.handleAction) }}</el-tag>
              </p>
              <p class="text-muted mt-1">{{ record.handleRemark || '无备注' }}</p>
            </el-card>
          </el-timeline-item>
        </el-timeline>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { Search, Refresh, Bell } from '@element-plus/icons-vue'
import { getInventoryAlerts, getInventoryAlertDetail, getAlertHandleRecords, handleInventoryAlert, triggerAlertCheck, getAlertStatistics } from '@/api/batch'
import { formatDateTime, formatQuantity } from '@/utils'
import { ElMessage } from 'element-plus'

const queryForm = reactive({ current: 1, size: 10, alertType: '', alertLevel: '', handleStatus: '' })
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const dialogVisible = ref(false)
const detailVisible = ref(false)
const submitLoading = ref(false)
const currentAlert = ref({})
const handleRecords = ref([])
const alertStats = ref({})
const form = reactive({ handleStatus: 'RESOLVED', handleAction: 'CONFIRM', handleRemark: '' })

const getAlertTypeName = (t) => ({ LOW_STOCK: '库存不足', OVER_STOCK: '库存超限', EXPIRING: '即将过期' }[t] || t)
const getAlertTagType = (t) => ({ LOW_STOCK: 'danger', OVER_STOCK: 'warning', EXPIRING: 'warning' }[t] || 'info')
const getLevelName = (l) => ({ CRITICAL: '紧急', HIGH: '高', MEDIUM: '中', LOW: '低' }[l] || '中')
const getLevelType = (l) => ({ CRITICAL: 'danger', HIGH: 'danger', MEDIUM: 'warning', LOW: 'info' }[l] || 'info')
const getHandleStatusName = (s) => ({ PENDING: '待处理', PROCESSING: '处理中', RESOLVED: '已解决', IGNORED: '已忽略' }[s] || s)
const getHandleStatusType = (s) => ({ PENDING: 'danger', PROCESSING: 'warning', RESOLVED: 'success', IGNORED: 'info' }[s] || 'info')
const getActionName = (a) => ({ CONFIRM: '确认', SUPPLEMENT: '补货', TRANSFER: '调拨', EXPIRE: '报废', IGNORE: '忽略', OTHER: '其他' }[a] || a || '--')

onMounted(() => { fetchData(); fetchStats() })

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getInventoryAlerts(queryForm)
    tableData.value = res.records || []
    total.value = res.total || 0
  } finally { loading.value = false }
}

const fetchStats = async () => {
  try { alertStats.value = await getAlertStatistics() || {} } catch (e) { /* ignore */ }
}

const handleSearch = () => { queryForm.current = 1; fetchData() }
const handleReset = () => {
  Object.assign(queryForm, { current: 1, size: 10, alertType: '', alertLevel: '', handleStatus: '' })
  handleSearch()
}

const handleProcess = (row) => {
  currentAlert.value = row
  Object.assign(form, { handleStatus: 'RESOLVED', handleAction: 'CONFIRM', handleRemark: '' })
  dialogVisible.value = true
}

const handleViewDetail = async (row) => {
  currentAlert.value = row
  detailVisible.value = true
  try {
    const [detail, records] = await Promise.all([
      getInventoryAlertDetail(row.id),
      getAlertHandleRecords(row.id)
    ])
    currentAlert.value = detail || row
    handleRecords.value = records || []
  } catch (e) { console.error(e) }
}

const handleSubmit = async () => {
  submitLoading.value = true
  try {
    await handleInventoryAlert(currentAlert.value.id, form)
    ElMessage.success('处理成功')
    dialogVisible.value = false
    fetchData()
    fetchStats()
  } finally { submitLoading.value = false }
}

const handleTriggerCheck = async () => {
  try {
    const res = await triggerAlertCheck()
    ElMessage.success(`检查完成，新增 ${res.newAlerts || 0} 条预警`)
    fetchData()
    fetchStats()
  } catch (e) { /* ignore */ }
}
</script>

<style scoped>
.stat-row .el-col { margin-bottom: 16px }
.stat-card {
  background: #fff; border-radius: 8px; padding: 20px; text-align: center;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
}
.stat-card-danger { border-top: 3px solid #f56c6c }
.stat-card-critical { border-top: 3px solid #ad2e2e }
.stat-card-warning { border-top: 3px solid #e6a23c }
.stat-card-info { border-top: 3px solid #909399 }
.stat-value { font-size: 24px; font-weight: bold; margin-bottom: 8px }
.stat-card-danger .stat-value { color: #f56c6c }
.stat-card-critical .stat-value { color: #ad2e2e }
.stat-card-warning .stat-value { color: #e6a23c }
.stat-card-info .stat-value { color: #909399 }
.stat-label { color: #909399; font-size: 13px }
.mb-md { margin-bottom: 16px }
.mb-sm { margin-bottom: 8px }
.ml-2 { margin-left: 8px }
.mt-1 { margin-top: 4px }
</style>
