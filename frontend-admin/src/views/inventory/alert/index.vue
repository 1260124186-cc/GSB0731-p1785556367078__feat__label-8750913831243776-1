<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :model="queryForm" inline @submit.prevent="handleSearch">
        <el-form-item label="预警类型">
          <el-select v-model="queryForm.alertType" placeholder="请选择" clearable style="width: 160px">
            <el-option label="库存不足" value="LOW_STOCK" />
            <el-option label="库存超限" value="OVER_STOCK" />
            <el-option label="即将过期" value="EXPIRING" />
          </el-select>
        </el-form-item>
        <el-form-item label="处理状态">
          <el-select v-model="queryForm.isHandled" placeholder="请选择" clearable style="width: 120px">
            <el-option label="未处理" :value="0" />
            <el-option label="已处理" :value="1" />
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
        <el-table-column prop="alertType" label="预警类型" width="120" >
          <template #default="{ row }">
            <el-tag :type="getAlertTagType(row.alertType)" size="small">{{ getAlertTypeName(row.alertType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="itemType" label="物料类型" width="100">
          <template #default="{ row }">{{ row.itemType === 'MATERIAL' ? '原料' : '产品' }}</template>
        </el-table-column>
        <el-table-column prop="itemName" label="物料名称" min-width="150" />
        <el-table-column prop="alertMessage" label="预警信息" min-width="200" />
        <el-table-column prop="alertTime" label="预警时间" width="160">
          <template #default="{ row }">{{ formatDateTime(row.alertTime) }}</template>
        </el-table-column>
        <el-table-column prop="isHandled" label="状态" width="100" >
          <template #default="{ row }">
            <el-tag :type="row.isHandled ? 'success' : 'danger'" size="small">{{ row.isHandled ? '已处理' : '未处理' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="handleTime" label="处理时间" width="160">
          <template #default="{ row }">{{ row.handleTime ? formatDateTime(row.handleTime) : '--' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button v-if="!row.isHandled" class="table-btn table-btn-primary"  @click="handleProcess(row)">处理</el-button>
            <el-button v-else class="table-btn table-btn-primary"  @click="handleView(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-container">
        <el-pagination v-model:current-page="queryForm.current" v-model:page-size="queryForm.size" :page-sizes="[10, 20, 50]" :total="total" layout="total, sizes, prev, pager, next" @size-change="fetchData" @current-change="fetchData" />
      </div>
    </div>

    <el-dialog v-model="dialogVisible" title="处理预警" width="500px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="预警信息">
          <span>{{ currentAlert.alertMessage }}</span>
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
  </div>
</template>

<script setup>
import { Search, Refresh } from '@element-plus/icons-vue'
import { getInventoryAlerts, handleInventoryAlert } from '@/api/inventory'
import { formatDateTime } from '@/utils'
import { ElMessage } from 'element-plus'

const queryForm = reactive({ current: 1, size: 10, alertType: '', isHandled: null })
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const dialogVisible = ref(false)
const submitLoading = ref(false)
const currentAlert = ref({})
const form = reactive({ handleRemark: '' })

const getAlertTypeName = (type) => ({ LOW_STOCK: '库存不足', OVER_STOCK: '库存超限', EXPIRING: '即将过期' }[type] || type)
const getAlertTagType = (type) => ({ LOW_STOCK: 'danger', OVER_STOCK: 'warning', EXPIRING: 'warning' }[type] || 'info')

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
const handleReset = () => { queryForm.alertType = ''; queryForm.isHandled = null; handleSearch() }

const handleProcess = (row) => {
  currentAlert.value = row
  form.handleRemark = ''
  dialogVisible.value = true
}

const handleView = (row) => {
  ElMessage.info(`处理备注: ${row.handleRemark || '无'}`)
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
</script>
