<template>
  <el-drawer v-model="visible" :title="`批次追踪 - ${trace?.batchNo || ''}`" size="720px" destroy-on-close @open="fetchTrace">
    <div v-loading="loading" class="batch-trace">
      <template v-if="trace">
        <!-- 批次概要 -->
        <el-descriptions :column="2" border size="small" class="trace-summary">
          <el-descriptions-item label="物料类型">
            <el-tag :type="trace.itemType === 'MATERIAL' ? 'primary' : 'success'" size="small">{{ itemTypeName(trace.itemType) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="物料名称">{{ trace.itemCode }} - {{ trace.itemName }}</el-descriptions-item>
          <el-descriptions-item label="批次号">{{ trace.batchNo }}</el-descriptions-item>
          <el-descriptions-item label="当前总库存">{{ formatQuantity(trace.totalQuantity) }} {{ trace.unit }}</el-descriptions-item>
          <el-descriptions-item label="库存价值">{{ formatMoney(trace.totalValue) }}</el-descriptions-item>
          <el-descriptions-item label="预警状态">
            <el-tag v-if="trace.hasUnhandledAlert" type="danger" size="small">存在未处理预警</el-tag>
            <el-tag v-else type="success" size="small">无未处理预警</el-tag>
          </el-descriptions-item>
        </el-descriptions>

        <el-tabs v-model="activeTab" class="trace-tabs">
          <!-- 批次分布 -->
          <el-tab-pane :label="`批次分布(${trace.inventories?.length || 0})`" name="distribution">
            <el-table :data="trace.inventories || []" size="small" stripe>
              <el-table-column prop="warehouseName" label="仓库" width="120" />
              <el-table-column prop="storageLocation" label="库位" width="100">
                <template #default="{ row }">{{ row.storageLocation || '--' }}</template>
              </el-table-column>
              <el-table-column prop="quantity" label="库存数量" width="120">
                <template #default="{ row }">{{ formatQuantity(row.quantity) }} {{ trace.unit }}</template>
              </el-table-column>
              <el-table-column prop="batchStatus" label="批次状态" width="90">
                <template #default="{ row }">
                  <el-tag :type="batchStatusTagType(row.batchStatus)" size="small">{{ batchStatusName(row.batchStatus) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="avgCost" label="平均成本" width="100">
                <template #default="{ row }">{{ formatMoney(row.avgCost) }}</template>
              </el-table-column>
              <el-table-column prop="expiryDate" label="过期日期" min-width="100">
                <template #default="{ row }">{{ row.expiryDate ? formatDate(row.expiryDate) : '--' }}</template>
              </el-table-column>
            </el-table>
          </el-tab-pane>

          <!-- 出入库记录 -->
          <el-tab-pane :label="`出入库记录(${bizRecords.length})`" name="biz">
            <el-table :data="bizRecords" size="small" stripe>
              <el-table-column label="单据类型" width="90">
                <template #default="{ row }">
                  <el-tag :type="row._kind === 'IN' ? 'success' : 'danger'" size="small">{{ row._kind === 'IN' ? '入库' : '出库' }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="bizNo" label="单据号" width="140" />
              <el-table-column prop="bizDate" label="日期" width="100">
                <template #default="{ row }">{{ formatDate(row.bizDate) }}</template>
              </el-table-column>
              <el-table-column prop="quantity" label="数量" width="110">
                <template #default="{ row }">{{ formatQuantity(row.quantity) }} {{ row.unit }}</template>
              </el-table-column>
              <el-table-column prop="partnerName" label="供应商/客户" min-width="120" />
              <el-table-column prop="warehouseName" label="仓库" width="110" />
            </el-table>
            <el-empty v-if="!bizRecords.length" description="暂无出入库记录" :image-size="80" />
          </el-tab-pane>

          <!-- 异动流水 -->
          <el-tab-pane :label="`异动流水(${trace.transactions?.length || 0})`" name="transactions">
            <el-table :data="trace.transactions || []" size="small" stripe>
              <el-table-column prop="transTime" label="异动时间" width="150">
                <template #default="{ row }">{{ formatDateTime(row.transTime) }}</template>
              </el-table-column>
              <el-table-column prop="changeType" label="异动类型" width="90">
                <template #default="{ row }">
                  <el-tag :type="changeTypeTagType(row.changeType)" size="small">{{ changeTypeName(row.changeType) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="bizNo" label="单据号" width="130">
                <template #default="{ row }">{{ row.bizNo || '--' }}</template>
              </el-table-column>
              <el-table-column prop="changeQuantity" label="变动数量" width="100">
                <template #default="{ row }">
                  <span :class="transQtySign(row) > 0 ? 'text-success' : 'text-danger'">
                    {{ transQtySign(row) > 0 ? '+' : '-' }}{{ formatQuantity(Math.abs(Number(row.changeQuantity))) }}
                  </span>
                </template>
              </el-table-column>
              <el-table-column prop="afterQuantity" label="变动后" width="90">
                <template #default="{ row }">{{ formatQuantity(row.afterQuantity) }}</template>
              </el-table-column>
              <el-table-column prop="anomalyType" label="异常类型" width="100">
                <template #default="{ row }">
                  <el-tag :type="anomalyTypeTagType(row.anomalyType)" size="small">{{ anomalyTypeName(row.anomalyType) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="operatorName" label="操作人" min-width="90">
                <template #default="{ row }">{{ row.operatorName || '--' }}</template>
              </el-table-column>
            </el-table>
            <el-empty v-if="!(trace.transactions || []).length" description="暂无异动流水" :image-size="80" />
          </el-tab-pane>

          <!-- 关联预警 -->
          <el-tab-pane :label="`关联预警(${trace.alerts?.length || 0})`" name="alerts">
            <el-table :data="trace.alerts || []" size="small" stripe>
              <el-table-column prop="alertType" label="预警类型" width="100">
                <template #default="{ row }">
                  <el-tag :type="alertTypeTagType(row.alertType)" size="small">{{ alertTypeName(row.alertType) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="alertLevel" label="级别" width="70">
                <template #default="{ row }">
                  <el-tag :type="alertLevelTagType(row.alertLevel)" size="small">{{ alertLevelName(row.alertLevel) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="warehouseName" label="仓库" width="100">
                <template #default="{ row }">{{ row.warehouseName || '--' }}</template>
              </el-table-column>
              <el-table-column prop="batchNo" label="批次号" width="110">
                <template #default="{ row }">{{ row.batchNo || '--' }}</template>
              </el-table-column>
              <el-table-column prop="alertMessage" label="预警信息" min-width="200" show-overflow-tooltip />
              <el-table-column prop="alertTime" label="预警时间" width="150">
                <template #default="{ row }">{{ formatDateTime(row.alertTime) }}</template>
              </el-table-column>
              <el-table-column prop="isHandled" label="状态" width="80">
                <template #default="{ row }">
                  <el-tag :type="row.isHandled ? 'success' : 'danger'" size="small">{{ row.isHandled ? '已处理' : '未处理' }}</el-tag>
                </template>
              </el-table-column>
            </el-table>
            <el-empty v-if="!(trace.alerts || []).length" description="暂无关联预警" :image-size="80" />
          </el-tab-pane>
        </el-tabs>
      </template>
    </div>
  </el-drawer>
</template>

<script setup>
import { getBatchTrace } from '@/api/inventory'
import {
  formatDate, formatDateTime, formatMoney, formatQuantity,
  itemTypeName, alertTypeName, alertTypeTagType, alertLevelName, alertLevelTagType,
  changeTypeName, changeTypeTagType, anomalyTypeName, anomalyTypeTagType, transQtySign,
  batchStatusName, batchStatusTagType
} from '@/utils'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  itemType: { type: String, default: '' },
  itemId: { type: [Number, String], default: null },
  batchNo: { type: String, default: '' }
})
const emit = defineEmits(['update:modelValue'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const loading = ref(false)
const trace = ref(null)
const activeTab = ref('distribution')

// 合并入库单与出库单为统一记录结构
const bizRecords = computed(() => {
  if (!trace.value) return []
  const entries = (trace.value.entries || []).map(e => ({
    _kind: 'IN',
    bizNo: e.entryNo,
    bizDate: e.entryDate,
    quantity: e.quantity,
    unit: e.unit,
    partnerName: e.supplierName,
    warehouseName: e.warehouseName
  }))
  const outbounds = (trace.value.outbounds || []).map(o => ({
    _kind: 'OUT',
    bizNo: o.outboundNo,
    bizDate: o.outboundDate,
    quantity: o.quantity,
    unit: o.unit,
    partnerName: o.customerName,
    warehouseName: o.warehouseName
  }))
  return [...entries, ...outbounds].sort((a, b) => String(a.bizDate).localeCompare(String(b.bizDate)))
})

const fetchTrace = async () => {
  if (!props.itemType || !props.itemId || !props.batchNo) return
  loading.value = true
  trace.value = null
  activeTab.value = 'distribution'
  try {
    trace.value = await getBatchTrace({ itemType: props.itemType, itemId: props.itemId, batchNo: props.batchNo })
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.batch-trace {
  padding: 0 4px;
}

.trace-summary {
  margin-bottom: 16px;
}
</style>
