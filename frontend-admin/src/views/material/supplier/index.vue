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
          <el-button type="primary" :icon="Plus" class="btn-add" @click="handleAdd">新增供应商</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card" style="padding: 0">
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="supplierCode" label="供应商编号" width="120" />
        <el-table-column prop="supplierName" label="供应商名称" min-width="180" />
        <el-table-column prop="contactName" label="联系人" width="100" />
        <el-table-column prop="contactPhone" label="联系电话" width="130" />
        <el-table-column label="地区" width="150">
          <template #default="{ row }">{{ row.province }} {{ row.city }}</template>
        </el-table-column>
        <el-table-column prop="address" label="详细地址" min-width="200" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
              {{ row.status === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button class="table-btn table-btn-warning" @click="handleEdit(row)">编辑</el-button>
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

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="550px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="供应商编号" prop="supplierCode">
          <el-input v-model="form.supplierCode" placeholder="请输入" />
        </el-form-item>
        <el-form-item label="供应商名称" prop="supplierName">
          <el-input v-model="form.supplierName" placeholder="请输入" />
        </el-form-item>
        <el-form-item label="联系人" prop="contactName">
          <el-input v-model="form.contactName" placeholder="请输入" />
        </el-form-item>
        <el-form-item label="联系电话" prop="contactPhone">
          <el-input v-model="form.contactPhone" placeholder="请输入" />
        </el-form-item>
        <el-form-item label="省份">
          <el-input v-model="form.province" placeholder="请输入" />
        </el-form-item>
        <el-form-item label="城市">
          <el-input v-model="form.city" placeholder="请输入" />
        </el-form-item>
        <el-form-item label="详细地址">
          <el-input v-model="form.address" placeholder="请输入" />
        </el-form-item>
        <el-form-item label="开户银行">
          <el-input v-model="form.bankName" placeholder="请输入" />
        </el-form-item>
        <el-form-item label="银行账号">
          <el-input v-model="form.bankAccount" placeholder="请输入" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">启用</el-radio>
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
import { getSuppliers, createSupplier, updateSupplier, deleteSupplier } from '@/api/material'
import { validatePhone } from '@/utils/validate'
import { ElMessage } from 'element-plus'

const queryForm = reactive({ current: 1, size: 10, keyword: '' })
const loading = ref(false)
const tableData = ref([])
const total = ref(0)

const dialogVisible = ref(false)
const dialogTitle = ref('新增供应商')
const formRef = ref()
const submitLoading = ref(false)
const form = reactive({
  id: null, supplierCode: '', supplierName: '', contactName: '', contactPhone: '',
  province: '', city: '', address: '', bankName: '', bankAccount: '', status: 1, remark: ''
})

const rules = {
  supplierCode: [{ required: true, message: '请输入编号', trigger: 'blur' }],
  supplierName: [{ required: true, message: '请输入名称', trigger: 'blur' }],
  contactName: [{ required: true, message: '请输入联系人', trigger: 'blur' }],
  contactPhone: [
    { required: true, message: '请输入联系电话', trigger: 'blur' },
    { validator: validatePhone, trigger: 'blur' }
  ]
}

onMounted(() => fetchData())

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getSuppliers(queryForm)
    tableData.value = res.records
    total.value = res.total
  } finally { loading.value = false }
}

const handleSearch = () => { queryForm.current = 1; fetchData() }
const handleReset = () => { queryForm.keyword = ''; handleSearch() }

const resetForm = () => {
  Object.assign(form, { id: null, supplierCode: '', supplierName: '', contactName: '', contactPhone: '', province: '', city: '', address: '', bankName: '', bankAccount: '', status: 1, remark: '' })
}

const handleAdd = () => { resetForm(); dialogTitle.value = '新增供应商'; dialogVisible.value = true }
const handleEdit = (row) => { resetForm(); Object.assign(form, row); dialogTitle.value = '编辑供应商'; dialogVisible.value = true }
const handleDelete = async (id) => { await deleteSupplier(id); ElMessage.success('删除成功'); fetchData() }

const handleSubmit = async () => {
  await formRef.value.validate()
  submitLoading.value = true
  try {
    if (form.id) { await updateSupplier(form.id, form); ElMessage.success('修改成功') }
    else { await createSupplier(form); ElMessage.success('新增成功') }
    dialogVisible.value = false
    fetchData()
  } finally { submitLoading.value = false }
}
</script>
