<template>
  <div class="page-container">
    <div class="help-container">
      <!-- 快速导航 -->
      <el-row :gutter="20" class="mb-lg">
        <el-col :xs="24" :sm="8" v-for="item in quickLinks" :key="item.title">
          <div class="quick-card" @click="scrollTo(item.anchor)">
            <el-icon :size="32" :color="item.color"><component :is="item.icon" /></el-icon>
            <div class="quick-content">
              <div class="quick-title">{{ item.title }}</div>
              <div class="quick-desc">{{ item.desc }}</div>
            </div>
          </div>
        </el-col>
      </el-row>

      <!-- 键盘快捷键 -->
      <div class="card" id="shortcuts">
        <div class="card-header">
          <span class="card-title">键盘快捷键</span>
        </div>
        <p class="help-desc">系统支持以下键盘快捷键，可以提高您的操作效率：</p>
        <el-table :data="shortcuts" stripe>
          <el-table-column prop="keys" label="快捷键" width="200">
            <template #default="{ row }">
              <span class="kbd" v-for="(key, idx) in row.keys.split(' + ')" :key="idx">
                {{ key }}
                <span v-if="idx < row.keys.split(' + ').length - 1" class="plus"> + </span>
              </span>
            </template>
          </el-table-column>
          <el-table-column prop="action" label="功能" />
          <el-table-column prop="scope" label="适用范围" width="200" />
        </el-table>
      </div>

      <!-- 功能说明 -->
      <div class="card" id="features">
        <div class="card-header">
          <span class="card-title">功能说明</span>
        </div>
        <el-collapse accordion>
          <el-collapse-item title="原料入库管理" name="1">
            <div class="help-content">
              <h4>功能概述</h4>
              <p>原料入库管理用于记录橡胶原料的采购入库信息，包括原料信息、供应商信息、检验信息等。</p>
              <h4>操作步骤</h4>
              <ol>
                <li>点击"新增入库"按钮打开入库表单</li>
                <li>选择原料、填写批次号、数量、单价等信息</li>
                <li>选择供应商和仓库</li>
                <li>填写检验信息（可选）</li>
                <li>点击"确定"保存入库记录</li>
              </ol>
              <h4>导出功能</h4>
              <p>点击"导出"按钮可将入库记录导出为Excel或PDF格式，支持按条件筛选后导出。</p>
              <p>点击单条记录的"打印"按钮可打印单张入库单（PDF格式）。</p>
            </div>
          </el-collapse-item>
          <el-collapse-item title="产品出库管理" name="2">
            <div class="help-content">
              <h4>功能概述</h4>
              <p>产品出库管理用于记录橡胶产品的销售出库信息，包括产品信息、客户信息、物流信息等。</p>
              <h4>操作步骤</h4>
              <ol>
                <li>点击"新增出库"按钮打开出库表单</li>
                <li>选择产品、填写批次号、数量、单价等信息</li>
                <li>选择客户和仓库</li>
                <li>填写物流信息（运输方式、承运商、运单号）</li>
                <li>点击"确定"保存出库记录</li>
              </ol>
            </div>
          </el-collapse-item>
          <el-collapse-item title="库存管理" name="3">
            <div class="help-content">
              <h4>库存查询</h4>
              <p>实时查看各仓库、各物料的库存数量、平均成本和库存价值。</p>
              <h4>库存预警</h4>
              <p>当库存低于最低警戒线或高于最高限额时，系统会自动生成预警信息。</p>
              <h4>库存盘点</h4>
              <p>支持创建盘点计划、录入盘点数据、自动计算盘亏盘盈。</p>
            </div>
          </el-collapse-item>
          <el-collapse-item title="数据备份与恢复" name="4">
            <div class="help-content">
              <h4>创建备份</h4>
              <p>在"系统管理 > 数据备份"页面点击"创建备份"按钮，系统会自动导出当前数据库。</p>
              <h4>恢复数据</h4>
              <p>选择已有备份文件点击"恢复"，或上传备份文件进行恢复。</p>
              <p class="text-danger"><strong>注意：恢复操作会覆盖现有数据，请谨慎操作！</strong></p>
            </div>
          </el-collapse-item>
        </el-collapse>
      </div>

      <!-- 常见问题 -->
      <div class="card" id="faq">
        <div class="card-header">
          <span class="card-title">常见问题</span>
        </div>
        <el-collapse accordion>
          <el-collapse-item v-for="(faq, idx) in faqs" :key="idx" :title="faq.question" :name="idx">
            <p>{{ faq.answer }}</p>
          </el-collapse-item>
        </el-collapse>
      </div>

      <!-- 联系支持 -->
      <div class="card" id="contact">
        <div class="card-header">
          <span class="card-title">联系支持</span>
        </div>
        <el-row :gutter="20">
          <el-col :xs="24" :sm="8">
            <div class="contact-item">
              <el-icon :size="24" color="#409eff"><Phone /></el-icon>
              <div>
                <div class="contact-label">技术支持热线</div>
                <div class="contact-value">400-888-8888</div>
              </div>
            </div>
          </el-col>
          <el-col :xs="24" :sm="8">
            <div class="contact-item">
              <el-icon :size="24" color="#409eff"><Message /></el-icon>
              <div>
                <div class="contact-label">电子邮箱</div>
                <div class="contact-value">support@rubber-inventory.com</div>
              </div>
            </div>
          </el-col>
          <el-col :xs="24" :sm="8">
            <div class="contact-item">
              <el-icon :size="24" color="#409eff"><Clock /></el-icon>
              <div>
                <div class="contact-label">服务时间</div>
                <div class="contact-value">周一至周五 9:00-18:00</div>
              </div>
            </div>
          </el-col>
        </el-row>
      </div>
    </div>
  </div>
