<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :model="queryForm" inline @submit.prevent="handleSearch">
        <el-form-item label="关键字">
          <el-input v-model="queryForm.keyword" placeholder="出库单号/批次号" clearable style="width: 200px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="客户">
          <el-select v-model="queryForm.customerId" placeholder="请选择" clearable style="width: 180px">
            <el-option v-for="item in customers" :key="item.id" :label="item.customerName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="出库日期">
          <el-date-picker v-model="dateRange" type="daterange" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" value-format="YYYY-MM-DD" style="width: 260px" />
        </el-form-item>
        <el-form-item class="search-btn-group">
          <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
          <el-button type="primary" :icon="Plus" class="btn-add" @click="handleAdd">新增出库</el-button>
          <el-dropdown @command="handleExport" trigger="click" style="margin-left: 12px;">
            <el-button :icon="Download">
              导出<el-icon class="el-icon--right"><arrow-down /></el-icon>
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="excel">导出 Excel</el-dropdown-item>
                <el-dropdown-item command="pdf">导出 PDF</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </el-form-item>
      </el-form>
    </div>

    <div class="card" style="padding: 0">
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="outboundNo" label="出库单号" width="150" />
        <el-table-column prop="productName" label="产品名称" min-width="120" />
        <el-table-column prop="batchNo" label="批次号" width="140" />
        <el-table-column prop="quantity" label="数量" width="100" >
          <template #default="{ row }">{{ formatQuantity(row.quantity) }} {{ row.unit }}</template>
        </el-table-column>
        <el-table-column prop="unitPrice" label="单价" width="100" >
          <template #default="{ row }">{{ formatMoney(row.unitPrice) }}</template>
        </el-table-column>
        <el-table-column prop="totalAmount" label="总金额" width="120" >
          <template #default="{ row }">{{ formatMoney(row.totalAmount) }}</template>
        </el-table-column>
        <el-table-column prop="customerName" label="客户" min-width="140" />
        <el-table-column prop="warehouseName" label="出库仓库" width="120" />
        <el-table-column prop="outboundDate" label="出库日期" width="110">
          <template #default="{ row }">{{ formatDate(row.outboundDate) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="340" fixed="right">
          <template #default="{ row }">
            <el-button class="table-btn table-btn-warning" @click="handleEdit(row)">编辑</el-button>
            <el-button class="table-btn table-btn-info" @click="handleView(row)">详情</el-button>
            <el-button class="table-btn table-btn-primary" @click="handlePrint(row)">打印</el-button>
            <el-button class="table-btn table-btn-primary" @click="handleTrace(row)">追踪</el-button>
            <el-popconfirm title="确定要删除吗？" @confirm="handleDelete(row.id)">
              <template #reference><el-button class="table-btn table-btn-danger">删除</el-button></template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-container">
        <el-pagination v-model:current-page="queryForm.current" v-model:page-size="queryForm.size" :page-sizes="[10, 20, 50, 100]" :total="total" layout="total, sizes, prev, pager, next, jumper" @size-change="fetchData" @current-change="fetchData" />
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="700px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="产品" prop="productId">
              <el-select v-model="form.productId" placeholder="请选择" filterable style="width: 100%" @change="handleProductChange">
                <el-option v-for="item in products" :key="item.id" :label="item.productName" :value="item.id">
                  <span>{{ item.productCode }} - {{ item.productName }}</span>
                </el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="批次号" prop="batchNo">
              <el-select v-model="form.batchNo" placeholder="请先选择产品和仓库" filterable style="width: 100%" @change="handleBatchChange">
                <el-option v-for="item in batchOptions" :key="item.batchNo" :label="item.batchNo" :value="item.batchNo" :disabled="item.batchStatus === 'FROZEN'">
                  <span>{{ item.batchNo }}</span>
                  <span style="float: right; color: #8c8c8c; font-size: 12px">
                    可用 {{ formatQuantity(item.quantity) }} 公斤
                    <el-tag v-if="item.batchStatus === 'FROZEN'" type="danger" size="small" style="margin-left: 4px">冻结</el-tag>
                  </span>
                </el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="数量" prop="quantity">
              <el-input-number v-model="form.quantity" :min="0.01" :precision="2" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="单位" prop="unit">
              <el-select v-model="form.unit" placeholder="请选择" style="width: 100%">
                <el-option label="公斤" value="公斤" />
                <el-option label="吨" value="吨" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="单价" prop="unitPrice">
              <el-input-number v-model="form.unitPrice" :min="0" :precision="2" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="出库日期" prop="outboundDate">
              <el-date-picker v-model="form.outboundDate" type="date" placeholder="选择日期" value-format="YYYY-MM-DD" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="客户" prop="customerId">
              <el-select v-model="form.customerId" placeholder="请选择" filterable style="width: 100%">
                <el-option v-for="item in customers" :key="item.id" :label="item.customerName" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="发出地">
              <el-input v-model="form.destination" placeholder="省/市" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="仓库" prop="warehouseId">
              <el-select v-model="form.warehouseId" placeholder="请选择" style="width: 100%" @change="handleWarehouseChange">
                <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="库位">
              <el-input v-model="form.storageLocation" placeholder="库位编号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="运输方式">
              <el-select v-model="form.transportMethod" placeholder="请选择" style="width: 100%">
                <el-option label="公路" value="公路" />
                <el-option label="铁路" value="铁路" />
                <el-option label="海运" value="海运" />
                <el-option label="空运" value="空运" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="承运商">
              <el-input v-model="form.transporter" placeholder="承运商名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="运单号">
              <el-input v-model="form.trackingNo" placeholder="运单号" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注">
              <el-input v-model="form.remark" type="textarea" :rows="2" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="出库详情" width="600px">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="出库单号">{{ detail.outboundNo }}</el-descriptions-item>
        <el-descriptions-item label="产品名称">{{ detail.productName }}</el-descriptions-item>
        <el-descriptions-item label="批次号">{{ detail.batchNo }}</el-descriptions-item>
        <el-descriptions-item label="数量">{{ detail.quantity }} {{ detail.unit }}</el-descriptions-item>
        <el-descriptions-item label="单价">{{ formatMoney(detail.unitPrice) }} 元</el-descriptions-item>
        <el-descriptions-item label="总金额">{{ formatMoney(detail.totalAmount) }} 元</el-descriptions-item>
        <el-descriptions-item label="客户">{{ detail.customerName }}</el-descriptions-item>
        <el-descriptions-item label="发出地">{{ detail.destination }}</el-descriptions-item>
        <el-descriptions-item label="出库仓库">{{ detail.warehouseName }}</el-descriptions-item>
        <el-descriptions-item label="库位">{{ detail.storageLocation }}</el-descriptions-item>
        <el-descriptions-item label="出库日期">{{ formatDate(detail.outboundDate) }}</el-descriptions-item>
        <el-descriptions-item label="运输方式">{{ detail.transportMethod }}</el-descriptions-item>
        <el-descriptions-item label="承运商">{{ detail.transporter }}</el-descriptions-item>
        <el-descriptions-item label="运单号">{{ detail.trackingNo }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">{{ detail.remark }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <!-- 批次追踪抽屉 -->
    <BatchTrace v-model="traceVisible" item-type="PRODUCT" :item-id="traceQuery.itemId" :batch-no="traceQuery.batchNo" />
  </div>
</template>

<script setup>
import { Search, Refresh, Plus, Download, ArrowDown } from '@element-plus/icons-vue'
import { getProductOutbounds, createProductOutbound, updateProductOutbound, deleteProductOutbound, getProductOutbound, getAllProducts, getAllCustomers, exportProductOutboundsToExcel, exportProductOutboundsToPdf, printProductOutbound } from '@/api/product'
import { getAllWarehouses, getInventory } from '@/api/inventory'
import { formatDate, formatMoney, formatQuantity, downloadBlob } from '@/utils'
import BatchTrace from '@/components/BatchTrace/index.vue'

// 批次追踪相关
const traceVisible = ref(false)
const traceQuery = reactive({ itemId: null, batchNo: '' })

const handleTrace = (row) => {
  traceQuery.itemId = row.productId
  traceQuery.batchNo = row.batchNo
  traceVisible.value = true
}
import { ElMessage } from 'element-plus'

const queryForm = reactive({ current: 1, size: 10, keyword: '', customerId: null, startDate: null, endDate: null })
const dateRange = ref([])
const loading = ref(false)
const tableData = ref([])
const total = ref(0)

const products = ref([])
const customers = ref([])
const warehouses = ref([])

const dialogVisible = ref(false)
const dialogTitle = ref('新增出库')
const formRef = ref()
const submitLoading = ref(false)
const form = reactive({
  id: null, productId: null, batchNo: '', quantity: null, unit: '公斤', unitPrice: null,
  customerId: null, destination: '', warehouseId: null, storageLocation: '', outboundDate: null,
  transportMethod: '', transporter: '', trackingNo: '', remark: ''
})

const rules = {
  productId: [{ required: true, message: '请选择产品', trigger: 'change' }],
  batchNo: [{ required: true, message: '请选择出库批次', trigger: 'change' }],
  quantity: [{ required: true, message: '请输入数量', trigger: 'blur' }],
  unit: [{ required: true, message: '请选择单位', trigger: 'change' }],
  unitPrice: [{ required: true, message: '请输入单价', trigger: 'blur' }],
  customerId: [{ required: true, message: '请选择客户', trigger: 'change' }],
  warehouseId: [{ required: true, message: '请选择仓库', trigger: 'change' }],
  outboundDate: [{ required: true, message: '请选择出库日期', trigger: 'change' }]
}

// 可选批次（按产品+仓库联动的真实库存批次）
const batchOptions = ref([])

const fetchBatchOptions = async () => {
  if (!form.productId || !form.warehouseId) {
    batchOptions.value = []
    return
  }
  try {
    const res = await getInventory({ current: 1, size: 100, itemType: 'PRODUCT', itemId: form.productId, warehouseId: form.warehouseId })
    batchOptions.value = res.records || []
    // 编辑时若原批次已出清，保留原批次选项用于展示
    if (form.batchNo && !batchOptions.value.some(b => b.batchNo === form.batchNo)) {
      batchOptions.value = [{ batchNo: form.batchNo, quantity: 0, batchStatus: 'NORMAL' }, ...batchOptions.value]
    }
  } catch (e) { console.error(e) }
}

const handleProductChange = () => { form.batchNo = ''; fetchBatchOptions() }
const handleWarehouseChange = () => { form.batchNo = ''; fetchBatchOptions() }
// 选中批次后带出该批次所在库位
const handleBatchChange = (batchNo) => {
  const row = batchOptions.value.find(b => b.batchNo === batchNo)
  if (row?.storageLocation) form.storageLocation = row.storageLocation
}

const detailVisible = ref(false)
const detail = ref({})

onMounted(() => { fetchData(); fetchOptions() })

const fetchData = async () => {
  loading.value = true
  try {
    if (dateRange.value?.length === 2) { queryForm.startDate = dateRange.value[0]; queryForm.endDate = dateRange.value[1] }
    else { queryForm.startDate = null; queryForm.endDate = null }
    const res = await getProductOutbounds(queryForm)
    tableData.value = res.records
    total.value = res.total
  } finally { loading.value = false }
}

const fetchOptions = async () => {
  try {
    const [p, c, w] = await Promise.all([getAllProducts(), getAllCustomers(), getAllWarehouses()])
    products.value = p || []
    customers.value = c || []
    warehouses.value = w || []
  } catch (e) { console.error(e) }
}

const handleSearch = () => { queryForm.current = 1; fetchData() }
const handleReset = () => { queryForm.keyword = ''; queryForm.customerId = null; dateRange.value = []; handleSearch() }

const resetForm = () => {
  Object.assign(form, { id: null, productId: null, batchNo: '', quantity: null, unit: '公斤', unitPrice: null, customerId: null, destination: '', warehouseId: null, storageLocation: '', outboundDate: null, transportMethod: '', transporter: '', trackingNo: '', remark: '' })
}

const handleAdd = () => { resetForm(); batchOptions.value = []; dialogTitle.value = '新增出库'; dialogVisible.value = true }
const handleEdit = (row) => { resetForm(); Object.assign(form, row); fetchBatchOptions(); dialogTitle.value = '编辑出库'; dialogVisible.value = true }
const handleView = async (row) => { detail.value = await getProductOutbound(row.id); detailVisible.value = true }
const handleDelete = async (id) => { await deleteProductOutbound(id); ElMessage.success('删除成功'); fetchData() }

const handleSubmit = async () => {
  await formRef.value.validate()
  submitLoading.value = true
  try {
    if (form.id) { await updateProductOutbound(form.id, form); ElMessage.success('修改成功') }
    else { await createProductOutbound(form); ElMessage.success('新增成功') }
    dialogVisible.value = false
    fetchData()
  } finally { submitLoading.value = false }
}

// 导出
const handleExport = async (type) => {
  try {
    const params = { ...queryForm }
    if (dateRange.value?.length === 2) {
      params.startDate = dateRange.value[0]
      params.endDate = dateRange.value[1]
    }
    let blob, filename
    if (type === 'excel') {
      blob = await exportProductOutboundsToExcel(params)
      filename = `出库记录_${new Date().toISOString().slice(0, 10)}.xlsx`
    } else {
      blob = await exportProductOutboundsToPdf(params)
      filename = `出库记录_${new Date().toISOString().slice(0, 10)}.pdf`
    }
    downloadBlob(blob, filename)
    ElMessage.success('导出成功')
  } catch (error) {
    ElMessage.error('导出失败')
  }
}

// 打印
const handlePrint = async (row) => {
  try {
    const blob = await printProductOutbound(row.id)
    downloadBlob(blob, `出库单_${row.outboundNo}.pdf`)
    ElMessage.success('打印文件已下载')
  } catch (error) {
    ElMessage.error('打印失败')
  }
}
</script>
