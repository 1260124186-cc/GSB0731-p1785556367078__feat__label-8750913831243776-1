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
        <el-form-item label="关键字">
          <el-input v-model="queryForm.keyword" placeholder="批次号" clearable style="width: 160px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item class="search-btn-group">
          <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
          <el-button type="success" :icon="Plus" class="btn-add" @click="handleAdjust">手动调整</el-button>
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
        <el-table-column prop="batchNo" label="批次号" width="140">
          <template #default="{ row }">
            <el-link type="primary" @click="goToBatch(row)">{{ row.batchNo }}</el-link>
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
      </el-table>
      <div class="pagination-container">
        <el-pagination v-model:current-page="queryForm.current" v-model:page-size="queryForm.size" :page-sizes="[10, 20, 50, 100]" :total="total" layout="total, sizes, prev, pager, next, jumper" @size-change="fetchData" @current-change="fetchData" />
      </div>
    </div>

    <!-- 手动调整弹窗 -->
    <el-dialog v-model="adjustDialogVisible" :title="adjustForm.direction === 'OUT' ? '手动出库调整' : '手动入库调整'" width="500px" destroy-on-close @close="resetAdjustForm">
      <el-form ref="adjustFormRef" :model="adjustForm" :rules="adjustRules" label-width="100px">
        <el-form-item label="调整方向" prop="direction">
          <el-radio-group v-model="adjustForm.direction">
            <el-radio-button label="IN">入库增加</el-radio-button>
            <el-radio-button label="OUT">出库减少</el-radio-button>
          </el-radio-group>
        </el-form-item>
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
        <el-form-item v-if="adjustForm.direction === 'IN'" label="单价" prop="unitPrice">
          <el-input-number v-model="adjustForm.unitPrice" :min="0" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="adjustForm.remark" type="textarea" :rows="2" placeholder="调整原因" />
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
import { formatDate, formatMoney, formatQuantity } from '@/utils'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'

const router = useRouter()

const queryForm = reactive({ current: 1, size: 10, itemType: '', warehouseId: null, keyword: '' })
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const warehouses = ref([])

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
  unitPrice: 0,
  direction: 'IN',
  remark: ''
})
const adjustRules = computed(() => ({
  itemType: [{ required: true, message: '请选择物料类型', trigger: 'change' }],
  itemId: [{ required: true, message: '请选择物料', trigger: 'change' }],
  warehouseId: [{ required: true, message: '请选择仓库', trigger: 'change' }],
  batchNo: [{ required: true, message: '请输入批次号', trigger: 'blur' }],
  quantity: [{ required: true, message: '请输入数量', trigger: 'blur' }],
  unitPrice: adjustForm.direction === 'IN'
    ? [{ required: true, message: '请输入单价', trigger: 'blur' }]
    : []
}))
const itemOptions = ref([])

onMounted(() => { fetchData(); fetchWarehouses() })

const fetchData = async () => { loading.value = true; try { const res = await getInventory(queryForm); tableData.value = res.records; total.value = res.total } finally { loading.value = false } }
const fetchWarehouses = async () => { warehouses.value = await getAllWarehouses() || [] }
const handleSearch = () => { queryForm.current = 1; fetchData() }
const handleReset = () => { queryForm.itemType = ''; queryForm.warehouseId = null; queryForm.keyword = ''; handleSearch() }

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
    unitPrice: 0,
    direction: 'IN',
    remark: ''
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
    ElMessage.success(adjustForm.direction === 'OUT' ? '出库调整成功' : '入库调整成功')
    adjustDialogVisible.value = false
    fetchData()
  } finally {
    adjustLoading.value = false
  }
}

const goToBatch = (row) => {
  if (row.batchNo) {
    router.push({ path: '/inventory/batch', query: { keyword: row.batchNo, itemType: row.itemType } })
  }
}
</script>
