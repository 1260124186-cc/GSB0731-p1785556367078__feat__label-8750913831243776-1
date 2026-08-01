<template>
  <div class="dashboard">
    <!-- 欢迎区域 -->
    <div class="welcome-section">
      <div class="welcome-content">
        <h2 class="welcome-title">欢迎使用橡胶出入库管理系统</h2>
        <p class="welcome-desc">今天是 {{ currentDate }}，祝您工作顺利！</p>
      </div>
      <div class="welcome-icon">
        <el-icon :size="64"><DataAnalysis /></el-icon>
      </div>
    </div>

    <!-- 统计卡片 -->
    <el-row :gutter="16" class="stat-row">
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-blue">
          <div class="stat-card-inner">
            <div class="stat-info">
              <div class="stat-value">{{ formatQuantity(stats.materialTotalQuantity) }}</div>
              <div class="stat-label">原料库存总量</div>
              <div class="stat-unit">公斤</div>
            </div>
            <div class="stat-icon">
              <el-icon><Box /></el-icon>
            </div>
          </div>
          <div class="stat-footer">
            <span>库存价值: ¥{{ formatMoney(stats.materialTotalValue) }}</span>
          </div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-green">
          <div class="stat-card-inner">
            <div class="stat-info">
              <div class="stat-value">{{ formatQuantity(stats.productTotalQuantity) }}</div>
              <div class="stat-label">产品库存总量</div>
              <div class="stat-unit">公斤</div>
            </div>
            <div class="stat-icon">
              <el-icon><ShoppingCart /></el-icon>
            </div>
          </div>
          <div class="stat-footer">
            <span>库存价值: ¥{{ formatMoney(stats.productTotalValue) }}</span>
          </div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-orange">
          <div class="stat-card-inner">
            <div class="stat-info">
              <div class="stat-value">{{ stats.alertCount || 0 }}</div>
              <div class="stat-label">待处理预警</div>
              <div class="stat-unit">条</div>
            </div>
            <div class="stat-icon">
              <el-icon><Bell /></el-icon>
            </div>
          </div>
          <div class="stat-footer">
            <el-button type="text" size="small" @click="$router.push('/inventory/alert')">查看详情 →</el-button>
          </div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="12" :md="6" :lg="6">
        <div class="stat-card stat-card-purple">
          <div class="stat-card-inner">
            <div class="stat-info">
              <div class="stat-value">{{ formatMoney(totalValue) }}</div>
              <div class="stat-label">库存总价值</div>
              <div class="stat-unit">元</div>
            </div>
            <div class="stat-icon">
              <el-icon><Coin /></el-icon>
            </div>
          </div>
          <div class="stat-footer">
            <span>原料 + 产品库存</span>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 图表区域 -->
    <el-row :gutter="16">
      <el-col :span="12">
        <div class="chart-card">
          <div class="chart-header">
            <span class="chart-title">
              <el-icon><PieChart /></el-icon>
              原料库存分布
            </span>
          </div>
          <div ref="materialChartRef" class="chart-container"></div>
          <div v-if="!hasMaterialData" class="chart-empty">
            <el-empty description="暂无原料库存数据" :image-size="80" />
          </div>
        </div>
      </el-col>
      <el-col :span="12">
        <div class="chart-card">
          <div class="chart-header">
            <span class="chart-title">
              <el-icon><PieChart /></el-icon>
              产品库存分布
            </span>
          </div>
          <div ref="productChartRef" class="chart-container"></div>
          <div v-if="!hasProductData" class="chart-empty">
            <el-empty description="暂无产品库存数据" :image-size="80" />
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 快捷操作 -->
    <div class="quick-section">
      <div class="section-header">
        <span class="section-title">
          <el-icon><Operation /></el-icon>
          快捷操作
        </span>
      </div>
      <el-row :gutter="16">
        <el-col :xs="12" :sm="12" :md="6" :lg="6">
          <div class="quick-card" @click="$router.push('/material/entry')">
            <div class="quick-icon quick-icon-blue">
              <el-icon><Plus /></el-icon>
            </div>
            <div class="quick-info">
              <div class="quick-title">原料入库</div>
              <div class="quick-desc">录入原料采购入库信息</div>
            </div>
          </div>
        </el-col>
        <el-col :xs="12" :sm="12" :md="6" :lg="6">
          <div class="quick-card" @click="$router.push('/product/outbound')">
            <div class="quick-icon quick-icon-green">
              <el-icon><Minus /></el-icon>
            </div>
            <div class="quick-info">
              <div class="quick-title">产品出库</div>
              <div class="quick-desc">录入产品销售出库信息</div>
            </div>
          </div>
        </el-col>
        <el-col :xs="12" :sm="12" :md="6" :lg="6">
          <div class="quick-card" @click="$router.push('/inventory/list')">
            <div class="quick-icon quick-icon-orange">
              <el-icon><Search /></el-icon>
            </div>
            <div class="quick-info">
              <div class="quick-title">库存查询</div>
              <div class="quick-desc">查看当前库存明细</div>
            </div>
          </div>
        </el-col>
        <el-col :xs="12" :sm="12" :md="6" :lg="6">
          <div class="quick-card" @click="$router.push('/report')">
            <div class="quick-icon quick-icon-purple">
              <el-icon><TrendCharts /></el-icon>
            </div>
            <div class="quick-info">
              <div class="quick-title">统计报表</div>
              <div class="quick-desc">查看业务统计分析</div>
            </div>
          </div>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script setup>
