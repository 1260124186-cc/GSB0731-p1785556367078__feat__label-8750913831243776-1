<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :model="queryForm" inline @submit.prevent="handleSearch">
        <el-form-item label="仓库">
          <el-select v-model="queryForm.warehouseId" placeholder="请选择" clearable style="width: 160px">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="盘点状态">
          <el-select v-model="queryForm.checkStatus" placeholder="请选择" clearable style="width: 120px">
            <el-option label="进行中" value="IN_PROGRESS" />
            <el-option label="已完成" value="COMPLETED" />
          </el-select>
        </el-form-item>
        <el-form-item class="search-btn-group">
          <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
          <el-button type="primary" :icon="Plus" class="btn-add" @click="handleAdd">新建盘点</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card" style="padding: 0">
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="checkNo" label="盘点单号" width="150" />
        <el-table-column prop="warehouseName" label="仓库" width="140" />
        <el-table-column prop="checkDate" label="盘点日期" width="120">
          <template #default="{ row }">{{ formatDate(row.checkDate) }}</template>
        </el-table-column>
        <el-table-column prop="checker" label="盘点人" width="100" />
        <el-table-column prop="checkStatus" label="状态" width="100" >
          <template #default="{ row }">
            <el-tag :type="row.checkStatus === 'COMPLETED' ? 'success' : 'warning'" size="small">
              {{ row.checkStatus === 'COMPLETED' ? '已完成' : '进行中' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="150" show-overflow-tooltip />
        <el-table-column prop="createTime" label="创建时间" width="160">
          <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button class="table-btn table-btn-primary" @click="handleDetail(row)">查看明细</el-button>
            <el-button v-if="row.checkStatus !== 'COMPLETED'" class="table-btn table-btn-success" @click="handleComplete(row)">完成</el-button>
            <el-popconfirm title="确定删除？" @confirm="handleDelete(row.id)">
              <template #reference>
                <el-button class="table-btn table-btn-danger">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-container">
        <el-pagination v-model:current-page="queryForm.current" v-model:page-size="queryForm.size" :page-sizes="[10, 20, 50]" :total="total" layout="total, sizes, prev, pager, next" @size-change="fetchData" @current-change="fetchData" />
      </div>
    </div>

    <!-- 新建盘点 - 包含明细 -->
    <el-dialog v-model="dialogVisible" title="新建盘点" width="900px" @close="handleDialogClose" style="padding: 0">
      <div style="padding: 20px">
        <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
          <el-row :gutter="20">
            <el-col :span="8">
              <el-form-item label="仓库" prop="warehouseId">
                <el-select v-model="form.warehouseId" placeholder="请选择" style="width: 100%" @change="handleWarehouseChange">
                  <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="盘点日期" prop="checkDate">
                <el-date-picker v-model="form.checkDate" type="date" placeholder="选择日期" value-format="YYYY-MM-DD" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="盘点人" prop="checker">
                <el-input v-model="form.checker" placeholder="请输入" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-form-item label="备注">
            <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" />
          </el-form-item>
        </el-form>

        <!-- 盘点明细 -->
        <div class="detail-section">
          <div class="detail-header">
            <span class="detail-title">盘点明细</span>
            <span class="detail-tip">选择仓库后自动加载该仓库的库存数据</span>
          </div>
          <el-table :data="form.details" border max-height="300" v-loading="detailLoading">
            <el-table-column prop="itemType" label="类型" width="80">
              <template #default="{ row }">{{ row.itemType === 'MATERIAL' ? '原料' : '产品' }}</template>
            </el-table-column>
            <el-table-column prop="itemName" label="物料名称" min-width="120" />
            <el-table-column prop="batchNo" label="批次号" width="120" />
            <el-table-column prop="bookQuantity" label="账面数量" width="120" />
            <el-table-column prop="actualQuantity" label="实盘数量" width="180">
              <template #default="{ row, $index }">
                <el-input-number v-model="row.actualQuantity" :min="0" :precision="2" size="small" @change="calcDiff($index)" style="width: 110px" />
              </template>
            </el-table-column>
            <el-table-column prop="differenceQuantity" label="差异" width="100">
              <template #default="{ row }">
                <span :class="{ 'text-danger': row.differenceQuantity < 0, 'text-success': row.differenceQuantity > 0 }">
                  {{ row.differenceQuantity || 0 }}
                </span>
              </template>
            </el-table-column>
            <el-table-column prop="differenceReason" label="差异原因" min-width="150">
              <template #default="{ row }">
                <el-input v-model="row.differenceReason" size="small" placeholder="请输入" />
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!form.details.length && !detailLoading" description="请先选择仓库" :image-size="60" />
        </div>
      </div>
      <template #footer>
        <div style="padding: 12px 20px; border-top: 1px solid #eef2f7; background: #fafbfc">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="submitLoading" @click="handleSubmit">创建盘点</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 查看盘点明细 -->
    <el-dialog v-model="detailVisible" :title="`盘点明细 - ${currentCheck.checkNo || ''}`" width="900px" style="padding: 0">
      <div style="padding: 20px">
        <el-descriptions :column="3" border class="mb-md">
          <el-descriptions-item label="盘点单号">{{ currentCheck.checkNo }}</el-descriptions-item>
          <el-descriptions-item label="仓库">{{ currentCheck.warehouseName }}</el-descriptions-item>
          <el-descriptions-item label="盘点日期">{{ formatDate(currentCheck.checkDate) }}</el-descriptions-item>
          <el-descriptions-item label="盘点人">{{ currentCheck.checker }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="currentCheck.checkStatus === 'COMPLETED' ? 'success' : 'warning'" size="small">
              {{ currentCheck.checkStatus === 'COMPLETED' ? '已完成' : '进行中' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="备注" :span="3">{{ currentCheck.remark || '--' }}</el-descriptions-item>
        </el-descriptions>

        <el-table :data="detailData" border>
          <el-table-column prop="itemType" label="类型" width="80">
            <template #default="{ row }">{{ row.itemType === 'MATERIAL' ? '原料' : '产品' }}</template>
          </el-table-column>
          <el-table-column prop="itemName" label="物料名称" min-width="120" />
          <el-table-column prop="batchNo" label="批次号" width="100" />
          <el-table-column prop="bookQuantity" label="账面数量" width="120"/>
          <el-table-column prop="actualQuantity" label="实盘数量" width="180">
            <template #default="{ row, $index }">
              <el-input-number v-if="currentCheck.checkStatus !== 'COMPLETED'" v-model="row.actualQuantity" :min="0" :precision="2" size="small" @change="calcDetailDiff($index)" />
              <span v-else>{{ row.actualQuantity ?? '--' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="differenceQuantity" label="差异" width="100">
            <template #default="{ row }">
              <span :class="{ 'text-danger': row.differenceQuantity < 0, 'text-success': row.differenceQuantity > 0 }">
                {{ row.differenceQuantity ?? 0 }}
              </span>
            </template>
          </el-table-column>
          <el-table-column prop="differenceReason" label="差异原因" min-width="150">
            <template #default="{ row }">
              <el-input v-if="currentCheck.checkStatus !== 'COMPLETED'" v-model="row.differenceReason" size="small" placeholder="请输入" />
              <span v-else>{{ row.differenceReason || '--' }}</span>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <template #footer>
        <div style="padding: 12px 20px; border-top: 1px solid #eef2f7; background: #fafbfc">
          <el-button @click="detailVisible = false">关闭</el-button>
          <el-button v-if="currentCheck.checkStatus !== 'COMPLETED'" type="primary" :loading="saveDetailLoading" @click="saveDetail">保存明细</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { Search, Refresh, Plus } from '@element-plus/icons-vue'
import { getInventoryChecks, createInventoryCheck, deleteInventoryCheck, completeInventoryCheck, getCheckDetails, saveCheckDetails, getInventoryByWarehouse } from '@/api/inventory'
import { getAllWarehouses } from '@/api/inventory'
import { formatDate, formatDateTime } from '@/utils'
import { ElMessage } from 'element-plus'

const queryForm = reactive({ current: 1, size: 10, warehouseId: null, checkStatus: '' })
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const warehouses = ref([])

const dialogVisible = ref(false)
const submitLoading = ref(false)
const detailLoading = ref(false)
const formRef = ref()
const form = reactive({ warehouseId: null, checkDate: '', checker: '', remark: '', details: [] })
const rules = {
  warehouseId: [{ required: true, message: '请选择仓库', trigger: 'change' }],
  checkDate: [{ required: true, message: '请选择日期', trigger: 'change' }],
  checker: [{ required: true, message: '请输入盘点人', trigger: 'blur' }]
}

const detailVisible = ref(false)
const saveDetailLoading = ref(false)
const detailData = ref([])
const currentCheck = ref({})

onMounted(() => { fetchData(); fetchWarehouses() })

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getInventoryChecks(queryForm)
    tableData.value = res.records || []
    total.value = res.total || 0
  } finally { loading.value = false }
}

const fetchWarehouses = async () => { warehouses.value = await getAllWarehouses() || [] }
const handleSearch = () => { queryForm.current = 1; fetchData() }
const handleReset = () => { queryForm.warehouseId = null; queryForm.checkStatus = ''; handleSearch() }

const handleDialogClose = () => {
  formRef.value?.resetFields()
  Object.assign(form, { warehouseId: null, checkDate: '', checker: '', remark: '', details: [] })
}

const handleAdd = () => {
  handleDialogClose()
  dialogVisible.value = true
}

// 选择仓库后加载库存数据
const handleWarehouseChange = async (warehouseId) => {
  if (!warehouseId) {
    form.details = []
    return
  }
  detailLoading.value = true
  try {
    const inventoryList = await getInventoryByWarehouse(warehouseId)
    form.details = (inventoryList || []).map(item => ({
      inventoryId: item.id,
      itemType: item.itemType,
      itemId: item.itemId,
      itemName: item.itemName,
      batchNo: item.batchNo,
      bookQuantity: item.quantity,
      actualQuantity: item.quantity,
      differenceQuantity: 0,
      differenceReason: ''
    }))
  } finally { detailLoading.value = false }
}

const calcDiff = (index) => {
  const row = form.details[index]
  row.differenceQuantity = (row.actualQuantity || 0) - (row.bookQuantity || 0)
}

const handleSubmit = async () => {
  await formRef.value.validate()
  submitLoading.value = true
  try {
    await createInventoryCheck({ ...form })
    ElMessage.success('创建成功')
    dialogVisible.value = false
    fetchData()
  } finally { submitLoading.value = false }
}

const handleDelete = async (id) => {
  await deleteInventoryCheck(id)
  ElMessage.success('删除成功')
  fetchData()
}

const handleComplete = async (row) => {
  await completeInventoryCheck(row.id)
  ElMessage.success('盘点已完成')
  fetchData()
}

const handleDetail = async (row) => {
  currentCheck.value = row
  detailData.value = await getCheckDetails(row.id) || []
  detailVisible.value = true
}

const calcDetailDiff = (index) => {
  const row = detailData.value[index]
  row.differenceQuantity = (row.actualQuantity || 0) - (row.bookQuantity || 0)
}

const saveDetail = async () => {
  saveDetailLoading.value = true
  try {
    await saveCheckDetails(currentCheck.value.id, detailData.value)
    ElMessage.success('保存成功')
  } finally { saveDetailLoading.value = false }
}
</script>

<style lang="scss" scoped>
.detail-section {
  margin-top: 20px;

  .detail-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 12px;

    .detail-title {
      font-size: 15px;
      font-weight: 600;
      color: #262626;
    }

    .detail-tip {
      font-size: 12px;
      color: #8c8c8c;
    }
  }
}
</style>
