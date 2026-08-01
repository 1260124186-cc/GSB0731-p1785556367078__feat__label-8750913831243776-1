<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :model="queryForm" inline @submit.prevent="handleSearch">
        <el-form-item label="物料类型">
          <el-select v-model="queryForm.itemType" placeholder="请选择" clearable style="width: 110px">
            <el-option label="原料" value="MATERIAL" />
            <el-option label="产品" value="PRODUCT" />
          </el-select>
        </el-form-item>
        <el-form-item label="仓库">
          <el-select v-model="queryForm.warehouseId" placeholder="请选择" clearable style="width: 140px">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="规格">
          <el-input v-model="queryForm.spec" placeholder="规格关键字" clearable style="width: 130px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="供应商">
          <el-select v-model="queryForm.supplierId" placeholder="请选择" clearable filterable style="width: 150px">
            <el-option v-for="item in suppliers" :key="item.id" :label="item.supplierName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="入库时间">
          <el-date-picker v-model="dateRange" type="daterange" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" value-format="YYYY-MM-DD" style="width: 240px" />
        </el-form-item>
        <el-form-item label="有效状态">
          <el-select v-model="queryForm.validStatus" placeholder="请选择" clearable style="width: 110px">
            <el-option label="有效" value="NORMAL" />
            <el-option label="临期" value="EXPIRING" />
            <el-option label="已过期" value="EXPIRED" />
          </el-select>
        </el-form-item>
        <el-form-item label="批次号">
          <el-input v-model="queryForm.keyword" placeholder="批次号" clearable style="width: 130px" @keyup.enter="handleSearch" />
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
        <el-table-column prop="itemType" label="类型" width="70" >
          <template #default="{ row }">
            <el-tag :type="row.itemType === 'MATERIAL' ? 'primary' : 'success'" size="small">
              {{ row.itemType === 'MATERIAL' ? '原料' : '产品' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="itemCode" label="编号" width="110" />
        <el-table-column prop="itemName" label="名称" min-width="130" />
        <el-table-column prop="spec" label="规格" min-width="120" show-overflow-tooltip>
          <template #default="{ row }">{{ row.spec || '--' }}</template>
        </el-table-column>
        <el-table-column prop="warehouseName" label="仓库" width="110" />
        <el-table-column prop="storageLocation" label="库位" width="90" />
        <el-table-column prop="batchNo" label="批次号" width="130" />
        <el-table-column prop="batchStatus" label="批次状态" width="90">
          <template #default="{ row }">
            <el-tag :type="batchStatusTagType(row.batchStatus)" size="small">{{ batchStatusName(row.batchStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="quantity" label="库存数量" width="130">
          <template #default="{ row }">{{ formatQuantity(row.quantity) }} {{ row.unit }}</template>
        </el-table-column>
        <el-table-column prop="avgCost" label="平均成本" width="100">
          <template #default="{ row }">{{ formatMoney(row.avgCost) }}</template>
        </el-table-column>
        <el-table-column prop="totalValue" label="库存价值" width="120">
          <template #default="{ row }">{{ formatMoney(row.totalValue) }}</template>
        </el-table-column>
        <el-table-column prop="productionDate" label="入库日期" width="105">
          <template #default="{ row }">{{ row.productionDate ? formatDate(row.productionDate) : '--' }}</template>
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
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button class="table-btn table-btn-primary" @click="handleTrace(row)">追踪</el-button>
            <el-popconfirm v-if="canManage" :title="row.batchStatus === 'FROZEN' ? '确定要解冻该批次吗？' : '确定要冻结该批次吗？冻结后禁止出库'" @confirm="handleBatchStatus(row)">
              <template #reference>
                <el-button :class="row.batchStatus === 'FROZEN' ? 'table-btn table-btn-info' : 'table-btn table-btn-warning'">
                  {{ row.batchStatus === 'FROZEN' ? '解冻' : '冻结' }}
                </el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-container">
        <el-pagination v-model:current-page="queryForm.current" v-model:page-size="queryForm.size" :page-sizes="[10, 20, 50, 100]" :total="total" layout="total, sizes, prev, pager, next, jumper" @size-change="fetchData" @current-change="fetchData" />
      </div>
    </div>

    <!-- 库存调整弹窗 -->
    <el-dialog v-model="adjustDialogVisible" title="库存调整" width="500px" destroy-on-close @close="resetAdjustForm">
      <el-form ref="adjustFormRef" :model="adjustForm" :rules="adjustRules" label-width="100px">
        <el-form-item label="调整方向" prop="direction">
          <el-radio-group v-model="adjustForm.direction" @change="handleDirectionChange">
            <el-radio-button label="IN">增加</el-radio-button>
            <el-radio-button label="OUT">减少</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="物料类型" prop="itemType">
          <el-select v-model="adjustForm.itemType" placeholder="请选择" style="width: 100%" @change="handleItemTypeChange">
            <el-option label="原料" value="MATERIAL" />
            <el-option label="产品" value="PRODUCT" />
          </el-select>
        </el-form-item>
        <el-form-item label="物料" prop="itemId">
          <el-select v-model="adjustForm.itemId" placeholder="请选择" style="width: 100%" filterable @change="fetchBatchOptions">
            <el-option v-for="item in itemOptions" :key="item.id" :label="`${item.code} - ${item.name}`" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="仓库" prop="warehouseId">
          <el-select v-model="adjustForm.warehouseId" placeholder="请选择" style="width: 100%" @change="fetchBatchOptions">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="库位">
          <el-input v-model="adjustForm.storageLocation" placeholder="请输入库位" />
        </el-form-item>
        <el-form-item label="批次号" prop="batchNo">
          <el-select v-if="adjustForm.direction === 'OUT'" v-model="adjustForm.batchNo" placeholder="请选择要减少的批次" filterable style="width: 100%">
            <el-option v-for="item in batchOptions" :key="item.batchNo" :label="item.batchNo" :value="item.batchNo" :disabled="item.batchStatus === 'FROZEN'">
              <span>{{ item.batchNo }}</span>
              <span style="float: right; color: #8c8c8c; font-size: 12px">
                可用 {{ formatQuantity(item.quantity) }} 公斤
                <el-tag v-if="item.batchStatus === 'FROZEN'" type="danger" size="small" style="margin-left: 4px">冻结</el-tag>
              </span>
            </el-option>
          </el-select>
          <el-input v-else v-model="adjustForm.batchNo" placeholder="请输入批次号" />
        </el-form-item>
        <el-form-item label="调整数量" prop="quantity">
          <el-input-number v-model="adjustForm.quantity" :min="0.01" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item v-if="adjustForm.direction === 'IN'" label="单价" prop="unitPrice">
          <el-input-number v-model="adjustForm.unitPrice" :min="0" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="adjustForm.remark" placeholder="请输入调整原因备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="adjustDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="adjustLoading" @click="handleAdjustSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 批次追踪抽屉 -->
    <BatchTrace v-model="traceVisible" :item-type="traceQuery.itemType" :item-id="traceQuery.itemId" :batch-no="traceQuery.batchNo" />
  </div>
</template>

<script setup>
import { Search, Refresh, Plus } from '@element-plus/icons-vue'
import { getInventory, getAllWarehouses, adjustStock, updateBatchStatus } from '@/api/inventory'
import { getMaterials, getAllSuppliers } from '@/api/material'
import { getProducts } from '@/api/product'
import { formatDate, formatMoney, formatQuantity, batchStatusName, batchStatusTagType } from '@/utils'
import BatchTrace from '@/components/BatchTrace/index.vue'
import { useUserStore } from '@/store'
import { ElMessage } from 'element-plus'

const userStore = useUserStore()
const canManage = computed(() => userStore.hasRole('ADMIN') || userStore.hasRole('WAREHOUSE'))

const dateRange = ref([])
const queryForm = reactive({ current: 1, size: 10, itemType: '', warehouseId: null, spec: '', supplierId: null, validStatus: '', keyword: '' })
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const warehouses = ref([])
const suppliers = ref([])

// 批次追踪相关
const traceVisible = ref(false)
const traceQuery = reactive({ itemType: '', itemId: null, batchNo: '' })

// 库存调整相关
const adjustDialogVisible = ref(false)
const adjustFormRef = ref()
const adjustLoading = ref(false)
const adjustForm = reactive({
  direction: 'IN',
  itemType: 'PRODUCT',
  itemId: null,
  warehouseId: null,
  storageLocation: '',
  batchNo: '',
  quantity: 1,
  unitPrice: 0,
  remark: ''
})
const adjustRules = computed(() => ({
  direction: [{ required: true, message: '请选择调整方向', trigger: 'change' }],
  itemType: [{ required: true, message: '请选择物料类型', trigger: 'change' }],
  itemId: [{ required: true, message: '请选择物料', trigger: 'change' }],
  warehouseId: [{ required: true, message: '请选择仓库', trigger: 'change' }],
  batchNo: [{ required: true, message: adjustForm.direction === 'OUT' ? '请选择批次' : '请输入批次号', trigger: adjustForm.direction === 'OUT' ? 'change' : 'blur' }],
  quantity: [{ required: true, message: '请输入调整数量', trigger: 'blur' }],
  unitPrice: adjustForm.direction === 'IN' ? [{ required: true, message: '请输入单价', trigger: 'blur' }] : []
}))
const itemOptions = ref([])
// 减少方向时的可选批次（按物料+仓库联动的真实库存批次）
const batchOptions = ref([])

const fetchBatchOptions = async () => {
  if (adjustForm.direction !== 'OUT' || !adjustForm.itemId || !adjustForm.warehouseId) {
    batchOptions.value = []
    return
  }
  try {
    const res = await getInventory({ current: 1, size: 100, itemType: adjustForm.itemType, itemId: adjustForm.itemId, warehouseId: adjustForm.warehouseId })
    batchOptions.value = res.records || []
  } catch (e) { console.error(e) }
}

const handleDirectionChange = () => {
  adjustForm.batchNo = ''
  adjustFormRef.value?.clearValidate('batchNo')
  fetchBatchOptions()
}

onMounted(() => { fetchData(); fetchWarehouses(); fetchSuppliers() })

const buildParams = () => {
  const params = { ...queryForm }
  if (dateRange.value?.length === 2) {
    params.startDate = dateRange.value[0]
    params.endDate = dateRange.value[1]
  } else {
    params.startDate = ''
    params.endDate = ''
  }
  return params
}

const fetchData = async () => { loading.value = true; try { const res = await getInventory(buildParams()); tableData.value = res.records; total.value = res.total } finally { loading.value = false } }
const fetchWarehouses = async () => { warehouses.value = await getAllWarehouses() || [] }
const fetchSuppliers = async () => { suppliers.value = await getAllSuppliers() || [] }
const handleSearch = () => { queryForm.current = 1; fetchData() }
const handleReset = () => {
  dateRange.value = []
  Object.assign(queryForm, { itemType: '', warehouseId: null, spec: '', supplierId: null, validStatus: '', keyword: '' })
  handleSearch()
}

const handleAdjust = () => {
  resetAdjustForm()
  adjustDialogVisible.value = true
  handleItemTypeChange('PRODUCT')
}

const resetAdjustForm = () => {
  Object.assign(adjustForm, {
    direction: 'IN',
    itemType: 'PRODUCT',
    itemId: null,
    warehouseId: null,
    storageLocation: '',
    batchNo: '',
    quantity: 1,
    unitPrice: 0,
    remark: ''
  })
  batchOptions.value = []
  adjustFormRef.value?.clearValidate()
}

const handleItemTypeChange = async (type) => {
  adjustForm.itemId = null
  adjustForm.batchNo = ''
  batchOptions.value = []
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
    ElMessage.success('调整成功')
    adjustDialogVisible.value = false
    fetchData()
  } finally {
    adjustLoading.value = false
  }
}

// 批次追踪
const handleTrace = (row) => {
  traceQuery.itemType = row.itemType
  traceQuery.itemId = row.itemId
  traceQuery.batchNo = row.batchNo
  traceVisible.value = true
}

// 冻结/解冻批次
const handleBatchStatus = async (row) => {
  const target = row.batchStatus === 'FROZEN' ? 'NORMAL' : 'FROZEN'
  await updateBatchStatus(row.id, target)
  ElMessage.success(target === 'FROZEN' ? '批次已冻结' : '批次已解冻')
  fetchData()
}
</script>
