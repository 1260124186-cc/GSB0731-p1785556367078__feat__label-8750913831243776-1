<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :model="queryForm" inline @submit.prevent="handleSearch">
        <el-form-item label="仓库">
          <el-select v-model="queryForm.warehouseId" placeholder="请选择" clearable style="width: 160px">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键字">
          <el-input v-model="queryForm.keyword" placeholder="库位编号/名称" clearable style="width: 160px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item class="search-btn-group">
          <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
          <el-button type="primary" :icon="Plus" class="btn-add" @click="handleAdd">新增库位</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card" style="padding: 0">
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="locationCode" label="库位编号" width="120" />
        <el-table-column prop="locationName" label="库位名称" min-width="140" />
        <el-table-column prop="warehouseName" label="所属仓库" width="140" />
        <el-table-column prop="area" label="区域" width="100" />
        <el-table-column prop="capacity" label="容量" width="100"/>
        <el-table-column prop="status" label="状态" width="100" >
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">{{ row.status === 1 ? '正常' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="150" show-overflow-tooltip />
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button class="table-btn table-btn-warning" @click="handleEdit(row)">编辑</el-button>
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

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="500px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="所属仓库" prop="warehouseId">
          <el-select v-model="form.warehouseId" placeholder="请选择" style="width: 100%">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="库位编号" prop="locationCode">
          <el-input v-model="form.locationCode" placeholder="请输入" />
        </el-form-item>
        <el-form-item label="库位名称" prop="locationName">
          <el-input v-model="form.locationName" placeholder="请输入" />
        </el-form-item>
        <el-form-item label="区域">
          <el-input v-model="form.area" placeholder="如：A区、B区" />
        </el-form-item>
        <el-form-item label="容量">
          <el-input-number v-model="form.capacity" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">正常</el-radio>
            <el-radio :value="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { Search, Refresh, Plus } from '@element-plus/icons-vue'
import { getStorageLocations, createStorageLocation, updateStorageLocation, deleteStorageLocation, getAllWarehouses } from '@/api/inventory'
import { ElMessage } from 'element-plus'

const queryForm = reactive({ current: 1, size: 10, warehouseId: null, keyword: '' })
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const warehouses = ref([])

const dialogVisible = ref(false)
const dialogTitle = ref('新增库位')
const submitLoading = ref(false)
const formRef = ref()
const form = reactive({ id: null, warehouseId: null, locationCode: '', locationName: '', area: '', capacity: null, status: 1, remark: '' })
const rules = {
  warehouseId: [{ required: true, message: '请选择仓库', trigger: 'change' }],
  locationCode: [{ required: true, message: '请输入库位编号', trigger: 'blur' }]
}

onMounted(() => { fetchData(); fetchWarehouses() })

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getStorageLocations(queryForm)
    tableData.value = res.records || []
    total.value = res.total || 0
  } finally { loading.value = false }
}

const fetchWarehouses = async () => { warehouses.value = await getAllWarehouses() || [] }
const handleSearch = () => { queryForm.current = 1; fetchData() }
const handleReset = () => { queryForm.warehouseId = null; queryForm.keyword = ''; handleSearch() }

const resetForm = () => Object.assign(form, { id: null, warehouseId: null, locationCode: '', locationName: '', area: '', capacity: null, status: 1, remark: '' })

const handleAdd = () => { resetForm(); dialogTitle.value = '新增库位'; dialogVisible.value = true }
const handleEdit = (row) => { Object.assign(form, row); dialogTitle.value = '编辑库位'; dialogVisible.value = true }

const handleSubmit = async () => {
  await formRef.value.validate()
  submitLoading.value = true
  try {
    if (form.id) { await updateStorageLocation(form.id, form); ElMessage.success('修改成功') }
    else { await createStorageLocation(form); ElMessage.success('新增成功') }
    dialogVisible.value = false
    fetchData()
  } finally { submitLoading.value = false }
}

const handleDelete = async (id) => { await deleteStorageLocation(id); ElMessage.success('删除成功'); fetchData() }
</script>
