<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :model="queryForm" inline @submit.prevent="handleSearch">
        <el-form-item label="时间范围">
          <el-date-picker v-model="dateRange" type="daterange" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" value-format="YYYY-MM-DD" style="width: 260px" />
        </el-form-item>
        <el-form-item label="物料类型">
          <el-select v-model="queryForm.itemType" placeholder="请选择" clearable style="width: 110px" @change="handleItemTypeChange">
            <el-option label="原料" value="MATERIAL" />
            <el-option label="产品" value="PRODUCT" />
          </el-select>
        </el-form-item>
        <el-form-item label="物料">
          <el-select v-model="queryForm.itemId" placeholder="请选择" clearable filterable style="width: 180px">
            <el-option v-for="item in itemOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="仓库">
          <el-select v-model="queryForm.warehouseId" placeholder="请选择" clearable style="width: 150px">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="异动类型">
          <el-select v-model="queryForm.changeType" placeholder="请选择" clearable style="width: 120px">
            <el-option label="入库" value="IN" />
            <el-option label="出库" value="OUT" />
            <el-option label="人工调整" value="ADJUST" />
          </el-select>
        </el-form-item>
        <el-form-item label="异常类型">
          <el-select v-model="queryForm.anomalyType" placeholder="请选择" clearable style="width: 130px">
            <el-option label="正常出入库" value="NORMAL" />
            <el-option label="人工调整" value="MANUAL_ADJUST" />
            <el-option label="异常波动" value="ABNORMAL" />
            <el-option label="重复操作" value="REPEAT" />
          </el-select>
        </el-form-item>
        <el-form-item label="库存来源">
          <el-select v-model="queryForm.bizType" placeholder="请选择" clearable style="width: 130px">
            <el-option label="原料入库" value="MATERIAL_ENTRY" />
            <el-option label="产品出库" value="PRODUCT_OUTBOUND" />
            <el-option label="手动调整" value="MANUAL_ADJUST" />
          </el-select>
        </el-form-item>
        <el-form-item label="操作人">
          <el-select v-model="queryForm.operatorId" placeholder="请选择" clearable filterable style="width: 130px">
            <el-option v-for="item in operators" :key="item.operatorId" :label="item.operatorName" :value="item.operatorId" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键字">
          <el-input v-model="queryForm.keyword" placeholder="批次号 / 单据号" clearable style="width: 160px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item class="search-btn-group">
          <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
          <el-button :icon="Download" @click="handleExport">导出</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card" style="padding: 0">
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="transTime" label="异动时间" width="150">
          <template #default="{ row }">{{ formatDateTime(row.transTime) }}</template>
        </el-table-column>
        <el-table-column prop="itemType" label="类型" width="70">
          <template #default="{ row }">
            <el-tag :type="row.itemType === 'MATERIAL' ? 'primary' : 'success'" size="small">{{ itemTypeName(row.itemType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="itemName" label="物料名称" min-width="140" />
        <el-table-column prop="warehouseName" label="仓库" width="110" />
        <el-table-column prop="batchNo" label="批次号" width="120" />
        <el-table-column prop="changeType" label="异动类型" width="90">
          <template #default="{ row }">
            <el-tag :type="changeTypeTagType(row.changeType)" size="small">{{ changeTypeName(row.changeType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="bizType" label="库存来源" width="100">
          <template #default="{ row }">{{ bizTypeName(row.bizType) }}</template>
        </el-table-column>
        <el-table-column prop="bizNo" label="单据号" width="130">
          <template #default="{ row }">{{ row.bizNo || '--' }}</template>
        </el-table-column>
        <el-table-column prop="changeQuantity" label="变动数量" width="110">
          <template #default="{ row }">
            <span :class="transQtySign(row) > 0 ? 'text-success' : 'text-danger'">
              {{ transQtySign(row) > 0 ? '+' : '-' }}{{ formatQuantity(Math.abs(Number(row.changeQuantity))) }} {{ row.unit }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="beforeQuantity" label="变动前" width="90">
          <template #default="{ row }">{{ formatQuantity(row.beforeQuantity) }}</template>
        </el-table-column>
        <el-table-column prop="afterQuantity" label="变动后" width="90">
          <template #default="{ row }">{{ formatQuantity(row.afterQuantity) }}</template>
        </el-table-column>
        <el-table-column prop="anomalyType" label="异常类型" width="100">
          <template #default="{ row }">
            <el-tag :type="anomalyTypeTagType(row.anomalyType)" size="small">{{ anomalyTypeName(row.anomalyType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="operatorName" label="操作人" width="100">
          <template #default="{ row }">{{ row.operatorName || '--' }}</template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip>
          <template #default="{ row }">{{ row.remark || '--' }}</template>
        </el-table-column>
      </el-table>
      <div class="pagination-container">
        <el-pagination v-model:current-page="queryForm.current" v-model:page-size="queryForm.size" :page-sizes="[10, 20, 50, 100]" :total="total" layout="total, sizes, prev, pager, next, jumper" @size-change="fetchData" @current-change="fetchData" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { Search, Refresh, Download } from '@element-plus/icons-vue'
import { getInventoryTransactions, exportInventoryTransactions, getAllWarehouses, getTransactionOperators } from '@/api/inventory'
import { getAllMaterials } from '@/api/material'
import { getAllProducts } from '@/api/product'
import {
  formatDateTime, formatQuantity, downloadBlob, itemTypeName,
  changeTypeName, changeTypeTagType, bizTypeName, anomalyTypeName, anomalyTypeTagType, transQtySign
} from '@/utils'
import { ElMessage } from 'element-plus'

const dateRange = ref([])
const queryForm = reactive({
  current: 1, size: 10, itemType: '', itemId: null, warehouseId: null,
  changeType: '', anomalyType: '', bizType: '', operatorId: null, keyword: '', startDate: '', endDate: ''
})
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const warehouses = ref([])
const operators = ref([])
const itemOptions = ref([])
const materialOptions = ref([])
const productOptions = ref([])

onMounted(() => { fetchData(); fetchWarehouses(); fetchOperators(); fetchItemOptions() })

const fetchWarehouses = async () => { warehouses.value = await getAllWarehouses() || [] }
const fetchOperators = async () => { operators.value = await getTransactionOperators() || [] }

// 预加载原料和产品选项，按物料类型联动
const fetchItemOptions = async () => {
  const [m, p] = await Promise.all([getAllMaterials(), getAllProducts()])
  materialOptions.value = (m || []).map(x => ({ id: x.id, name: `${x.materialCode} - ${x.materialName}` }))
  productOptions.value = (p || []).map(x => ({ id: x.id, name: `${x.productCode} - ${x.productName}` }))
  handleItemTypeChange(queryForm.itemType)
}

const handleItemTypeChange = (type) => {
  queryForm.itemId = null
  if (type === 'MATERIAL') itemOptions.value = materialOptions.value
  else if (type === 'PRODUCT') itemOptions.value = productOptions.value
  else itemOptions.value = [...materialOptions.value, ...productOptions.value]
}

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

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getInventoryTransactions(buildParams())
    tableData.value = res.records || []
    total.value = res.total || 0
  } finally { loading.value = false }
}

const handleSearch = () => { queryForm.current = 1; fetchData() }

const handleReset = () => {
  dateRange.value = []
  Object.assign(queryForm, { itemType: '', itemId: null, warehouseId: null, changeType: '', anomalyType: '', bizType: '', operatorId: null, keyword: '' })
  handleItemTypeChange('')
  handleSearch()
}

const handleExport = async () => {
  try {
    const blob = await exportInventoryTransactions(buildParams())
    downloadBlob(blob, `库存异动_${new Date().toISOString().slice(0, 10)}.xlsx`)
  } catch {
    ElMessage.error('导出失败')
  }
}
</script>
