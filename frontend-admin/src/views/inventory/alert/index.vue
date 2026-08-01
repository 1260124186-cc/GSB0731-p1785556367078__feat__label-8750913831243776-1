<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :model="queryForm" inline @submit.prevent="handleSearch">
        <el-form-item label="预警类型">
          <el-select v-model="queryForm.alertType" placeholder="请选择" clearable style="width: 140px">
            <el-option label="库存不足" value="LOW_STOCK" />
            <el-option label="库存超限" value="OVER_STOCK" />
            <el-option label="即将过期" value="EXPIRING" />
          </el-select>
        </el-form-item>
        <el-form-item label="预警级别">
          <el-select v-model="queryForm.alertLevel" placeholder="请选择" clearable style="width: 110px">
            <el-option label="高" value="HIGH" />
            <el-option label="中" value="MEDIUM" />
            <el-option label="低" value="LOW" />
          </el-select>
        </el-form-item>
        <el-form-item label="预警来源">
          <el-select v-model="queryForm.alertSource" placeholder="请选择" clearable style="width: 130px">
            <el-option label="定时检测" value="SCHEDULED" />
            <el-option label="实时触发" value="REALTIME" />
            <el-option label="手动检测" value="MANUAL" />
          </el-select>
        </el-form-item>
        <el-form-item label="仓库">
          <el-select v-model="queryForm.warehouseId" placeholder="请选择" clearable style="width: 150px">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="处理状态">
          <el-select v-model="queryForm.isHandled" placeholder="请选择" clearable style="width: 110px">
            <el-option label="未处理" :value="0" />
            <el-option label="已处理" :value="1" />
          </el-select>
        </el-form-item>
        <el-form-item class="search-btn-group">
          <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
          <el-button v-if="canManage" type="warning" :icon="Bell" :loading="checkLoading" @click="handleCheck">立即检测</el-button>
          <el-button :icon="Download" @click="handleExport">导出</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card" style="padding: 0">
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="alertLevel" label="级别" width="70">
          <template #default="{ row }">
            <el-tag :type="alertLevelTagType(row.alertLevel)" size="small">{{ alertLevelName(row.alertLevel) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="alertType" label="预警类型" width="100">
          <template #default="{ row }">
            <el-tag :type="alertTypeTagType(row.alertType)" size="small">{{ alertTypeName(row.alertType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="alertSource" label="来源" width="90">
          <template #default="{ row }">{{ alertSourceName(row.alertSource) }}</template>
        </el-table-column>
        <el-table-column prop="itemType" label="物料类型" width="90">
          <template #default="{ row }">{{ itemTypeName(row.itemType) }}</template>
        </el-table-column>
        <el-table-column prop="itemName" label="物料名称" min-width="130" />
        <el-table-column prop="warehouseName" label="仓库" width="110">
          <template #default="{ row }">{{ row.warehouseName || '--' }}</template>
        </el-table-column>
        <el-table-column prop="batchNo" label="批次号" width="120">
          <template #default="{ row }">{{ row.batchNo || '--' }}</template>
        </el-table-column>
        <el-table-column prop="triggerCondition" label="触发条件" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">{{ row.triggerCondition || row.alertMessage }}</template>
        </el-table-column>
        <el-table-column prop="currentQuantity" label="当前库存" width="100">
          <template #default="{ row }">{{ row.currentQuantity != null ? formatQuantity(row.currentQuantity) : '--' }}</template>
        </el-table-column>
        <el-table-column prop="thresholdValue" label="阈值" width="90">
          <template #default="{ row }">{{ row.thresholdValue != null ? formatQuantity(row.thresholdValue) : '--' }}</template>
        </el-table-column>
        <el-table-column prop="alertTime" label="预警时间" width="150">
          <template #default="{ row }">{{ formatDateTime(row.alertTime) }}</template>
        </el-table-column>
        <el-table-column prop="isHandled" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.isHandled ? 'success' : 'danger'" size="small">{{ row.isHandled ? '已处理' : '未处理' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="handlerName" label="处理人" width="100">
          <template #default="{ row }">{{ row.handlerName || '--' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button v-if="!row.isHandled && canManage" class="table-btn table-btn-primary" @click="handleProcess(row)">处理</el-button>
            <el-button class="table-btn table-btn-info" @click="handleViewRecords(row)">记录</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-container">
        <el-pagination v-model:current-page="queryForm.current" v-model:page-size="queryForm.size" :page-sizes="[10, 20, 50]" :total="total" layout="total, sizes, prev, pager, next" @size-change="fetchData" @current-change="fetchData" />
      </div>
    </div>

    <!-- 处理预警弹窗 -->
    <el-dialog v-model="dialogVisible" title="处理预警" width="500px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="预警信息">
          <span>{{ currentAlert.alertMessage }}</span>
        </el-form-item>
        <el-form-item label="触发条件" v-if="currentAlert.triggerCondition">
          <span>{{ currentAlert.triggerCondition }}</span>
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

    <!-- 处理记录弹窗 -->
    <el-dialog v-model="recordsVisible" title="预警处理记录" width="640px">
      <el-descriptions v-if="currentAlert.alertMessage" :column="1" border size="small" style="margin-bottom: 16px">
        <el-descriptions-item label="预警信息">{{ currentAlert.alertMessage }}</el-descriptions-item>
      </el-descriptions>
      <el-table :data="records" v-loading="recordsLoading" size="small" stripe>
        <el-table-column prop="handlerName" label="处理人" width="120">
          <template #default="{ row }">{{ row.handlerName || '--' }}</template>
        </el-table-column>
        <el-table-column prop="handleTime" label="处理时间" width="170">
          <template #default="{ row }">{{ formatDateTime(row.handleTime) }}</template>
        </el-table-column>
        <el-table-column prop="handleRemark" label="处理备注" min-width="200">
          <template #default="{ row }">{{ row.handleRemark || '--' }}</template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!recordsLoading && !records.length" description="暂无处理记录" :image-size="80" />
    </el-dialog>
  </div>
</template>

<script setup>
import { Search, Refresh, Bell, Download } from '@element-plus/icons-vue'
import { getInventoryAlerts, handleInventoryAlert, getAlertRecords, checkInventoryAlerts, exportInventoryAlerts, getAllWarehouses } from '@/api/inventory'
import {
  formatDateTime, formatQuantity, downloadBlob, itemTypeName,
  alertTypeName, alertTypeTagType, alertLevelName, alertLevelTagType, alertSourceName
} from '@/utils'
import { useUserStore } from '@/store'
import { ElMessage } from 'element-plus'

const userStore = useUserStore()
const canManage = computed(() => userStore.hasRole('ADMIN') || userStore.hasRole('WAREHOUSE'))

const queryForm = reactive({ current: 1, size: 10, alertType: '', alertLevel: '', alertSource: '', isHandled: null, warehouseId: null })
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const warehouses = ref([])
const dialogVisible = ref(false)
const submitLoading = ref(false)
const checkLoading = ref(false)
const currentAlert = ref({})
const form = reactive({ handleRemark: '' })

// 处理记录相关
const recordsVisible = ref(false)
const recordsLoading = ref(false)
const records = ref([])

onMounted(() => { fetchData(); fetchWarehouses() })

const fetchWarehouses = async () => { warehouses.value = await getAllWarehouses() || [] }

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getInventoryAlerts(queryForm)
    tableData.value = res.records || []
    total.value = res.total || 0
  } finally { loading.value = false }
}

const handleSearch = () => { queryForm.current = 1; fetchData() }
const handleReset = () => {
  queryForm.alertType = ''
  queryForm.alertLevel = ''
  queryForm.alertSource = ''
  queryForm.isHandled = null
  queryForm.warehouseId = null
  handleSearch()
}

const handleProcess = (row) => {
  currentAlert.value = row
  form.handleRemark = ''
  dialogVisible.value = true
}

const handleSubmit = async () => {
  submitLoading.value = true
  try {
    await handleInventoryAlert(currentAlert.value.id, { handleRemark: form.handleRemark })
    ElMessage.success('处理成功')
    dialogVisible.value = false
    fetchData()
  } finally { submitLoading.value = false }
}

const handleViewRecords = async (row) => {
  currentAlert.value = row
  recordsVisible.value = true
  recordsLoading.value = true
  records.value = []
  try {
    records.value = await getAlertRecords(row.id) || []
  } finally { recordsLoading.value = false }
}

const handleCheck = async () => {
  checkLoading.value = true
  try {
    await checkInventoryAlerts()
    ElMessage.success('检测完成')
    fetchData()
  } finally { checkLoading.value = false }
}

const handleExport = async () => {
  try {
    const blob = await exportInventoryAlerts(queryForm)
    downloadBlob(blob, `库存预警_${new Date().toISOString().slice(0, 10)}.xlsx`)
  } catch {
    ElMessage.error('导出失败')
  }
}
</script>
