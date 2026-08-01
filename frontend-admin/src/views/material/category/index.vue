<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :model="queryForm" inline @submit.prevent="handleSearch">
        <el-form-item label="关键字">
          <el-input v-model="queryForm.keyword" placeholder="品类名称/编码" clearable style="width: 200px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item class="search-btn-group">
          <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
          <el-button type="primary" :icon="Plus" class="btn-add" @click="handleAdd">新增品类</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card" style="padding: 0">
      <el-table :data="filteredData" v-loading="loading" row-key="id" default-expand-all class="tree-table">
        <el-table-column prop="categoryName" label="品类名称" min-width="200" />
        <el-table-column prop="categoryCode" label="品类编码" width="140" />
        <el-table-column prop="sortOrder" label="排序" width="80" />
        <el-table-column prop="status" label="状态" width="100" >
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">{{ row.status === 1 ? '正常' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="150" show-overflow-tooltip />
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button class="table-btn table-btn-primary" @click="handleAddChild(row)">添加子级</el-button>
            <el-button class="table-btn table-btn-warning" @click="handleEdit(row)">编辑</el-button>
            <el-popconfirm title="确定删除？" @confirm="handleDelete(row.id)">
              <template #reference>
                <el-button class="table-btn table-btn-danger">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="500px" @close="handleDialogClose" style="padding: 0">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px" style="padding: 20px">
        <el-form-item label="上级品类">
          <el-tree-select
            v-model="form.parentId"
            :data="treeSelectData"
            :props="{ label: 'categoryName', value: 'id' }"
            placeholder="无（顶级品类）"
            clearable
            check-strictly
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="品类名称" prop="categoryName">
          <el-input v-model="form.categoryName" placeholder="请输入" />
        </el-form-item>
        <el-form-item label="品类编码">
          <el-input v-model="form.categoryCode" placeholder="请输入" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="0" style="width: 100%" />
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
        <div style="padding: 12px 20px; border-top: 1px solid #eef2f7; background: #fafbfc">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="submitLoading" @click="handleSubmit">确定</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { Search, Refresh, Plus } from '@element-plus/icons-vue'
import { getMaterialCategories, createMaterialCategory, updateMaterialCategory, deleteMaterialCategory } from '@/api/material'
import { ElMessage } from 'element-plus'

const queryForm = reactive({ keyword: '' })
const loading = ref(false)
const tableData = ref([])
const allData = ref([])
const treeSelectData = ref([])

const dialogVisible = ref(false)
const dialogTitle = ref('新增品类')
const submitLoading = ref(false)
const formRef = ref()
const form = reactive({ id: null, parentId: null, categoryName: '', categoryCode: '', sortOrder: 0, status: 1, remark: '' })
const rules = { categoryName: [{ required: true, message: '请输入品类名称', trigger: 'blur' }] }

// 过滤后的数据
const filteredData = computed(() => {
  if (!queryForm.keyword) return tableData.value
  const keyword = queryForm.keyword.toLowerCase()
  return filterTree(tableData.value, keyword)
})

const filterTree = (data, keyword) => {
  return data.filter(item => {
    const match = item.categoryName?.toLowerCase().includes(keyword) || item.categoryCode?.toLowerCase().includes(keyword)
    if (item.children?.length) {
      const filteredChildren = filterTree(item.children, keyword)
      if (filteredChildren.length) {
        item.children = filteredChildren
        return true
      }
    }
    return match
  }).map(item => ({ ...item }))
}

onMounted(() => fetchData())

const fetchData = async () => {
  loading.value = true
  try {
    const data = await getMaterialCategories()
    allData.value = data || []
    tableData.value = buildTree(data || [])
    treeSelectData.value = tableData.value
  } finally { loading.value = false }
}

const buildTree = (list, parentId = 0) => {
  return list.filter(item => item.parentId === parentId).map(item => ({
    ...item,
    children: buildTree(list, item.id)
  })).filter(item => item.children.length > 0 || item.parentId === parentId)
}

const resetForm = () => {
  Object.assign(form, { id: null, parentId: null, categoryName: '', categoryCode: '', sortOrder: 0, status: 1, remark: '' })
}

const handleDialogClose = () => {
  formRef.value?.resetFields()
  resetForm()
}

const handleSearch = () => { /* 前端过滤，无需请求 */ }
const handleReset = () => { queryForm.keyword = '' }

const handleAdd = () => {
  resetForm()
  dialogTitle.value = '新增品类'
  nextTick(() => formRef.value?.clearValidate())
  dialogVisible.value = true
}

const handleAddChild = (row) => {
  resetForm()
  form.parentId = row.id
  dialogTitle.value = '新增子品类'
  nextTick(() => formRef.value?.clearValidate())
  dialogVisible.value = true
}

const handleEdit = (row) => {
  resetForm()
  Object.assign(form, { ...row, parentId: row.parentId === 0 ? null : row.parentId })
  dialogTitle.value = '编辑品类'
  nextTick(() => formRef.value?.clearValidate())
  dialogVisible.value = true
}

const handleSubmit = async () => {
  await formRef.value.validate()
  submitLoading.value = true
  try {
    const submitData = { ...form, parentId: form.parentId || 0 }
    if (form.id) {
      await updateMaterialCategory(form.id, submitData)
      ElMessage.success('修改成功')
    } else {
      await createMaterialCategory(submitData)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    fetchData()
  } finally { submitLoading.value = false }
}

const handleDelete = async (id) => {
  await deleteMaterialCategory(id)
  ElMessage.success('删除成功')
  fetchData()
}
</script>

<style lang="scss" scoped>
.tree-table {
  :deep(.el-table__expand-icon) {
    margin-right: 8px;
  }
}
</style>
