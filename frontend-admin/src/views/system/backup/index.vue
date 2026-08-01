<template>
  <div class="page-container">
    <div class="card">
      <div class="card-header">
        <span class="card-title">数据库备份与恢复</span>
        <div>
          <el-button type="primary" :icon="Plus" :loading="creating" @click="handleCreate">创建备份</el-button>
          <el-upload
            class="upload-inline"
            action="#"
            :show-file-list="false"
            :before-upload="handleUpload"
            accept=".sql"
          >
            <el-button :icon="Upload">上传恢复</el-button>
          </el-upload>
        </div>
      </div>

      <el-alert
        type="warning"
        title="操作提示"
        :closable="false"
        show-icon
        style="margin-bottom: 16px"
      >
        数据恢复操作会覆盖现有数据，请谨慎操作！建议在恢复前先创建一个新的备份。
      </el-alert>

      <el-table :data="backups" v-loading="loading" stripe>
        <el-table-column prop="fileName" label="备份文件" min-width="300" />
        <el-table-column prop="fileSizeFormat" label="文件大小" width="120" />
        <el-table-column prop="backupTime" label="备份时间" width="180">
          <template #default="{ row }">{{ formatDateTime(row.backupTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button class="table-btn table-btn-primary" @click="handleDownload(row)">下载</el-button>
            <el-popconfirm title="确定要恢复此备份吗？这将覆盖现有数据！" @confirm="handleRestore(row)">
              <template #reference>
                <el-button class="table-btn table-btn-warning">恢复</el-button>
              </template>
            </el-popconfirm>
            <el-popconfirm title="确定要删除此备份吗？" @confirm="handleDelete(row)">
              <template #reference>
                <el-button class="table-btn table-btn-danger">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { Plus, Upload } from '@element-plus/icons-vue'
import { getBackups, createBackup, restoreBackup, restoreFromFile, downloadBackup, deleteBackup } from '@/api/system'
import { formatDateTime, downloadBlob } from '@/utils'
import { ElMessage, ElMessageBox } from 'element-plus'

const loading = ref(false)
const creating = ref(false)
const backups = ref([])

onMounted(() => {
  fetchBackups()
})

const fetchBackups = async () => {
  loading.value = true
  try {
    backups.value = await getBackups()
  } finally {
    loading.value = false
  }
}

const handleCreate = async () => {
  creating.value = true
  try {
    await createBackup()
    ElMessage.success('备份创建成功')
    fetchBackups()
  } catch (error) {
    ElMessage.error('备份创建失败')
  } finally {
    creating.value = false
  }
}

const handleDownload = async (row) => {
  try {
    const blob = await downloadBackup(row.fileName)
    downloadBlob(blob, row.fileName)
    ElMessage.success('下载成功')
  } catch (error) {
    ElMessage.error('下载失败')
  }
}

const handleRestore = async (row) => {
  try {
    await restoreBackup(row.fileName)
    ElMessage.success('数据恢复成功')
  } catch (error) {
    ElMessage.error('数据恢复失败')
  }
}

const handleUpload = async (file) => {
  try {
    await ElMessageBox.confirm('上传的备份文件将覆盖现有数据，确定要继续吗？', '警告', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    
    await restoreFromFile(file)
    ElMessage.success('数据恢复成功')
    fetchBackups()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('数据恢复失败')
    }
  }
  return false // 阻止默认上传
}

const handleDelete = async (row) => {
  try {
    await deleteBackup(row.fileName)
    ElMessage.success('删除成功')
    fetchBackups()
  } catch (error) {
    ElMessage.error('删除失败')
  }
}
</script>

<style scoped>
.upload-inline {
  display: inline-block;
  margin-left: 12px;
}
</style>