import * as echarts from 'echarts'
import { getInventoryStatistics, getMaterialInventory, getProductInventory } from '@/api/inventory'
import { formatQuantity, formatMoney } from '@/utils'

const stats = ref({
  materialTotalQuantity: 0,
  materialTotalValue: 0,
  productTotalQuantity: 0,
  productTotalValue: 0,
  alertCount: 0
})

const hasMaterialData = ref(false)
const hasProductData = ref(false)

const totalValue = computed(() => {
  return (Number(stats.value.materialTotalValue) || 0) + (Number(stats.value.productTotalValue) || 0)
})

const currentDate = computed(() => {
  const now = new Date()
  const weekDays = ['日', '一', '二', '三', '四', '五', '六']
  return `${now.getFullYear()}年${now.getMonth() + 1}月${now.getDate()}日 星期${weekDays[now.getDay()]}`
})

const materialChartRef = ref()
const productChartRef = ref()
let materialChart = null
let productChart = null

onMounted(async () => {
  await fetchData()
  initCharts()
})

onUnmounted(() => {
  materialChart?.dispose()
  productChart?.dispose()
})

const fetchData = async () => {
  try {
    const data = await getInventoryStatistics()
    stats.value = data
  } catch (error) {
    console.error('Failed to fetch statistics:', error)
  }
}

const initCharts = async () => {
  // 原料库存图表
  materialChart = echarts.init(materialChartRef.value)
  try {
    const materialData = await getMaterialInventory()
    hasMaterialData.value = materialData && materialData.length > 0
    if (hasMaterialData.value) {
      const materialOption = {
        tooltip: {
          trigger: 'item',
          formatter: '{b}: {c} ({d}%)'
        },
        legend: {
          orient: 'vertical',
          right: '5%',
          top: 'center',
          textStyle: { fontSize: 12 }
        },
        color: ['#1890FF', '#52C41A', '#FAAD14', '#F5222D', '#722ED1', '#13C2C2'],
        series: [{
          name: '原料库存',
          type: 'pie',
          radius: ['45%', '70%'],
          center: ['35%', '50%'],
          avoidLabelOverlap: false,
          itemStyle: {
            borderRadius: 8,
            borderColor: '#fff',
            borderWidth: 2
          },
          label: { show: false },
          emphasis: {
            label: { show: true, fontSize: 14, fontWeight: 'bold' }
          },
          data: materialData.map(item => ({
            name: item.item_name || '未知',
            value: item.total_quantity || 0
          }))
        }]
      }
      materialChart.setOption(materialOption)
    }
  } catch (error) {
    console.error('Failed to init material chart:', error)
  }

  // 产品库存图表
  productChart = echarts.init(productChartRef.value)
  try {
    const productData = await getProductInventory()
    hasProductData.value = productData && productData.length > 0
    if (hasProductData.value) {
      const productOption = {
        tooltip: {
          trigger: 'item',
          formatter: '{b}: {c} ({d}%)'
        },
        legend: {
          orient: 'vertical',
          right: '5%',
          top: 'center',
          textStyle: { fontSize: 12 }
        },
        color: ['#52C41A', '#1890FF', '#722ED1', '#FAAD14', '#F5222D', '#13C2C2'],
        series: [{
          name: '产品库存',
          type: 'pie',
          radius: ['45%', '70%'],
          center: ['35%', '50%'],
          avoidLabelOverlap: false,
          itemStyle: {
            borderRadius: 8,
            borderColor: '#fff',
            borderWidth: 2
          },
          label: { show: false },
          emphasis: {
            label: { show: true, fontSize: 14, fontWeight: 'bold' }
          },
          data: productData.map(item => ({
            name: item.item_name || '未知',
            value: item.total_quantity || 0
          }))
        }]
      }
      productChart.setOption(productOption)
    }
  } catch (error) {
    console.error('Failed to init product chart:', error)
  }
}

// 监听窗口变化
window.addEventListener('resize', () => {
  materialChart?.resize()
  productChart?.resize()
})
</script>

