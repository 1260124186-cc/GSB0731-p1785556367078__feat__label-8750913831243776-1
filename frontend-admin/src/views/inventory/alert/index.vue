<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :model="queryForm" inline @submit.prevent="handleSearch">
        <el-form-item label="预警类型">
          <el-select v-model="queryForm.alertType" placeholder="全部" clearable style="width: 140px">
            <el-option label="库存不足" value="LOW_STOCK" />
            <el-option label="库存超限" value="OVER_STOCK" />
            <el-option label="即将过期" value="EXPIRING" />
            <el-option label="异常异动" value="ABNORMAL_MOVEMENT" />
          </el-select>
        </el-form-item>
        <el-form-item label="预警级别">
          <el-select v-model="queryForm.alertLevel" placeholder="全部" clearable style="width: 120px">
            <el-option label="提示" value="INFO" />
            <el-option label="警告" value="WARNING" />
            <el-option label="严重" value="CRITICAL" />
          </el-select>
        </el-form-item>
        <el-form-item label="来源">
          <el-select v-model="queryForm.source" placeholder="全部" clearable style="width: 130px">
            <el-option label="定时巡检" value="SCHEDULED" />
            <el-option label="库存变动" value="STOCK_CHANGE" />
            <el-option label="手动触发" value="MANUAL" />
            <el-option label="阈值变更" value="THRESHOLD_CHANGE" />
          </el-select>
        </el-form-item>
        <el-form-item label="处理状态">
          <el-select v-model="queryForm.status" placeholder="全部" clearable style="width: 120px">
            <el-option label="待处理" value="PENDING" />
            <el-option label="处理中" value="PROCESSING" />
            <el-option label="已解决" value="RESOLVED" />
            <el-option label="已忽略" value="IGNORED" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键字">
          <el-input v-model="queryForm.keyword" placeholder="预警信息/批次" clearable style="width: 150px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item class="search-btn-group">
          <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 预警统计 -->
    <el-row :gutter="16" class="mb-md" v-if="stats">
      <el-col :span="6">
        <div class="alert-stat alert-stat-total">
          <div class="num">{{ stats.unhandled || 0 }}</div>
          <div class="label">待处理预警</div>
        </div>
      </el-col>
      <el-col :span="6" v-for="item in levelStats" :key="item.alertLevel">
        <div class="alert-stat" :class="'alert-stat-' + (item.alertLevel || 'INFO').toLowerCase()">
          <div class="num">{{ item.count || 0 }}</div>
          <div class="label">{{ levelName(item.alertLevel) }}</div>
        </div>
      </el-col>
    </el-row>

    <div class="card" style="padding: 0">
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="alertLevel" label="级别" width="80">
          <template #default="{ row }">
            <el-tag :type="levelTagType(row.alertLevel)" size="small">{{ levelName(row.alertLevel) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="alertType" label="预警类型" width="100">
          <template #default="{ row }">
            <el-tag :type="alertTagType(row.alertType)" size="small" effect="plain">{{ alertTypeName(row.alertType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="itemType" label="物料类型" width="80">
          <template #default="{ row }">{{ row.itemType === 'MATERIAL' ? '原料' : '产品' }}</template>
        </el-table-column>
        <el-table-column prop="itemName" label="物料名称" min-width="130" />
        <el-table-column prop="batchNo" label="批次号" width="130" />
        <el-table-column prop="warehouseName" label="仓库" width="100" />
        <el-table-column label="阈值/当前" width="120">
          <template #default="{ row }">
            <div v-if="row.thresholdValue != null" style="font-size:12px;line-height:1.4">
              <div>阈值: {{ formatQuantity(row.thresholdValue) }}</div>
              <div>当前: <span :class="{'text-danger': isLowStock(row)}">{{ formatQuantity(row.currentQuantity) }}</span></div>
            </div>
            <span v-else>--</span>
          </template>
        </el-table-column>
        <el-table-column prop="source" label="来源" width="90">
          <template #default="{ row }">{{ sourceName(row.source) }}</template>
        </el-table-column>
        <el-table-column prop="alertMessage" label="预警信息" min-width="180" show-overflow-tooltip />
        <el-table-column prop="alertTime" label="预警时间" width="160">
          <template #default="{ row }">{{ formatDateTime(row.alertTime) }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small">{{ statusName(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.isHandled === 0" class="table-btn table-btn-primary" @click="handleProcess(row)">处理</el-button>
            <el-button v-else class="table-btn table-btn-primary" @click="handleView(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-container">
        <el-pagination v-model:current-page="queryForm.current" v-model:page-size="queryForm.size" :page-sizes="[10, 20, 50]" :total="total" layout="total, sizes, prev, pager, next" @size-change="fetchData" @current-change="fetchData" />
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="currentRow.isHandled === 0 ? '处理预警' : '预警详情'" width="520px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="预警类型">{{ alertTypeName(currentRow.alertType) }}</el-form-item>
        <el-form-item label="预警级别">
          <el-tag :type="levelTagType(currentRow.alertLevel)" size="small">{{ levelName(currentRow.alertLevel) }}</el-tag>
        </el-form-item>
        <el-form-item label="预警信息">{{ currentRow.alertMessage }}</el-form-item>
        <el-form-item label="处理状态" v-if="currentRow.isHandled === 0">
          <el-radio-group v-model="form.status">
            <el-radio label="PROCESSING">处理中</el-radio>
            <el-radio label="RESOLVED">已解决</el-radio>
            <el-radio label="IGNORED">已忽略</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="处理备注" v-if="currentRow.isHandled === 0">
          <el-input v-model="form.handleRemark" type="textarea" :rows="3" placeholder="请输入处理备注" />
        </el-form-item>
        <template v-else>
          <el-form-item label="处理人">{{ currentRow.handlerName || '--' }}</el-form-item>
          <el-form-item label="处理时间">{{ formatDateTime(currentRow.handleTime) }}</el-form-item>
          <el-form-item label="处理备注">{{ currentRow.handleRemark || '--' }}</el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">关闭</el-button>
        <el-button v-if="currentRow.isHandled === 0" type="primary" :loading="submitLoading" @click="handleSubmit">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { Search, Refresh } from '@element-plus/icons-vue'
import { getInventoryAlerts, handleInventoryAlert } from '@/api/inventory'
import { getAlertStatistics } from '@/api/trace'
import { formatDateTime, formatQuantity } from '@/utils'
import { ElMessage } from 'element-plus'

const queryForm = reactive({ current: 1, size: 10, alertType: '', alertLevel: '', source: '', status: '', keyword: '' })
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const stats = ref(null)
const levelStats = ref([])
const dialogVisible = ref(false)
const submitLoading = ref(false)
const currentRow = ref({})
const form = reactive({ status: 'RESOLVED', handleRemark: '' })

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
  stats.value = await getAlertStatistics()
  levelStats.value = stats.value?.byLevel || []
}
const handleSearch = () => { queryForm.current = 1; fetchData() }
const handleReset = () => {
  queryForm.alertType = ''; queryForm.alertLevel = ''; queryForm.source = ''
  queryForm.status = ''; queryForm.keyword = ''
  handleSearch()
}

const handleProcess = (row) => {
  currentRow.value = row
  form.status = 'RESOLVED'
  form.handleRemark = ''
  dialogVisible.value = true
}
const handleView = (row) => { currentRow.value = row; dialogVisible.value = true }

const handleSubmit = async () => {
  submitLoading.value = true
  try {
    await handleInventoryAlert(currentRow.value.id, { status: form.status, handleRemark: form.handleRemark })
    ElMessage.success('处理成功')
    dialogVisible.value = false
    fetchData()
    fetchStats()
  } finally { submitLoading.value = false }
}

const isLowStock = (row) => row.alertType === 'LOW_STOCK'
const alertTypeName = (t) => ({ LOW_STOCK: '库存不足', OVER_STOCK: '库存超限', EXPIRING: '即将过期', ABNORMAL_MOVEMENT: '异常异动' }[t] || t)
const alertTagType = (t) => ({ LOW_STOCK: 'danger', OVER_STOCK: 'warning', EXPIRING: 'warning', ABNORMAL_MOVEMENT: 'danger' }[t] || 'info')
const levelName = (l) => ({ INFO: '提示', WARNING: '警告', CRITICAL: '严重' }[l] || l)
const levelTagType = (l) => ({ INFO: 'info', WARNING: 'warning', CRITICAL: 'danger' }[l] || 'info')
const sourceName = (s) => ({ SCHEDULED: '定时巡检', MANUAL: '手动触发', STOCK_CHANGE: '库存变动', THRESHOLD_CHANGE: '阈值变更' }[s] || s || '--')
const statusName = (s) => ({ PENDING: '待处理', PROCESSING: '处理中', RESOLVED: '已解决', IGNORED: '已忽略' }[s] || s)
const statusTagType = (s) => ({ PENDING: 'danger', PROCESSING: 'warning', RESOLVED: 'success', IGNORED: 'info' }[s] || 'info')
</script>

<style scoped>
.alert-stat {
  background: #fff; border-radius: 8px; padding: 16px 20px; text-align: center;
  border-left: 4px solid #909399;
}
.alert-stat .num { font-size: 26px; font-weight: 700; }
.alert-stat .label { font-size: 13px; color: #8c8c8c; margin-top: 4px; }
.alert-stat-total { border-left-color: #409eff; }
.alert-stat-total .num { color: #409eff; }
.alert-stat-info { border-left-color: #909399; }
.alert-stat-info .num { color: #909399; }
.alert-stat-warning { border-left-color: #e6a23c; }
.alert-stat-warning .num { color: #e6a23c; }
.alert-stat-critical { border-left-color: #f56c6c; }
.alert-stat-critical .num { color: #f56c6c; }
</style>
