<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :model="queryForm" inline @submit.prevent="handleSearch">
        <el-form-item label="关键字">
          <el-input v-model="queryForm.keyword" placeholder="编号/名称" clearable style="width: 200px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item class="search-btn-group">
          <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
          <el-button type="primary" :icon="Plus" class="btn-add" @click="handleAdd">新增仓库</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card" style="padding: 0">
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="warehouseCode" label="仓库编号" width="120" />
        <el-table-column prop="warehouseName" label="仓库名称" min-width="150" />
        <el-table-column prop="address" label="地址" min-width="200" show-overflow-tooltip />
        <el-table-column prop="manager" label="负责人" width="100" />
        <el-table-column prop="phone" label="联系电话" width="130" />
        <el-table-column prop="capacity" label="容量" width="100" />
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }"><el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">{{ row.status === 1 ? '启用' : '禁用' }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button class="table-btn table-btn-warning" @click="handleEdit(row)">编辑</el-button>
            <el-button class="table-btn table-btn-info" @click="handleLocations(row)">库位</el-button>
            <el-popconfirm title="确定要删除吗？" @confirm="handleDelete(row.id)"><template #reference><el-button class="table-btn table-btn-danger">删除</el-button></template></el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-container">
        <el-pagination v-model:current-page="queryForm.current" v-model:page-size="queryForm.size" :page-sizes="[10, 20, 50, 100]" :total="total" layout="total, sizes, prev, pager, next, jumper" @size-change="fetchData" @current-change="fetchData" />
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="500px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="仓库编号" prop="warehouseCode"><el-input v-model="form.warehouseCode" /></el-form-item>
        <el-form-item label="仓库名称" prop="warehouseName"><el-input v-model="form.warehouseName" /></el-form-item>
        <el-form-item label="地址"><el-input v-model="form.address" /></el-form-item>
        <el-form-item label="负责人"><el-input v-model="form.manager" /></el-form-item>
        <el-form-item label="联系电话"><el-input v-model="form.phone" /></el-form-item>
        <el-form-item label="容量"><el-input-number v-model="form.capacity" :min="0" style="width: 100%" /></el-form-item>
        <el-form-item label="状态"><el-radio-group v-model="form.status"><el-radio :value="1">启用</el-radio><el-radio :value="0">禁用</el-radio></el-radio-group></el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="dialogVisible = false">取消</el-button><el-button type="primary" :loading="submitLoading" @click="handleSubmit">确定</el-button></template>
    </el-dialog>

    <!-- 库位管理弹窗 -->
    <el-dialog v-model="locationVisible" :title="`${currentWarehouse?.warehouseName} - 库位管理`" width="700px">
      <div class="mb-md">
        <el-button type="primary" size="small" :icon="Plus" @click="handleAddLocation">新增库位</el-button>
      </div>
      <el-table :data="locations" border>
        <el-table-column prop="locationCode" label="库位编号" width="120" />
        <el-table-column prop="locationName" label="库位名称" min-width="120" />
        <el-table-column prop="area" label="区域" width="100" />
        <el-table-column prop="capacity" label="容量" width="80"/>
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }"><el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">{{ row.status === 1 ? '启用' : '禁用' }}</el-tag></template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <!-- 新增库位弹窗 -->
    <el-dialog v-model="addLocationVisible" title="新增库位" width="400px" append-to-body>
      <el-form ref="locationFormRef" :model="locationForm" :rules="locationRules" label-width="80px">
        <el-form-item label="库位编号" prop="locationCode"><el-input v-model="locationForm.locationCode" /></el-form-item>
        <el-form-item label="库位名称" prop="locationName"><el-input v-model="locationForm.locationName" /></el-form-item>
        <el-form-item label="区域"><el-input v-model="locationForm.area" /></el-form-item>
        <el-form-item label="容量"><el-input-number v-model="locationForm.capacity" :min="0" style="width: 100%" /></el-form-item>
        <el-form-item label="状态"><el-radio-group v-model="locationForm.status"><el-radio :value="1">启用</el-radio><el-radio :value="0">禁用</el-radio></el-radio-group></el-form-item>
      </el-form>
      <template #footer><el-button @click="addLocationVisible = false">取消</el-button><el-button type="primary" :loading="locationLoading" @click="handleSubmitLocation">确定</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { Search, Refresh, Plus } from '@element-plus/icons-vue'
import { getWarehouses, createWarehouse, updateWarehouse, deleteWarehouse, getWarehouseLocations, createWarehouseLocation } from '@/api/inventory'
import { ElMessage } from 'element-plus'

const queryForm = reactive({ current: 1, size: 10, keyword: '' })
const loading = ref(false)
const tableData = ref([])
const total = ref(0)

const dialogVisible = ref(false)
const dialogTitle = ref('新增仓库')
const formRef = ref()
const submitLoading = ref(false)
const form = reactive({ id: null, warehouseCode: '', warehouseName: '', address: '', manager: '', phone: '', capacity: null, status: 1, remark: '' })
const rules = { warehouseCode: [{ required: true, message: '请输入编号', trigger: 'blur' }], warehouseName: [{ required: true, message: '请输入名称', trigger: 'blur' }] }

const locationVisible = ref(false)
const locations = ref([])
const currentWarehouse = ref(null)

const addLocationVisible = ref(false)
const locationFormRef = ref()
const locationLoading = ref(false)
const locationForm = reactive({ locationCode: '', locationName: '', area: '', capacity: null, status: 1 })
const locationRules = { locationCode: [{ required: true, message: '请输入编号', trigger: 'blur' }], locationName: [{ required: true, message: '请输入名称', trigger: 'blur' }] }

onMounted(() => fetchData())

const fetchData = async () => { loading.value = true; try { const res = await getWarehouses(queryForm); tableData.value = res.records; total.value = res.total } finally { loading.value = false } }
const handleSearch = () => { queryForm.current = 1; fetchData() }
const handleReset = () => { queryForm.keyword = ''; handleSearch() }
const resetForm = () => { Object.assign(form, { id: null, warehouseCode: '', warehouseName: '', address: '', manager: '', phone: '', capacity: null, status: 1, remark: '' }) }
const handleAdd = () => { resetForm(); dialogTitle.value = '新增仓库'; dialogVisible.value = true }
const handleEdit = (row) => { resetForm(); Object.assign(form, row); dialogTitle.value = '编辑仓库'; dialogVisible.value = true }
const handleDelete = async (id) => { await deleteWarehouse(id); ElMessage.success('删除成功'); fetchData() }
const handleSubmit = async () => { await formRef.value.validate(); submitLoading.value = true; try { if (form.id) { await updateWarehouse(form.id, form); ElMessage.success('修改成功') } else { await createWarehouse(form); ElMessage.success('新增成功') } dialogVisible.value = false; fetchData() } finally { submitLoading.value = false } }

const handleLocations = async (row) => { currentWarehouse.value = row; locations.value = await getWarehouseLocations(row.id) || []; locationVisible.value = true }
const handleAddLocation = () => { Object.assign(locationForm, { locationCode: '', locationName: '', area: '', capacity: null, status: 1 }); addLocationVisible.value = true }
const handleSubmitLocation = async () => { await locationFormRef.value.validate(); locationLoading.value = true; try { await createWarehouseLocation(currentWarehouse.value.id, locationForm); ElMessage.success('新增成功'); locations.value = await getWarehouseLocations(currentWarehouse.value.id) || []; addLocationVisible.value = false } finally { locationLoading.value = false } }
</script>
