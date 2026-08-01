<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :model="queryForm" inline @submit.prevent="handleSearch">
        <el-form-item label="关键字">
          <el-input v-model="queryForm.keyword" placeholder="编号/名称" clearable style="width: 180px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="品类">
          <el-select v-model="queryForm.categoryId" placeholder="请选择" clearable style="width: 150px">
            <el-option v-for="item in categories" :key="item.id" :label="item.categoryName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item class="search-btn-group">
          <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
          <el-button type="primary" :icon="Plus" class="btn-add" @click="handleAdd">新增产品</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card" style="padding: 0">
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="productCode" label="产品编号" width="120" />
        <el-table-column prop="productName" label="产品名称" min-width="150" />
        <el-table-column prop="spec" label="规格" width="120" />
        <el-table-column prop="unit" label="单位" width="80" />
        <el-table-column prop="maxStock" label="最高库存" width="100" />
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">{{ row.status === 1 ? '启用' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button class="table-btn table-btn-warning" @click="handleEdit(row)">编辑</el-button>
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

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="500px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="产品编号" prop="productCode"><el-input v-model="form.productCode" /></el-form-item>
        <el-form-item label="产品名称" prop="productName"><el-input v-model="form.productName" /></el-form-item>
        <el-form-item label="品类"><el-select v-model="form.categoryId" placeholder="请选择" style="width: 100%"><el-option v-for="item in categories" :key="item.id" :label="item.categoryName" :value="item.id" /></el-select></el-form-item>
        <el-form-item label="规格"><el-input v-model="form.spec" /></el-form-item>
        <el-form-item label="单位" prop="unit"><el-select v-model="form.unit" style="width: 100%"><el-option label="公斤" value="公斤" /><el-option label="吨" value="吨" /></el-select></el-form-item>
        <el-form-item label="最高库存"><el-input-number v-model="form.maxStock" :min="0" :precision="2" style="width: 100%" /></el-form-item>
        <el-form-item label="状态"><el-radio-group v-model="form.status"><el-radio :value="1">启用</el-radio><el-radio :value="0">禁用</el-radio></el-radio-group></el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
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
import { getProducts, getProductCategories, createProduct, updateProduct, deleteProduct } from '@/api/product'
import { ElMessage } from 'element-plus'

const queryForm = reactive({ current: 1, size: 10, keyword: '', categoryId: null })
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const categories = ref([])

const dialogVisible = ref(false)
const dialogTitle = ref('新增产品')
const formRef = ref()
const submitLoading = ref(false)
const form = reactive({ id: null, productCode: '', productName: '', categoryId: null, spec: '', unit: '公斤', maxStock: null, status: 1, remark: '' })
const rules = { productCode: [{ required: true, message: '请输入编号', trigger: 'blur' }], productName: [{ required: true, message: '请输入名称', trigger: 'blur' }], unit: [{ required: true, message: '请选择单位', trigger: 'change' }] }

onMounted(() => { fetchData(); fetchCategories() })

const fetchData = async () => { loading.value = true; try { const res = await getProducts(queryForm); tableData.value = res.records; total.value = res.total } finally { loading.value = false } }
const fetchCategories = async () => { categories.value = await getProductCategories() || [] }
const handleSearch = () => { queryForm.current = 1; fetchData() }
const handleReset = () => { queryForm.keyword = ''; queryForm.categoryId = null; handleSearch() }
const resetForm = () => { Object.assign(form, { id: null, productCode: '', productName: '', categoryId: null, spec: '', unit: '公斤', maxStock: null, status: 1, remark: '' }) }
const handleAdd = () => { resetForm(); dialogTitle.value = '新增产品'; dialogVisible.value = true }
const handleEdit = (row) => { resetForm(); Object.assign(form, row); dialogTitle.value = '编辑产品'; dialogVisible.value = true }
const handleDelete = async (id) => { await deleteProduct(id); ElMessage.success('删除成功'); fetchData() }
const handleSubmit = async () => { await formRef.value.validate(); submitLoading.value = true; try { if (form.id) { await updateProduct(form.id, form); ElMessage.success('修改成功') } else { await createProduct(form); ElMessage.success('新增成功') } dialogVisible.value = false; fetchData() } finally { submitLoading.value = false } }
</script>
