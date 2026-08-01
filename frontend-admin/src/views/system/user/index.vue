<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :model="queryForm" inline @submit.prevent="handleSearch">
        <el-form-item label="关键字">
          <el-input v-model="queryForm.keyword" placeholder="用户名/姓名/手机号" clearable style="width: 200px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryForm.status" placeholder="请选择" clearable style="width: 120px">
            <el-option label="启用" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item class="search-btn-group">
          <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
          <el-button type="primary" :icon="Plus" class="btn-add" @click="handleAdd">新增用户</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card" style="padding: 0">
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="realName" label="姓名" width="100" />
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column prop="email" label="邮箱" min-width="180" />
        <el-table-column label="角色" min-width="150">
          <template #default="{ row }">
            <el-tag v-for="role in row.roles" :key="role.id" size="small" class="mr-sm">{{ role.roleName }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="80" >
          <template #default="{ row }">
            <el-switch v-model="row.status" :active-value="1" :inactive-value="0" @change="handleStatusChange(row)" />
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="170">
          <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button class="table-btn table-btn-warning" @click="handleEdit(row)">编辑</el-button>
            <el-popconfirm title="确定要删除吗？" @confirm="handleDelete(row.id)"><template #reference><el-button class="table-btn table-btn-danger">删除</el-button></template></el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-container">
        <el-pagination v-model:current-page="queryForm.current" v-model:page-size="queryForm.size" :page-sizes="[10, 20, 50, 100]" :total="total" layout="total, sizes, prev, pager, next, jumper" @size-change="fetchData" @current-change="fetchData" />
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="500px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="用户名" prop="username"><el-input v-model="form.username" :disabled="!!form.id" /></el-form-item>
        <el-form-item v-if="!form.id" label="密码" prop="password"><el-input v-model="form.password" type="password" show-password placeholder="默认密码: 123456" /></el-form-item>
        <el-form-item label="姓名" prop="realName"><el-input v-model="form.realName" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="form.phone" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item>
        <el-form-item label="角色">
          <el-select v-model="form.roleIds" multiple placeholder="请选择" style="width: 100%">
            <el-option v-for="role in roles" :key="role.id" :label="role.roleName" :value="role.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态"><el-radio-group v-model="form.status"><el-radio :value="1">启用</el-radio><el-radio :value="0">禁用</el-radio></el-radio-group></el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="dialogVisible = false">取消</el-button><el-button type="primary" :loading="submitLoading" @click="handleSubmit">确定</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { Search, Refresh, Plus } from '@element-plus/icons-vue'
import { getUsers, createUser, updateUser, deleteUser, updateUserStatus } from '@/api/system'
import { validatePhone, validateEmail } from '@/utils/validate'
import { formatDateTime } from '@/utils'
import { ElMessage } from 'element-plus'

const queryForm = reactive({ current: 1, size: 10, keyword: '', status: null })
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const roles = ref([{ id: 1, roleName: '管理员' }, { id: 2, roleName: '仓库管理员' }, { id: 3, roleName: '普通用户' }])

const dialogVisible = ref(false)
const dialogTitle = ref('新增用户')
const formRef = ref()
const submitLoading = ref(false)
const form = reactive({ id: null, username: '', password: '', realName: '', phone: '', email: '', roleIds: [], status: 1, remark: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }, { min: 3, max: 20, message: '长度为3-20位', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [{ validator: validatePhone, trigger: 'blur' }],
  email: [{ validator: validateEmail, trigger: 'blur' }]
}

onMounted(() => fetchData())

const fetchData = async () => { loading.value = true; try { const res = await getUsers(queryForm); tableData.value = res.records; total.value = res.total } finally { loading.value = false } }
const handleSearch = () => { queryForm.current = 1; fetchData() }
const handleReset = () => { queryForm.keyword = ''; queryForm.status = null; handleSearch() }
const resetForm = () => { Object.assign(form, { id: null, username: '', password: '', realName: '', phone: '', email: '', roleIds: [], status: 1, remark: '' }) }
const handleAdd = () => { resetForm(); dialogTitle.value = '新增用户'; dialogVisible.value = true }
const handleEdit = (row) => { resetForm(); Object.assign(form, row); form.roleIds = row.roles?.map(r => r.id) || []; dialogTitle.value = '编辑用户'; dialogVisible.value = true }
const handleDelete = async (id) => { await deleteUser(id); ElMessage.success('删除成功'); fetchData() }
const handleStatusChange = async (row) => { await updateUserStatus(row.id, row.status); ElMessage.success('状态修改成功') }
const handleSubmit = async () => { await formRef.value.validate(); submitLoading.value = true; try { if (form.id) { await updateUser(form.id, form); ElMessage.success('修改成功') } else { await createUser(form); ElMessage.success('新增成功') } dialogVisible.value = false; fetchData() } finally { submitLoading.value = false } }
</script>
