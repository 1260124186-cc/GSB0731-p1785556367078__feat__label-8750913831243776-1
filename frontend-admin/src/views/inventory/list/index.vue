<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :model="queryForm" inline @submit.prevent="handleSearch">
        <el-form-item label="物料类型">
          <el-select v-model="queryForm.itemType" placeholder="请选择" clearable style="width: 140px">
            <el-option label="原料" value="MATERIAL" />
            <el-option label="产品" value="PRODUCT" />
          </el-select>
        </el-form-item>
        <el-form-item label="仓库">
          <el-select v-model="queryForm.warehouseId" placeholder="请选择" clearable style="width: 160px">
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
        <el-form-item label="关键字">
          <el-input v-model="queryForm.keyword" placeholder="批次号" clearable style="width: 160px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="statusFilter" placeholder="全部" clearable style="width: 140px" @change="handleStatusFilterChange">
            <el-option label="存在预警" value="alert" />
            <el-option label="存在异常异动" value="anomaly" />
          </el-select>
        </el-form-item>
        <el-form-item class="search-btn-group">
          <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
          <el-button type="success" :icon="Plus" class="btn-add" @click="handleAdjust">手动入库</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card" style="padding: 0">
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="itemType" label="类型" width="70" >
          <template #default="{ row }">
            <el-tag :type="row.itemType === 'MATERIAL' ? 'primary' : 'success'" size="small">
              {{ row.itemType === 'MATERIAL' ? '原料' : '产品' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="itemCode" label="编号" width="110" />
        <el-table-column prop="itemName" label="名称" min-width="140" />
        <el-table-column prop="warehouseName" label="仓库" width="110" />
        <el-table-column prop="storageLocation" label="库位" width="90" />
        <el-table-column prop="batchNo" label="批次号" width="130" />
        <el-table-column prop="quantity" label="库存数量" width="130">
          <template #default="{ row }">{{ formatQuantity(row.quantity) }} {{ row.unit }}</template>
        </el-table-column>
        <el-table-column prop="avgCost" label="平均成本" width="100">
          <template #default="{ row }">{{ formatMoney(row.avgCost) }}</template>
        </el-table-column>
        <el-table-column prop="totalValue" label="库存价值" width="120">
          <template #default="{ row }">{{ formatMoney(row.totalValue) }}</template>
        </el-table-column>
        <el-table-column prop="expiryDate" label="过期日期" width="110">
          <template #default="{ row }">
            <span :class="{ 'text-danger': row.daysToExpiry !== null && row.daysToExpiry <= 30 }">
              {{ row.expiryDate ? formatDate(row.expiryDate) : '--' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="daysToExpiry" label="剩余天数" width="90">
          <template #default="{ row }">
            <el-tag v-if="row.daysToExpiry !== null" :type="row.daysToExpiry <= 30 ? 'danger' : row.daysToExpiry <= 60 ? 'warning' : 'success'" size="small">
              {{ row.daysToExpiry }} 天
            </el-tag>
            <span v-else>--</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="130">
          <template #default="{ row }">
            <el-tag v-if="row.hasAlert" type="danger" size="small" style="margin-right: 4px">预警</el-tag>
            <el-tag v-if="row.hasAnomaly" type="warning" size="small">异常</el-tag>
            <span v-if="!row.hasAlert && !row.hasAnomaly">正常</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button class="table-btn table-btn-primary" @click="handleTrace(row)">批次追踪</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-container">
        <el-pagination v-model:current-page="queryForm.current" v-model:page-size="queryForm.size" :page-sizes="[10, 20, 50, 100]" :total="total" layout="total, sizes, prev, pager, next, jumper" @size-change="fetchData" @current-change="fetchData" />
      </div>
    </div>

    <!-- 手动入库弹窗 -->
    <el-dialog v-model="adjustDialogVisible" title="手动入库" width="500px" destroy-on-close @close="resetAdjustForm">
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
        <el-form-item label="数量" prop="quantity">
          <el-input-number v-model="adjustForm.quantity" :min="0.01" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item label="单价" prop="unitPrice">
          <el-input-number v-model="adjustForm.unitPrice" :min="0" :precision="2" style="width: 100%" />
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
import { Search, Refresh, Plus } from '@element-plus/icons-vue'
import { getInventory, getAllWarehouses, adjustStock } from '@/api/inventory'
import { getMaterials } from '@/api/material'
import { getProducts } from '@/api/product'
import { getAllSuppliers } from '@/api/material'
import { formatDate, formatMoney, formatQuantity } from '@/utils'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'

const router = useRouter()

const handleTrace = (row) => {
  router.push({ path: '/inventory/trace', query: { itemType: row.itemType, keyword: row.batchNo } })
}

const queryForm = reactive({ current: 1, size: 10, itemType: '', warehouseId: null, keyword: '', hasAlert: null, hasAnomaly: null, spec: '', supplierId: null, batchStatus: '', startDate: '', endDate: '' })
const dateRange = ref([])
const statusFilter = ref('')
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const warehouses = ref([])
const suppliers = ref([])

// 手动入库相关
const adjustDialogVisible = ref(false)
const adjustFormRef = ref()
const adjustLoading = ref(false)
const adjustForm = reactive({
  itemType: 'PRODUCT',
  itemId: null,
  warehouseId: null,
  storageLocation: '',
  batchNo: '',
  quantity: 1,
  unitPrice: 0
})
const adjustRules = {
  itemType: [{ required: true, message: '请选择物料类型', trigger: 'change' }],
  itemId: [{ required: true, message: '请选择物料', trigger: 'change' }],
  warehouseId: [{ required: true, message: '请选择仓库', trigger: 'change' }],
  batchNo: [{ required: true, message: '请输入批次号', trigger: 'blur' }],
  quantity: [{ required: true, message: '请输入数量', trigger: 'blur' }],
  unitPrice: [{ required: true, message: '请输入单价', trigger: 'blur' }]
}
const itemOptions = ref([])

onMounted(() => { fetchData(); fetchWarehouses(); fetchSuppliers() })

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
  } finally { loading.value = false }
}
const fetchWarehouses = async () => { warehouses.value = await getAllWarehouses() || [] }
const fetchSuppliers = async () => { suppliers.value = await getAllSuppliers() || [] }
const handleSearch = () => { queryForm.current = 1; fetchData() }
const handleReset = () => { Object.assign(queryForm, { itemType: '', warehouseId: null, keyword: '', hasAlert: null, hasAnomaly: null, spec: '', supplierId: null, batchStatus: '', startDate: '', endDate: '' }); dateRange.value = []; statusFilter.value = ''; handleSearch() }
const handleStatusFilterChange = (val) => {
  queryForm.hasAlert = val === 'alert' ? true : null
  queryForm.hasAnomaly = val === 'anomaly' ? true : null
  handleSearch()
}

const handleAdjust = () => {
  resetAdjustForm()
  adjustDialogVisible.value = true
  handleItemTypeChange('PRODUCT')
}

const resetAdjustForm = () => {
  Object.assign(adjustForm, {
    itemType: 'PRODUCT',
    itemId: null,
    warehouseId: null,
    storageLocation: '',
    batchNo: '',
    quantity: 1,
    unitPrice: 0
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
    await adjustStock(adjustForm)
    ElMessage.success('入库成功')
    adjustDialogVisible.value = false
    fetchData()
  } finally {
    adjustLoading.value = false
  }
}
</script>