<style lang="scss" scoped>
.dashboard {
  padding: 24px;
  background: linear-gradient(180deg, #f0f2f5 0%, #e8ecf1 100%);
  min-height: calc(100vh - 56px);
}

.welcome-section {
  background: linear-gradient(135deg, #1890FF 0%, #36cfc9 100%);
  border-radius: 12px;
  padding: 24px 32px;
  margin-bottom: 20px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: #fff;
  box-shadow: 0 4px 12px rgba(24, 144, 255, 0.3);

  .welcome-title {
    font-size: 22px;
    font-weight: 600;
    margin-bottom: 8px;
  }

  .welcome-desc {
    font-size: 14px;
    opacity: 0.9;
  }

  .welcome-icon {
    opacity: 0.8;
  }
}

.stat-row {
  margin-bottom: 20px;

  .el-col {
    margin-bottom: 16px;
  }
}

.stat-card {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  transition: all 0.3s;
  overflow: hidden;
  position: relative;
  height: 160px;

  &:hover {
    transform: translateY(-4px);
    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
  }

  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    height: 4px;
  }

  &.stat-card-blue::before { background: linear-gradient(90deg, #1890FF, #69c0ff); }
  &.stat-card-green::before { background: linear-gradient(90deg, #52C41A, #95de64); }
  &.stat-card-orange::before { background: linear-gradient(90deg, #FA8C16, #ffc069); }
  &.stat-card-purple::before { background: linear-gradient(90deg, #722ED1, #b37feb); }

  .stat-card-inner {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
  }

  .stat-info {
    flex: 1;
    min-width: 0;
    overflow: hidden;

    .stat-value {
      font-size: 28px;
      font-weight: 700;
      color: #262626;
      line-height: 1.2;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    .stat-label {
      font-size: 14px;
      color: #8c8c8c;
      margin-top: 4px;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    .stat-unit {
      font-size: 12px;
      color: #bfbfbf;
      margin-top: 2px;
      white-space: nowrap;
    }
  }

  .stat-icon {
    width: 48px;
    height: 48px;
    border-radius: 12px;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 24px;
    color: #fff;
    flex-shrink: 0;
  }

  &.stat-card-blue .stat-icon { background: linear-gradient(135deg, #1890FF, #69c0ff); }
  &.stat-card-green .stat-icon { background: linear-gradient(135deg, #52C41A, #95de64); }
  &.stat-card-orange .stat-icon { background: linear-gradient(135deg, #FA8C16, #ffc069); }
  &.stat-card-purple .stat-icon { background: linear-gradient(135deg, #722ED1, #b37feb); }

  .stat-footer {
    margin-top: 16px;
    padding-top: 12px;
    border-top: 1px solid #f0f0f0;
    font-size: 12px;
    color: #8c8c8c;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
}

.chart-card {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  margin-bottom: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  position: relative;

  .chart-header {
    margin-bottom: 16px;

    .chart-title {
      font-size: 16px;
      font-weight: 600;
      color: #262626;
      display: flex;
      align-items: center;
      gap: 8px;

      .el-icon {
        color: #1890FF;
      }
    }
  }

  .chart-container {
    height: 280px;
  }

  .chart-empty {
    position: absolute;
    top: 50%;
    left: 50%;
    transform: translate(-50%, -50%);
  }
}

.quick-section {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);

  .section-header {
    margin-bottom: 20px;

    .section-title {
      font-size: 16px;
      font-weight: 600;
      color: #262626;
      display: flex;
      align-items: center;
      gap: 8px;

      .el-icon {
        color: #1890FF;
      }
    }
  }
}

.quick-card {
  background: linear-gradient(180deg, #fafbfc 0%, #f5f7fa 100%);
  border-radius: 10px;
  padding: 20px;
  display: flex;
  align-items: center;
  gap: 16px;
  cursor: pointer;
  transition: all 0.3s;
  border: 1px solid #f0f0f0;
  height: 88px;
  overflow: hidden;

  &:hover {
    background: linear-gradient(180deg, #fff 0%, #f8fafc 100%);
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
    transform: translateY(-2px);
  }

  .quick-icon {
    width: 48px;
    height: 48px;
    border-radius: 12px;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 22px;
    color: #fff;
    flex-shrink: 0;

    &.quick-icon-blue { background: linear-gradient(135deg, #1890FF, #69c0ff); }
    &.quick-icon-green { background: linear-gradient(135deg, #52C41A, #95de64); }
    &.quick-icon-orange { background: linear-gradient(135deg, #FA8C16, #ffc069); }
    &.quick-icon-purple { background: linear-gradient(135deg, #722ED1, #b37feb); }
  }

  .quick-info {
    flex: 1;
    min-width: 0;
    overflow: hidden;

    .quick-title {
      font-size: 15px;
      font-weight: 600;
      color: #262626;
      margin-bottom: 4px;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    .quick-desc {
      font-size: 12px;
      color: #8c8c8c;
      line-height: 1.4;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
  }
}
</style>
