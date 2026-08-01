<template>
  <div class="page-container">
    <!-- 搜索表单 -->
    <div class="search-form">
      <el-form :model="queryForm" inline @submit.prevent="handleSearch">
        <el-form-item label="关键字">
          <el-input v-model="queryForm.keyword" placeholder="入库单号/批次号" clearable style="width: 200px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="供应商">
          <el-select v-model="queryForm.supplierId" placeholder="请选择" clearable style="width: 180px">
            <el-option v-for="item in suppliers" :key="item.id" :label="item.supplierName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="入库日期">
          <el-date-picker
            v-model="dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            style="width: 260px"
          />
        </el-form-item>
        <el-form-item class="search-btn-group">
          <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
          <el-button type="primary" :icon="Plus" class="btn-add" @click="handleAdd">新增入库</el-button>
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

    <!-- 数据表格 -->
    <div class="card" style="padding: 0">
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="entryNo" label="入库单号" width="150" />
        <el-table-column prop="materialName" label="原料名称" min-width="120" />
        <el-table-column prop="batchNo" label="批次号" width="140" />
        <el-table-column prop="quantity" label="数量" width="100">
          <template #default="{ row }">
            {{ formatQuantity(row.quantity) }} {{ row.unit }}
          </template>
        </el-table-column>
        <el-table-column prop="unitPrice" label="单价" width="100">
          <template #default="{ row }">{{ formatMoney(row.unitPrice) }}</template>
        </el-table-column>
        <el-table-column prop="totalAmount" label="总金额" width="120">
          <template #default="{ row }">{{ formatMoney(row.totalAmount) }}</template>
        </el-table-column>
        <el-table-column prop="supplierName" label="供应商" min-width="140" />
        <el-table-column prop="warehouseName" label="入库仓库" width="120" />
        <el-table-column prop="entryDate" label="入库日期" width="110">
          <template #default="{ row }">{{ formatDate(row.entryDate) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="340" fixed="right">
          <template #default="{ row }">
            <el-button class="table-btn table-btn-warning" @click="handleEdit(row)">编辑</el-button>
            <el-button class="table-btn table-btn-info" @click="handleView(row)">详情</el-button>
            <el-button class="table-btn table-btn-primary" @click="handlePrint(row)">打印</el-button>
            <el-button class="table-btn table-btn-primary" @click="handleTrace(row)">追踪</el-button>
            <el-popconfirm title="确定要删除吗？" @confirm="handleDelete(row.id)">
              <template #reference>
                <el-button class="table-btn table-btn-danger">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-container">
        <el-pagination
          v-model:current-page="queryForm.current"
          v-model:page-size="queryForm.size"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="fetchData"
          @current-change="fetchData"
        />
      </div>
    </div>

    <!-- 新增/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="700px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="原料" prop="materialId">
              <el-select v-model="form.materialId" placeholder="请选择原料" filterable style="width: 100%">
                <el-option v-for="item in materials" :key="item.id" :label="item.materialName" :value="item.id">
                  <span>{{ item.materialCode }} - {{ item.materialName }}</span>
                </el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="批次号" prop="batchNo">
              <el-input v-model="form.batchNo" placeholder="请输入批次号" />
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
            <el-form-item label="入库日期" prop="entryDate">
              <el-date-picker v-model="form.entryDate" type="date" placeholder="选择日期" value-format="YYYY-MM-DD" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="供应商" prop="supplierId">
              <el-select v-model="form.supplierId" placeholder="请选择供应商" filterable style="width: 100%">
                <el-option v-for="item in suppliers" :key="item.id" :label="item.supplierName" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="来源地">
              <el-input v-model="form.originLocation" placeholder="省/市" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="仓库" prop="warehouseId">
              <el-select v-model="form.warehouseId" placeholder="请选择仓库" style="width: 100%">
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
            <el-form-item label="检验报告号">
              <el-input v-model="form.inspectionNo" placeholder="检验报告编号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="检验结果">
              <el-select v-model="form.inspectionResult" placeholder="请选择" style="width: 100%">
                <el-option label="合格" value="合格" />
                <el-option label="不合格" value="不合格" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="检验员">
              <el-input v-model="form.inspector" placeholder="检验员姓名" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注">
              <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="备注信息" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" title="入库详情" width="600px">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="入库单号">{{ detail.entryNo }}</el-descriptions-item>
        <el-descriptions-item label="原料名称">{{ detail.materialName }}</el-descriptions-item>
        <el-descriptions-item label="批次号">{{ detail.batchNo }}</el-descriptions-item>
        <el-descriptions-item label="数量">{{ detail.quantity }} {{ detail.unit }}</el-descriptions-item>
        <el-descriptions-item label="单价">{{ formatMoney(detail.unitPrice) }} 元</el-descriptions-item>
        <el-descriptions-item label="总金额">{{ formatMoney(detail.totalAmount) }} 元</el-descriptions-item>
        <el-descriptions-item label="供应商">{{ detail.supplierName }}</el-descriptions-item>
        <el-descriptions-item label="来源地">{{ detail.originLocation }}</el-descriptions-item>
        <el-descriptions-item label="入库仓库">{{ detail.warehouseName }}</el-descriptions-item>
        <el-descriptions-item label="库位">{{ detail.storageLocation }}</el-descriptions-item>
        <el-descriptions-item label="入库日期">{{ formatDate(detail.entryDate) }}</el-descriptions-item>
        <el-descriptions-item label="检验报告">{{ detail.inspectionNo }}</el-descriptions-item>
        <el-descriptions-item label="检验结果">{{ detail.inspectionResult }}</el-descriptions-item>
        <el-descriptions-item label="检验员">{{ detail.inspector }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">{{ detail.remark }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <!-- 批次追踪抽屉 -->
    <BatchTrace v-model="traceVisible" item-type="MATERIAL" :item-id="traceQuery.itemId" :batch-no="traceQuery.batchNo" />
  </div>
</template>

<script setup>
import { Search, Refresh, Plus, Download, Printer, ArrowDown } from '@element-plus/icons-vue'
import { getMaterialEntries, createMaterialEntry, updateMaterialEntry, deleteMaterialEntry, getMaterialEntry, exportMaterialEntriesToExcel, exportMaterialEntriesToPdf, printMaterialEntry } from '@/api/material'
import { getAllMaterials, getAllSuppliers } from '@/api/material'
import { getAllWarehouses } from '@/api/inventory'
import { formatDate, formatMoney, formatQuantity, downloadBlob } from '@/utils'
import BatchTrace from '@/components/BatchTrace/index.vue'
import { ElMessage } from 'element-plus'

// 批次追踪相关
const traceVisible = ref(false)
const traceQuery = reactive({ itemId: null, batchNo: '' })

const handleTrace = (row) => {
  traceQuery.itemId = row.materialId
  traceQuery.batchNo = row.batchNo
  traceVisible.value = true
}

// 查询表单
const queryForm = reactive({
  current: 1,
  size: 10,
  keyword: '',
  supplierId: null,
  startDate: null,
  endDate: null
})

const dateRange = ref([])
const loading = ref(false)
const tableData = ref([])
const total = ref(0)

// 下拉数据
const materials = ref([])
const suppliers = ref([])
const warehouses = ref([])

// 弹窗
const dialogVisible = ref(false)
const dialogTitle = ref('新增入库')
const formRef = ref()
const submitLoading = ref(false)

const form = reactive({
  id: null,
  materialId: null,
  batchNo: '',
  quantity: null,
  unit: '公斤',
  unitPrice: null,
  supplierId: null,
  originLocation: '',
  warehouseId: null,
  storageLocation: '',
  entryDate: null,
  inspectionNo: '',
  inspectionResult: '',
  inspector: '',
  remark: ''
})

const rules = {
  materialId: [{ required: true, message: '请选择原料', trigger: 'change' }],
  batchNo: [{ required: true, message: '请输入批次号', trigger: 'blur' }],
  quantity: [{ required: true, message: '请输入数量', trigger: 'blur' }],
  unit: [{ required: true, message: '请选择单位', trigger: 'change' }],
  unitPrice: [{ required: true, message: '请输入单价', trigger: 'blur' }],
  supplierId: [{ required: true, message: '请选择供应商', trigger: 'change' }],
  warehouseId: [{ required: true, message: '请选择仓库', trigger: 'change' }],
  entryDate: [{ required: true, message: '请选择入库日期', trigger: 'change' }]
}

// 详情
const detailVisible = ref(false)
const detail = ref({})

onMounted(() => {
  fetchData()
  fetchOptions()
})

const fetchData = async () => {
  loading.value = true
  try {
    if (dateRange.value?.length === 2) {
      queryForm.startDate = dateRange.value[0]
      queryForm.endDate = dateRange.value[1]
    } else {
      queryForm.startDate = null
      queryForm.endDate = null
    }
    const res = await getMaterialEntries(queryForm)
    tableData.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

const fetchOptions = async () => {
  try {
    const [m, s, w] = await Promise.all([
      getAllMaterials(),
      getAllSuppliers(),
      getAllWarehouses()
    ])
    materials.value = m || []
    suppliers.value = s || []
    warehouses.value = w || []
  } catch (error) {
    console.error('Failed to fetch options:', error)
  }
}

const handleSearch = () => {
  queryForm.current = 1
  fetchData()
}

const handleReset = () => {
  queryForm.keyword = ''
  queryForm.supplierId = null
  dateRange.value = []
  handleSearch()
}

const resetForm = () => {
  Object.assign(form, {
    id: null,
    materialId: null,
    batchNo: '',
    quantity: null,
    unit: '公斤',
    unitPrice: null,
    supplierId: null,
    originLocation: '',
    warehouseId: null,
    storageLocation: '',
    entryDate: null,
    inspectionNo: '',
    inspectionResult: '',
    inspector: '',
    remark: ''
  })
}

const handleAdd = () => {
  resetForm()
  dialogTitle.value = '新增入库'
  dialogVisible.value = true
}

const handleEdit = (row) => {
  resetForm()
  Object.assign(form, row)
  dialogTitle.value = '编辑入库'
  dialogVisible.value = true
}

const handleView = async (row) => {
  const data = await getMaterialEntry(row.id)
  detail.value = data
  detailVisible.value = true
}

const handleDelete = async (id) => {
  await deleteMaterialEntry(id)
  ElMessage.success('删除成功')
  fetchData()
}

const handleSubmit = async () => {
  await formRef.value.validate()
  submitLoading.value = true
  try {
    if (form.id) {
      await updateMaterialEntry(form.id, form)
      ElMessage.success('修改成功')
    } else {
      await createMaterialEntry(form)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    fetchData()
  } finally {
    submitLoading.value = false
  }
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
      blob = await exportMaterialEntriesToExcel(params)
      filename = `入库记录_${new Date().toISOString().slice(0, 10)}.xlsx`
    } else {
      blob = await exportMaterialEntriesToPdf(params)
      filename = `入库记录_${new Date().toISOString().slice(0, 10)}.pdf`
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
    const blob = await printMaterialEntry(row.id)
    downloadBlob(blob, `入库单_${row.entryNo}.pdf`)
    ElMessage.success('打印文件已下载')
  } catch (error) {
    ElMessage.error('打印失败')
  }
}
</script>
