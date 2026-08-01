<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :model="queryForm" inline @submit.prevent="handleSearch">
        <el-form-item label="更新时间">
          <el-date-picker v-model="dateRange" type="daterange" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" value-format="YYYY-MM-DD" style="width: 240px" />
        </el-form-item>
        <el-form-item label="物料类型">
          <el-select v-model="queryForm.itemType" placeholder="请选择" clearable style="width: 120px">
            <el-option label="原料" value="MATERIAL" />
            <el-option label="产品" value="PRODUCT" />
          </el-select>
        </el-form-item>
        <el-form-item label="仓库">
          <el-select v-model="queryForm.warehouseId" placeholder="全部" clearable filterable style="width: 140px">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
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
        <el-form-item label="供应商">
          <el-select v-model="queryForm.supplierId" placeholder="全部" clearable filterable style="width: 150px">
            <el-option v-for="s in suppliers" :key="s.id" :label="s.supplierName" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="批次号">
          <el-input v-model="queryForm.batchNo" placeholder="批次号" clearable style="width: 140px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="关键字">
          <el-input v-model="queryForm.keyword" placeholder="库位" clearable style="width: 120px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item class="search-btn-group">
          <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
          <el-button type="success" :icon="Plus" class="btn-add" @click="handleAdjust">库存调整</el-button>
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
        <el-table-column prop="specification" label="规格" min-width="120" show-overflow-tooltip />
        <el-table-column prop="warehouseName" label="仓库" width="100" />
        <el-table-column prop="storageLocation" label="库位" width="80" />
        <el-table-column prop="batchNo" label="批次号" width="130" />
        <el-table-column prop="batchStatus" label="批次状态" width="90">
          <template #default="{ row }">
            <el-tag :type="batchStatusType(row.batchStatus)" size="small">{{ batchStatusName(row.batchStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="quantity" label="库存数量" width="120">
          <template #default="{ row }">{{ formatQuantity(row.quantity) }} {{ row.unit }}</template>
        </el-table-column>
        <el-table-column prop="avgCost" label="平均成本" width="90">
          <template #default="{ row }">{{ formatMoney(row.avgCost) }}</template>
        </el-table-column>
        <el-table-column prop="totalValue" label="库存价值" width="110">
          <template #default="{ row }">{{ formatMoney(row.totalValue) }}</template>
        </el-table-column>
        <el-table-column prop="expiryDate" label="过期日期" width="100">
          <template #default="{ row }">
            <span :class="{ 'text-danger': row.daysToExpiry !== null && row.daysToExpiry <= 30 }">{{ row.expiryDate ? formatDate(row.expiryDate) : '--' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="预警" width="60" align="center">
          <template #default="{ row }">
            <el-badge v-if="row.hasAlert" is-dot type="danger"><el-icon color="#F56C6C"><Warning /></el-icon></el-badge>
            <el-icon v-else color="#C0C4CC"><CircleCheck /></el-icon>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-button class="table-btn table-btn-primary" @click="handleTrace(row)">追踪</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-container">
        <el-pagination v-model:current-page="queryForm.current" v-model:page-size="queryForm.size" :page-sizes="[10, 20, 50, 100]" :total="total" layout="total, sizes, prev, pager, next, jumper" @size-change="fetchData" @current-change="fetchData" />
      </div>
    </div>

    <!-- 库存调整弹窗 -->
    <el-dialog v-model="adjustDialogVisible" title="库存调整" width="520px" destroy-on-close @close="resetAdjustForm">
      <el-form ref="adjustFormRef" :model="adjustForm" :rules="adjustRules" label-width="100px">
        <el-form-item label="物料类型" prop="itemType">
          <el-select v-model="adjustForm.itemType" placeholder="请选择" style="width: 100%" @change="handleItemTypeChange">
            <el-option label="原料" value="MATERIAL" />
            <el-option label="产品" value="PRODUCT" />
          </el-select>
        </el-form-item>
        <el-form-item label="物料" prop="itemId">
          <el-select v-model="adjustForm.itemId" placeholder="请选择" style="width: 100%" filterable>
            <el-option v-for="item in itemOptions" :key="item.id" :label="`${item.code} - ${item.name}`" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="仓库" prop="warehouseId">
          <el-select v-model="adjustForm.warehouseId" placeholder="请选择" style="width: 100%">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="库位">
          <el-input v-model="adjustForm.storageLocation" placeholder="请输入库位" />
        </el-form-item>
        <el-form-item label="批次号" prop="batchNo">
          <el-input v-model="adjustForm.batchNo" placeholder="请输入批次号" />
        </el-form-item>
        <el-form-item label="调整方向" prop="direction">
          <el-radio-group v-model="adjustForm.direction">
            <el-radio-button label="IN">增加（入库）</el-radio-button>
            <el-radio-button label="OUT">减少（出库）</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="数量" prop="quantity">
          <el-input-number v-model="adjustForm.quantity" :min="0.01" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item label="单价" prop="unitPrice">
          <el-input-number v-model="adjustForm.unitPrice" :min="0" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item label="调整原因" prop="adjustReason">
          <el-input v-model="adjustForm.adjustReason" type="textarea" :rows="2" placeholder="请输入调整原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="adjustDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="adjustLoading" @click="handleAdjustSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { Search, Refresh, Plus, Warning, CircleCheck } from '@element-plus/icons-vue'
import { getInventory, getAllWarehouses, adjustStock } from '@/api/inventory'
import { getMaterials, getAllSuppliers } from '@/api/material'
import { getProducts } from '@/api/product'
import { formatDate, formatMoney, formatQuantity } from '@/utils'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'

const router = useRouter()
const queryForm = reactive({
  current: 1, size: 10, itemType: '', warehouseId: null, batchNo: '', keyword: '',
  supplierId: null, batchStatus: '', startDate: '', endDate: ''
})
const dateRange = ref([])
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const warehouses = ref([])
const suppliers = ref([])

const adjustDialogVisible = ref(false)
const adjustFormRef = ref()
const adjustLoading = ref(false)
const adjustForm = reactive({
  itemType: 'PRODUCT', itemId: null, warehouseId: null, storageLocation: '',
  batchNo: '', direction: 'IN', quantity: 1, unitPrice: 0, adjustReason: ''
})
const adjustRules = {
  itemType: [{ required: true, message: '请选择物料类型', trigger: 'change' }],
  itemId: [{ required: true, message: '请选择物料', trigger: 'change' }],
  warehouseId: [{ required: true, message: '请选择仓库', trigger: 'change' }],
  batchNo: [{ required: true, message: '请输入批次号', trigger: 'blur' }],
  direction: [{ required: true, message: '请选择调整方向', trigger: 'change' }],
  quantity: [{ required: true, message: '请输入数量', trigger: 'blur' }],
  unitPrice: [{ required: true, message: '请输入单价', trigger: 'blur' }],
  adjustReason: [{ required: true, message: '请输入调整原因', trigger: 'blur' }]
}
const itemOptions = ref([])

onMounted(async () => {
  const [w, s] = await Promise.all([getAllWarehouses(), getAllSuppliers()])
  warehouses.value = w || []
  suppliers.value = s || []
  fetchData()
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
    tableData.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}
const handleSearch = () => { queryForm.current = 1; fetchData() }
const handleReset = () => {
  queryForm.itemType = ''; queryForm.warehouseId = null; queryForm.batchNo = ''
  queryForm.keyword = ''; queryForm.supplierId = null; queryForm.batchStatus = ''
  dateRange.value = []; queryForm.startDate = ''; queryForm.endDate = ''
  handleSearch()
}

const handleTrace = (row) => {
  router.push({ path: '/inventory/batch', query: { batchNo: row.batchNo, itemType: row.itemType, itemId: row.itemId } })
}

const handleAdjust = () => {
  resetAdjustForm()
  adjustDialogVisible.value = true
  handleItemTypeChange('PRODUCT')
}

const resetAdjustForm = () => {
  Object.assign(adjustForm, {
    itemType: 'PRODUCT', itemId: null, warehouseId: null, storageLocation: '',
    batchNo: '', direction: 'IN', quantity: 1, unitPrice: 0, adjustReason: ''
  })
  adjustFormRef.value?.clearValidate()
}

const handleItemTypeChange = async (type) => {
  adjustForm.itemId = null
  itemOptions.value = []
  if (type === 'MATERIAL') {
    const res = await getMaterials({ current: 1, size: 1000 })
    itemOptions.value = (res.records || []).map(m => ({ id: m.id, code: m.materialCode, name: m.materialName }))
  } else {
    const res = await getProducts({ current: 1, size: 1000 })
    itemOptions.value = (res.records || []).map(p => ({ id: p.id, code: p.productCode, name: p.productName }))
  }
}

const handleAdjustSubmit = async () => {
  await adjustFormRef.value.validate()
  adjustLoading.value = true
  try {
    const signedQuantity = adjustForm.direction === 'IN' ? adjustForm.quantity : -Math.abs(adjustForm.quantity)
    await adjustStock({
      itemType: adjustForm.itemType,
      itemId: adjustForm.itemId,
      warehouseId: adjustForm.warehouseId,
      storageLocation: adjustForm.storageLocation,
      batchNo: adjustForm.batchNo,
      quantity: signedQuantity,
      unitPrice: adjustForm.unitPrice,
      adjustReason: adjustForm.adjustReason
    })
    ElMessage.success('调整成功')
    adjustDialogVisible.value = false
    fetchData()
  } finally {
    adjustLoading.value = false
  }
}

const batchStatusName = (s) => ({ NORMAL: '正常', CONSUMED: '已耗尽', EXPIRED: '已过期', FROZEN: '冻结' }[s] || s)
const batchStatusType = (s) => ({ NORMAL: 'success', CONSUMED: 'info', EXPIRED: 'danger', FROZEN: 'warning' }[s] || 'info')
</script>