</template>

<script setup>
import { Key, Document, ChatDotSquare, Phone, Message, Clock } from '@element-plus/icons-vue'

const quickLinks = [
  { title: '键盘快捷键', desc: '提高操作效率', anchor: 'shortcuts', icon: 'Key', color: '#409eff' },
  { title: '功能说明', desc: '了解系统功能', anchor: 'features', icon: 'Document', color: '#67c23a' },
  { title: '常见问题', desc: '快速解决问题', anchor: 'faq', icon: 'ChatDotSquare', color: '#e6a23c' }
]

const shortcuts = [
  { keys: 'F1', action: '打开帮助中心', scope: '全局' },
  { keys: 'F2', action: '聚焦搜索框', scope: '列表页面' },
  { keys: 'F3', action: '新建记录', scope: '列表页面' },
  { keys: 'F4', action: '导出数据', scope: '列表页面' },
  { keys: 'Escape', action: '关闭弹窗', scope: '弹窗打开时' },
  { keys: 'Enter', action: '确认/搜索', scope: '表单/搜索框' }
]

const faqs = [
  { question: '如何修改登录密码？', answer: '点击右上角用户名，选择"修改密码"，输入原密码和新密码后保存即可。' },
  { question: '导出的Excel/PDF文件在哪里？', answer: '导出的文件会通过浏览器自动下载，请查看浏览器的下载目录。' },
  { question: '库存预警如何设置？', answer: '在"库存管理 > 库存预警"页面，可以为每种物料设置最低库存警戒线和最高库存限额。' },
  { question: '如何进行库存盘点？', answer: '在"库存管理 > 库存盘点"页面创建盘点计划，选择要盘点的仓库和物料，录入实际盘点数量后系统会自动计算差异。' },
  { question: '数据备份保存在哪里？', answer: '数据备份文件保存在服务器的backups目录下，可在"系统管理 > 数据备份"页面下载或删除。' },
  { question: '忘记密码怎么办？', answer: '请联系系统管理员重置密码，初始密码为123456。' }
]

const scrollTo = (id) => {
  const el = document.getElementById(id)
  if (el) {
    el.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }
}
</script>

<style lang="scss" scoped>
.help-container {
  max-width: 1200px;
  margin: 0 auto;
}

.quick-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 20px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  cursor: pointer;
  transition: all 0.3s;
  margin-bottom: 16px;

  &:hover {
    transform: translateY(-4px);
    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
  }

  .quick-content {
    .quick-title {
      font-size: 16px;
      font-weight: 600;
      color: #303133;
    }

    .quick-desc {
      font-size: 13px;
      color: #909399;
      margin-top: 4px;
    }
  }
}

.help-desc {
  color: #606266;
  margin-bottom: 16px;
  line-height: 1.6;
}

.kbd {
  display: inline-block;
  padding: 4px 8px;
  font-size: 12px;
  font-family: monospace;
  color: #303133;
  background: #f5f7fa;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  box-shadow: 0 1px 0 #c0c4cc;

  .plus {
    margin: 0 4px;
    color: #909399;
  }
}

.help-content {
  padding: 8px 0;
  line-height: 1.8;

  h4 {
    margin: 16px 0 8px;
    color: #303133;
    font-size: 14px;

    &:first-child {
      margin-top: 0;
    }
  }

  p {
    color: #606266;
    margin: 8px 0;
  }

  ol, ul {
    padding-left: 20px;
    color: #606266;

    li {
      margin: 6px 0;
    }
  }
}

.contact-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px;
  background: #f5f7fa;
  border-radius: 8px;
  margin-bottom: 16px;

  .contact-label {
    font-size: 13px;
    color: #909399;
  }

  .contact-value {
    font-size: 15px;
    color: #303133;
    font-weight: 500;
    margin-top: 4px;
  }
}

.mb-lg {
  margin-bottom: 20px;
}

// 移动端适配
@media (max-width: 768px) {
  .quick-card {
    padding: 16px;
  }
}
</style>
