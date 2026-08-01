<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :model="queryForm" inline @submit.prevent="handleSearch">
        <el-form-item label="预警类型">
          <el-select v-model="queryForm.alertType" placeholder="请选择" clearable style="width: 150px">
            <el-option label="库存不足" value="LOW_STOCK" />
            <el-option label="库存超限" value="OVER_STOCK" />
            <el-option label="即将过期" value="EXPIRING" />
            <el-option label="接近阈值" value="NEAR_THRESHOLD" />
          </el-select>
        </el-form-item>
        <el-form-item label="预警级别">
          <el-select v-model="queryForm.alertLevel" placeholder="请选择" clearable style="width: 120px">
            <el-option label="提示" value="INFO" />
            <el-option label="警告" value="WARNING" />
            <el-option label="严重" value="CRITICAL" />
          </el-select>
        </el-form-item>
        <el-form-item label="处理状态">
          <el-select v-model="queryForm.handleStatus" placeholder="请选择" clearable style="width: 120px">
            <el-option label="待处理" value="PENDING" />
            <el-option label="处理中" value="PROCESSING" />
            <el-option label="已处理" value="RESOLVED" />
            <el-option label="已忽略" value="IGNORED" />
          </el-select>
        </el-form-item>
        <el-form-item class="search-btn-group">
          <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card" style="padding: 0">
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="alertType" label="预警类型" width="110">
          <template #default="{ row }">
            <el-tag :type="getAlertTagType(row.alertType)" size="small">{{ getAlertTypeName(row.alertType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="alertLevel" label="级别" width="80">
          <template #default="{ row }">
            <el-tag :type="getAlertLevelTagType(row.alertLevel)" size="small">{{ getAlertLevelName(row.alertLevel) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="alertSource" label="来源" width="90">
          <template #default="{ row }">{{ getAlertSourceName(row.alertSource) }}</template>
        </el-table-column>
        <el-table-column prop="itemType" label="物料类型" width="90">
          <template #default="{ row }">{{ row.itemType === 'MATERIAL' ? '原料' : '产品' }}</template>
        </el-table-column>
        <el-table-column prop="itemName" label="物料名称" min-width="130" />
        <el-table-column prop="alertMessage" label="预警信息" min-width="200" show-overflow-tooltip />
        <el-table-column prop="currentStock" label="当前库存" width="110">
          <template #default="{ row }">{{ row.currentStock !== null ? formatQuantity(row.currentStock) : '--' }}</template>
        </el-table-column>
        <el-table-column prop="threshold" label="阈值" width="100">
          <template #default="{ row }">{{ row.threshold !== null ? formatQuantity(row.threshold) : '--' }}</template>
        </el-table-column>
        <el-table-column prop="alertTime" label="预警时间" width="160">
          <template #default="{ row }">{{ formatDateTime(row.alertTime) }}</template>
        </el-table-column>
        <el-table-column prop="handleStatus" label="处理状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getHandleStatusTagType(row.handleStatus)" size="small">{{ getHandleStatusName(row.handleStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button v-if="!isFinished(row.handleStatus)" class="table-btn table-btn-primary" @click="handleProcess(row)">处理</el-button>
            <el-button class="table-btn table-btn-info" @click="handleView(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-container">
        <el-pagination v-model:current-page="queryForm.current" v-model:page-size="queryForm.size" :page-sizes="[10, 20, 50]" :total="total" layout="total, sizes, prev, pager, next" @size-change="fetchData" @current-change="fetchData" />
      </div>
    </div>

    <!-- 处理预警弹窗 -->
    <el-dialog v-model="dialogVisible" title="处理预警" width="500px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="预警信息">
          <span>{{ currentAlert.alertMessage }}</span>
        </el-form-item>
        <el-form-item label="处理状态">
          <el-select v-model="form.handleStatus" placeholder="请选择处理状态" style="width: 100%">
            <el-option label="处理中" value="PROCESSING" />
            <el-option label="已处理" value="RESOLVED" />
            <el-option label="已忽略" value="IGNORED" />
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

    <!-- 预警详情 + 处理记录时间线 -->
    <el-dialog v-model="detailVisible" title="预警详情" width="640px">
      <el-descriptions :column="2" border size="small">
        <el-descriptions-item label="预警类型">{{ getAlertTypeName(currentAlert.alertType) }}</el-descriptions-item>
        <el-descriptions-item label="预警级别">{{ getAlertLevelName(currentAlert.alertLevel) }}</el-descriptions-item>
        <el-descriptions-item label="预警来源">{{ getAlertSourceName(currentAlert.alertSource) }}</el-descriptions-item>
        <el-descriptions-item label="处理状态">{{ getHandleStatusName(currentAlert.handleStatus) }}</el-descriptions-item>
        <el-descriptions-item label="物料名称">{{ currentAlert.itemName }}</el-descriptions-item>
        <el-descriptions-item label="批次号">{{ currentAlert.batchNo || '--' }}</el-descriptions-item>
        <el-descriptions-item label="当前库存">{{ currentAlert.currentStock !== null ? formatQuantity(currentAlert.currentStock) : '--' }}</el-descriptions-item>
        <el-descriptions-item label="阈值">{{ currentAlert.threshold !== null ? formatQuantity(currentAlert.threshold) : '--' }}</el-descriptions-item>
        <el-descriptions-item label="触发条件" :span="2">{{ currentAlert.triggerCondition || '--' }}</el-descriptions-item>
        <el-descriptions-item label="预警信息" :span="2">{{ currentAlert.alertMessage }}</el-descriptions-item>
      </el-descriptions>

      <div class="card-title" style="margin: 16px 0 8px">处理记录</div>
      <el-timeline v-if="records.length">
        <el-timeline-item v-for="r in records" :key="r.id" :timestamp="formatDateTime(r.handleTime)" placement="top">
          <div>
            {{ getHandleStatusName(r.fromStatus) }} → <strong>{{ getHandleStatusName(r.toStatus) }}</strong>
            <span v-if="r.handlerName">（处理人：{{ r.handlerName }}）</span>
          </div>
          <div style="color: #909399">{{ r.handleRemark || '无备注' }}</div>
        </el-timeline-item>
      </el-timeline>
      <el-empty v-else description="暂无处理记录" :image-size="80" />
    </el-dialog>
  </div>
</template>

<script setup>
import { Search, Refresh } from '@element-plus/icons-vue'
import { getInventoryAlerts, handleInventoryAlert, getAlertRecords } from '@/api/inventory'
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
const records = ref([])
const form = reactive({ handleStatus: 'RESOLVED', handleRemark: '' })

const getAlertTypeName = (type) => ({ LOW_STOCK: '库存不足', OVER_STOCK: '库存超限', EXPIRING: '即将过期', NEAR_THRESHOLD: '接近阈值' }[type] || type)
const getAlertTagType = (type) => ({ LOW_STOCK: 'danger', OVER_STOCK: 'warning', EXPIRING: 'warning', NEAR_THRESHOLD: 'warning' }[type] || 'info')
const getAlertLevelName = (level) => ({ INFO: '提示', WARNING: '警告', CRITICAL: '严重' }[level] || level || '--')
const getAlertLevelTagType = (level) => ({ INFO: 'info', WARNING: 'warning', CRITICAL: 'danger' }[level] || 'info')
const getAlertSourceName = (source) => ({ SCHEDULED: '定时扫描', REALTIME: '实时触发', MANUAL: '手工' }[source] || source || '--')
const getHandleStatusName = (status) => ({ PENDING: '待处理', PROCESSING: '处理中', RESOLVED: '已处理', IGNORED: '已忽略' }[status] || status || '待处理')
const getHandleStatusTagType = (status) => ({ PENDING: 'danger', PROCESSING: 'warning', RESOLVED: 'success', IGNORED: 'info' }[status] || 'danger')
const isFinished = (status) => status === 'RESOLVED' || status === 'IGNORED'

onMounted(() => fetchData())

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getInventoryAlerts(queryForm)
    tableData.value = res.records || []
    total.value = res.total || 0
  } finally { loading.value = false }
}

const handleSearch = () => { queryForm.current = 1; fetchData() }
const handleReset = () => { queryForm.alertType = ''; queryForm.alertLevel = ''; queryForm.handleStatus = ''; handleSearch() }

const handleProcess = (row) => {
  currentAlert.value = row
  form.handleStatus = 'RESOLVED'
  form.handleRemark = ''
  dialogVisible.value = true
}

const handleView = async (row) => {
  currentAlert.value = row
  records.value = await getAlertRecords(row.id) || []
  detailVisible.value = true
}

const handleSubmit = async () => {
  submitLoading.value = true
  try {
    await handleInventoryAlert(currentAlert.value.id, { handleStatus: form.handleStatus, handleRemark: form.handleRemark })
    ElMessage.success('处理成功')
    dialogVisible.value = false
    fetchData()
  } finally { submitLoading.value = false }
}
</script>
