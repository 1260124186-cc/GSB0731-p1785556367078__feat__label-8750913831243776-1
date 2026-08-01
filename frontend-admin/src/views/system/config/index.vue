<template>
  <div class="page-container">
    <div class="search-form">
      <el-form inline>
        <el-form-item class="search-btn-group">
          <el-button type="primary" :icon="Plus" class="btn-add" @click="handleAdd">新增配置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card" style="padding: 0">
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="configKey" label="参数键" width="200" />
        <el-table-column prop="configName" label="参数名称" min-width="150" />
        <el-table-column prop="configValue" label="参数值" min-width="200" show-overflow-tooltip />
        <el-table-column prop="configType" label="类型" width="100" />
        <el-table-column prop="remark" label="备注" min-width="150" show-overflow-tooltip />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button class="table-btn table-btn-warning" @click="handleEdit(row)">编辑</el-button>
            <el-popconfirm title="确定删除？" @confirm="handleDelete(row.id)">
              <template #reference>
                <el-button type="danger" link>删除</el-button>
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
        <el-form-item label="参数键" prop="configKey">
          <el-input v-model="form.configKey" placeholder="如：system.name" :disabled="!!form.id" />
        </el-form-item>
        <el-form-item label="参数名称" prop="configName">
          <el-input v-model="form.configName" placeholder="请输入" />
        </el-form-item>
        <el-form-item label="参数值" prop="configValue">
          <el-input v-model="form.configValue" type="textarea" :rows="3" placeholder="请输入" />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="form.configType" placeholder="请选择" style="width: 100%">
            <el-option label="系统配置" value="system" />
            <el-option label="业务配置" value="business" />
            <el-option label="其他" value="other" />
          </el-select>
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
import { Plus } from '@element-plus/icons-vue'
import { getSystemConfigs, createSystemConfig, updateSystemConfig, deleteSystemConfig } from '@/api/system'
import { ElMessage } from 'element-plus'

const queryForm = reactive({ current: 1, size: 10 })
const loading = ref(false)
const tableData = ref([])
const total = ref(0)

const dialogVisible = ref(false)
const dialogTitle = ref('新增配置')
const submitLoading = ref(false)
const formRef = ref()
const form = reactive({ id: null, configKey: '', configName: '', configValue: '', configType: 'system', remark: '' })
const rules = {
  configKey: [{ required: true, message: '请输入参数键', trigger: 'blur' }],
  configName: [{ required: true, message: '请输入参数名称', trigger: 'blur' }],
  configValue: [{ required: true, message: '请输入参数值', trigger: 'blur' }]
}

onMounted(() => fetchData())

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getSystemConfigs(queryForm)
    tableData.value = res.records || []
    total.value = res.total || 0
  } finally { loading.value = false }
}

const resetForm = () => Object.assign(form, { id: null, configKey: '', configName: '', configValue: '', configType: 'system', remark: '' })

const handleAdd = () => { resetForm(); dialogTitle.value = '新增配置'; dialogVisible.value = true }
const handleEdit = (row) => { Object.assign(form, row); dialogTitle.value = '编辑配置'; dialogVisible.value = true }

const handleSubmit = async () => {
  await formRef.value.validate()
  submitLoading.value = true
  try {
    if (form.id) { await updateSystemConfig(form.id, form); ElMessage.success('修改成功') }
    else { await createSystemConfig(form); ElMessage.success('新增成功') }
    dialogVisible.value = false
    fetchData()
  } finally { submitLoading.value = false }
}

const handleDelete = async (id) => { await deleteSystemConfig(id); ElMessage.success('删除成功'); fetchData() }
</script>
