# 橡胶出入库管理系统 - 项目设计文档

## 1. 系统架构

```mermaid
flowchart TD
    subgraph Client["客户端"]
        Browser["浏览器"]
        Mobile["移动端/平板"]
    end

    subgraph Frontend["前端层 (Vue 3 + Element Plus)"]
        Router["Vue Router<br/>路由管理"]
        Store["Pinia<br/>状态管理"]
        Views["Views<br/>页面组件"]
        API["API 模块<br/>Axios 封装"]
    end

    subgraph Nginx["Nginx 反向代理"]
        Static["静态资源服务"]
        Proxy["API 代理转发"]
    end

    subgraph Backend["后端层 (Spring Boot 3)"]
        Controller["Controller<br/>REST 接口"]
        Service["Service<br/>业务逻辑"]
        Security["Spring Security<br/>JWT 认证"]
        AOP["AOP<br/>日志切面"]
        Mapper["MyBatis-Plus<br/>数据访问"]
    end

    subgraph Storage["数据存储层"]
        MySQL["MySQL 8.0<br/>主数据库"]
        Redis["Redis 7<br/>缓存/会话"]
        Backup["备份文件<br/>SQL 导出"]
    end

    Browser --> Static
    Mobile --> Static
    Static --> Views
    Views --> Router
    Views --> Store
    Views --> API
    API --> Proxy
    Proxy --> Controller
    Controller --> Security
    Security --> Service
    Service --> AOP
    Service --> Mapper
    Mapper --> MySQL
    Service --> Redis
    Service --> Backup
```

## 2. ER 图

```mermaid
erDiagram
    %% 用户权限模块
    sys_user ||--o{ sys_user_role : "拥有"
    sys_role ||--o{ sys_user_role : "分配给"
    sys_role ||--o{ sys_role_permission : "拥有"
    sys_permission ||--o{ sys_role_permission : "授予"

    sys_user {
        bigint id PK "主键"
        varchar username "用户名"
        varchar password "密码(加密)"
        varchar real_name "真实姓名"
        varchar phone "手机号"
        varchar email "邮箱"
        tinyint status "状态"
        datetime create_time "创建时间"
    }

    sys_role {
        bigint id PK "主键"
        varchar role_name "角色名称"
        varchar role_code "角色编码"
        varchar description "描述"
        tinyint status "状态"
    }

    sys_permission {
        bigint id PK "主键"
        varchar permission_name "权限名称"
        varchar permission_code "权限编码"
        varchar path "路由路径"
    }

    %% 原料模块
    material_category ||--o{ material : "包含"
    supplier ||--o{ material_entry : "供应"
    material ||--o{ material_entry : "入库"
    warehouse ||--o{ material_entry : "存放"

    material_category {
        bigint id PK "主键"
        varchar category_name "品类名称"
        varchar category_code "品类编码"
        bigint parent_id "父级ID"
    }

    material {
        bigint id PK "主键"
        varchar material_code "原料编号"
        varchar material_name "原料名称"
        bigint category_id FK "品类ID"
        varchar unit "单位"
        varchar spec "规格"
    }

    supplier {
        bigint id PK "主键"
        varchar supplier_code "供应商编号"
        varchar supplier_name "供应商名称"
        varchar contact "联系人"
        varchar phone "联系电话"
        varchar address "地址"
    }

    material_entry {
        bigint id PK "主键"
        varchar entry_no "入库单号"
        bigint material_id FK "原料ID"
        varchar batch_no "批次号"
        decimal quantity "数量"
        varchar unit "单位"
        decimal unit_price "单价"
        decimal total_amount "总金额"
        bigint supplier_id FK "供应商ID"
        bigint warehouse_id FK "仓库ID"
        varchar storage_location "库位"
        date entry_date "入库日期"
    }

    %% 产品模块
    product_category ||--o{ product : "包含"
    customer ||--o{ product_outbound : "购买"
    product ||--o{ product_outbound : "出库"
    warehouse ||--o{ product_outbound : "发出"

    product_category {
        bigint id PK "主键"
        varchar category_name "品类名称"
        varchar category_code "品类编码"
        bigint parent_id "父级ID"
    }

    product {
        bigint id PK "主键"
        varchar product_code "产品编号"
        varchar product_name "产品名称"
        bigint category_id FK "品类ID"
        varchar unit "单位"
        varchar spec "规格"
    }

    customer {
        bigint id PK "主键"
        varchar customer_code "客户编号"
        varchar customer_name "客户名称"
        varchar contact "联系人"
        varchar phone "联系电话"
        varchar address "地址"
    }

    product_outbound {
        bigint id PK "主键"
        varchar outbound_no "出库单号"
        bigint product_id FK "产品ID"
        varchar batch_no "批次号"
        decimal quantity "数量"
        varchar unit "单位"
        decimal unit_price "单价"
        decimal total_amount "总金额"
        bigint customer_id FK "客户ID"
        bigint warehouse_id FK "仓库ID"
        varchar storage_location "库位"
        date outbound_date "出库日期"
    }

    %% 库存模块
    warehouse ||--o{ storage_location : "包含"
    warehouse ||--o{ inventory : "存储"

    warehouse {
        bigint id PK "主键"
        varchar warehouse_code "仓库编号"
        varchar warehouse_name "仓库名称"
        varchar address "地址"
        varchar manager "管理员"
    }

    storage_location {
        bigint id PK "主键"
        varchar location_code "库位编号"
        varchar location_name "库位名称"
        bigint warehouse_id FK "仓库ID"
    }

    inventory {
        bigint id PK "主键"
        varchar item_type "物料类型"
        bigint item_id "物料ID"
        bigint warehouse_id FK "仓库ID"
        varchar batch_no "批次号"
        decimal quantity "库存数量"
        decimal avg_cost "平均成本"
        date expiry_date "过期日期"
    }

    %% 库存盘点
    warehouse ||--o{ inventory_check : "盘点"
    inventory_check ||--o{ inventory_check_detail : "包含"

    inventory_check {
        bigint id PK "主键"
        varchar check_no "盘点单号"
        bigint warehouse_id FK "仓库ID"
        date check_date "盘点日期"
        varchar checker "盘点人"
        varchar check_status "盘点状态"
    }

    inventory_check_detail {
        bigint id PK "主键"
        bigint check_id FK "盘点ID"
        varchar item_type "物料类型"
        bigint item_id "物料ID"
        decimal system_qty "系统数量"
        decimal actual_qty "实际数量"
        decimal diff_qty "差异数量"
    }

    %% 库存预警
    inventory_alert {
        bigint id PK "主键"
        varchar item_type "物料类型"
        bigint item_id "物料ID"
        varchar alert_type "预警类型"
        decimal threshold "阈值"
        tinyint status "状态"
    }

    %% 系统日志
    sys_operation_log {
        bigint id PK "主键"
        varchar module "模块"
        varchar operation "操作"
        varchar method "方法"
        varchar params "参数"
        varchar ip "IP地址"
        bigint user_id "操作人ID"
        datetime create_time "操作时间"
    }

    %% 系统配置
    sys_config {
        bigint id PK "主键"
        varchar config_key "配置键"
        varchar config_value "配置值"
        varchar description "描述"
    }
```

## 3. 接口清单

### 3.1 认证模块 (AuthController)

| 方法 | 路径 | 描述 | 权限 |
|:-----|:-----|:-----|:-----|
| POST | `/api/auth/login` | 用户登录 | 公开 |
| POST | `/api/auth/logout` | 用户登出 | 需登录 |
| GET | `/api/auth/info` | 获取当前用户信息 | 需登录 |
| PUT | `/api/auth/password` | 修改密码 | 需登录 |

### 3.2 用户管理 (UserController)

| 方法 | 路径 | 描述 | 权限 |
|:-----|:-----|:-----|:-----|
| GET | `/api/users` | 分页查询用户列表 | ADMIN |
| GET | `/api/users/{id}` | 获取用户详情 | ADMIN |
| POST | `/api/users` | 新增用户 | ADMIN |
| PUT | `/api/users/{id}` | 修改用户 | ADMIN |
| DELETE | `/api/users/{id}` | 删除用户 | ADMIN |
| PUT | `/api/users/{id}/status` | 修改用户状态 | ADMIN |
| PUT | `/api/users/{id}/reset-password` | 重置密码 | ADMIN |
| GET | `/api/users/roles` | 获取角色列表 | ADMIN |

### 3.3 原料入库 (MaterialEntryController)

| 方法 | 路径 | 描述 | 权限 |
|:-----|:-----|:-----|:-----|
| GET | `/api/material-entries` | 分页查询入库记录 | 需登录 |
| GET | `/api/material-entries/{id}` | 获取入库详情 | 需登录 |
| POST | `/api/material-entries` | 新增入库单 | ADMIN/WAREHOUSE |
| PUT | `/api/material-entries/{id}` | 修改入库单 | ADMIN/WAREHOUSE |
| DELETE | `/api/material-entries/{id}` | 删除入库单 | ADMIN |
| GET | `/api/material-entries/export/excel` | 导出 Excel | 需登录 |
| GET | `/api/material-entries/export/pdf` | 导出 PDF | 需登录 |
| GET | `/api/material-entries/{id}/print` | 打印入库单 | 需登录 |

### 3.4 产品出库 (ProductOutboundController)

| 方法 | 路径 | 描述 | 权限 |
|:-----|:-----|:-----|:-----|
| GET | `/api/product-outbounds` | 分页查询出库记录 | 需登录 |
| GET | `/api/product-outbounds/{id}` | 获取出库详情 | 需登录 |
| POST | `/api/product-outbounds` | 新增出库单 | ADMIN/WAREHOUSE |
| PUT | `/api/product-outbounds/{id}` | 修改出库单 | ADMIN/WAREHOUSE |
| DELETE | `/api/product-outbounds/{id}` | 删除出库单 | ADMIN |
| GET | `/api/product-outbounds/export/excel` | 导出 Excel | 需登录 |
| GET | `/api/product-outbounds/export/pdf` | 导出 PDF | 需登录 |
| GET | `/api/product-outbounds/{id}/print` | 打印出库单 | 需登录 |

### 3.5 库存管理 (InventoryController)

| 方法 | 路径 | 描述 | 权限 |
|:-----|:-----|:-----|:-----|
| GET | `/api/inventory` | 分页查询库存列表 | 需登录 |
| GET | `/api/inventory/summary` | 库存汇总统计 | 需登录 |
| POST | `/api/inventory/adjust` | 手动调整库存 | ADMIN/WAREHOUSE |

### 3.6 库存盘点 (InventoryCheckController)

| 方法 | 路径 | 描述 | 权限 |
|:-----|:-----|:-----|:-----|
| GET | `/api/inventory-checks` | 分页查询盘点记录 | 需登录 |
| GET | `/api/inventory-checks/{id}` | 获取盘点详情 | 需登录 |
| POST | `/api/inventory-checks` | 新建盘点单 | ADMIN/WAREHOUSE |
| PUT | `/api/inventory-checks/{id}` | 修改盘点单 | ADMIN/WAREHOUSE |
| DELETE | `/api/inventory-checks/{id}` | 删除盘点单 | ADMIN |
| PUT | `/api/inventory-checks/{id}/complete` | 完成盘点 | ADMIN/WAREHOUSE |
| GET | `/api/inventory-checks/{id}/details` | 获取盘点明细 | 需登录 |
| POST | `/api/inventory-checks/{id}/details` | 添加盘点明细 | ADMIN/WAREHOUSE |

### 3.7 库存预警 (InventoryAlertController)

| 方法 | 路径 | 描述 | 权限 |
|:-----|:-----|:-----|:-----|
| GET | `/api/inventory-alerts` | 分页查询预警(支持类型/级别/处理状态筛选) | 需登录 |
| GET | `/api/inventory-alerts/{id}/records` | 查询预警处理记录 | 需登录 |
| PUT | `/api/inventory-alerts/{id}/handle` | 处理预警(状态流转+留痕) | ADMIN/WAREHOUSE |

预警状态值域：`PENDING`(待处理)/`PROCESSING`(处理中)/`RESOLVED`(已处理)/`IGNORED`(已忽略)，与 `is_handled` 双写同步。预警来源：`SCHEDULED`(定时)/`REALTIME`(实时)/`MANUAL`(手工)；级别：`INFO`/`WARNING`/`CRITICAL`。

### 3.7.1 库存异动流水 (InventoryMovementController)

| 方法 | 路径 | 描述 | 权限 |
|:-----|:-----|:-----|:-----|
| GET | `/api/inventory-movements` | 分页查询异动流水 | 需登录 |
| GET | `/api/inventory-movements/batch-trace` | 批次追踪(链路+当前分布) | 需登录 |
| GET | `/api/inventory-movements/analyze` | 库存异动分析(list+summary+chartData) | 需登录 |
| GET | `/api/inventory-movements/export/excel` | 导出异动 Excel | 需登录 |
| GET | `/api/inventory-movements/export/pdf` | 导出异动 PDF | 需登录 |

异动类型：`ENTRY`(入库)/`OUTBOUND`(出库)/`ADJUST`(人工调整)/`CHECK_DIFF`(盘点差异)；方向：`IN`/`OUT`；异常标记：`NORMAL`/`ABNORMAL_FLUCTUATION`(异常波动)/`DUPLICATE_OP`(重复操作)。批次状态：`NORMAL`/`NEAR_EXPIRY`/`EXPIRED`/`DEPLETED`。

### 3.8 基础数据 (BaseDataController)

| 方法 | 路径 | 描述 | 权限 |
|:-----|:-----|:-----|:-----|
| GET | `/api/materials` | 查询原料列表 | 需登录 |
| POST | `/api/materials` | 新增原料 | ADMIN/WAREHOUSE |
| PUT | `/api/materials/{id}` | 修改原料 | ADMIN/WAREHOUSE |
| DELETE | `/api/materials/{id}` | 删除原料 | ADMIN |
| GET | `/api/material-categories` | 查询原料品类 | 需登录 |
| POST | `/api/material-categories` | 新增原料品类 | ADMIN |
| GET | `/api/products` | 查询产品列表 | 需登录 |
| POST | `/api/products` | 新增产品 | ADMIN/WAREHOUSE |
| GET | `/api/product-categories` | 查询产品品类 | 需登录 |
| GET | `/api/suppliers` | 查询供应商列表 | 需登录 |
| POST | `/api/suppliers` | 新增供应商 | ADMIN/WAREHOUSE |
| GET | `/api/customers` | 查询客户列表 | 需登录 |
| POST | `/api/customers` | 新增客户 | ADMIN/WAREHOUSE |
| GET | `/api/warehouses` | 查询仓库列表 | 需登录 |
| POST | `/api/warehouses` | 新增仓库 | ADMIN |

### 3.9 库位管理 (StorageLocationController)

| 方法 | 路径 | 描述 | 权限 |
|:-----|:-----|:-----|:-----|
| GET | `/api/storage-locations` | 查询库位列表 | 需登录 |
| POST | `/api/storage-locations` | 新增库位 | ADMIN |
| PUT | `/api/storage-locations/{id}` | 修改库位 | ADMIN |
| DELETE | `/api/storage-locations/{id}` | 删除库位 | ADMIN |

### 3.10 报表统计 (ReportController)

| 方法 | 路径 | 描述 | 权限 |
|:-----|:-----|:-----|:-----|
| GET | `/api/report/dashboard` | 工作台统计数据 | 需登录 |
| GET | `/api/report/purchase` | 采购统计报表 | 需登录 |
| GET | `/api/report/sales` | 销售统计报表 | 需登录 |
| GET | `/api/report/inventory-turnover` | 库存周转率分析 | 需登录 |

### 3.11 操作日志 (OperationLogController)

| 方法 | 路径 | 描述 | 权限 |
|:-----|:-----|:-----|:-----|
| GET | `/api/logs` | 分页查询操作日志 | ADMIN |
| GET | `/api/logs/{id}` | 获取日志详情 | ADMIN |

### 3.12 系统配置 (SystemConfigController)

| 方法 | 路径 | 描述 | 权限 |
|:-----|:-----|:-----|:-----|
| GET | `/api/configs` | 查询配置列表 | ADMIN |
| POST | `/api/configs` | 新增配置 | ADMIN |
| PUT | `/api/configs/{id}` | 修改配置 | ADMIN |
| DELETE | `/api/configs/{id}` | 删除配置 | ADMIN |

### 3.13 数据备份 (BackupController)

| 方法 | 路径 | 描述 | 权限 |
|:-----|:-----|:-----|:-----|
| GET | `/api/backup` | 获取备份列表 | ADMIN |
| POST | `/api/backup` | 创建备份 | ADMIN |
| POST | `/api/backup/restore/{fileName}` | 恢复备份 | ADMIN |
| POST | `/api/backup/restore/upload` | 上传并恢复 | ADMIN |
| GET | `/api/backup/download/{fileName}` | 下载备份文件 | ADMIN |
| DELETE | `/api/backup/{fileName}` | 删除备份 | ADMIN |

## 4. UI/UX 规范

### 4.1 色彩规范

#### 主色调

| 名称 | 色值 | 用途 |
|:-----|:-----|:-----|
| 主色 (Primary) | `#1890FF` | 主要按钮、链接、选中状态 |
| 成功色 (Success) | `#52C41A` | 成功提示、完成状态 |
| 警告色 (Warning) | `#FAAD14` | 警告提示、待处理状态 |
| 危险色 (Danger) | `#FF4D4F` | 错误提示、删除操作 |
| 信息色 (Info) | `#1890FF` | 信息提示 |

#### 文字颜色

| 名称 | 色值 | 用途 |
|:-----|:-----|:-----|
| 主要文字 | `#262626` | 标题、重要内容 |
| 常规文字 | `#595959` | 正文内容 |
| 次要文字 | `#8C8C8C` | 辅助说明 |
| 占位符 | `#BFBFBF` | 输入框提示 |

#### 边框与背景

| 名称 | 色值 | 用途 |
|:-----|:-----|:-----|
| 边框色 | `#D9D9D9` | 输入框边框、分割线 |
| 边框浅色 | `#E8E8E8` | 表格边框、卡片边框 |
| 页面背景 | `#F5F7FA` | 页面整体背景 |
| 卡片背景 | `#FFFFFF` | 卡片、模块背景 |
| 浅色背景 | `#FAFAFA` | hover 状态、斑马纹 |

### 4.2 字体规范

| 属性 | 值 | 说明 |
|:-----|:-----|:-----|
| 字体族 | `-apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'PingFang SC', 'Microsoft YaHei', sans-serif` | 系统默认字体栈 |
| 超小字号 | `12px` | 辅助说明、标签 |
| 小字号 | `14px` | 正文内容、表格 |
| 基础字号 | `14px` | 默认文字大小 |
| 中等字号 | `16px` | 二级标题 |
| 大字号 | `18px` | 一级标题 |
| 超大字号 | `24px` | 页面标题 |

### 4.3 圆角规范

| 名称 | 值 | 用途 |
|:-----|:-----|:-----|
| 小圆角 | `4px` | 按钮、输入框、标签 |
| 中圆角 | `8px` | 卡片、弹窗 |
| 大圆角 | `12px` | 大卡片、特殊容器 |

### 4.4 阴影规范

| 名称 | 值 | 用途 |
|:-----|:-----|:-----|
| 小阴影 | `0 2px 8px rgba(0,0,0,0.08)` | 下拉菜单、Tooltip |
| 中阴影 | `0 4px 16px rgba(0,0,0,0.12)` | 卡片、悬浮层 |
| 大阴影 | `0 8px 24px rgba(0,0,0,0.16)` | 弹窗、抽屉 |

### 4.5 间距规范

| 名称 | 值 | 用途 |
|:-----|:-----|:-----|
| 超小间距 | `4px` | 图标与文字间距 |
| 小间距 | `8px` | 元素内部间距 |
| 中间距 | `16px` | 模块内部间距 |
| 大间距 | `24px` | 模块之间间距 |
| 超大间距 | `32px` | 区块之间间距 |

### 4.6 布局规范

| 属性 | 值 | 说明 |
|:-----|:-----|:-----|
| 侧边栏宽度 | `220px` | 展开状态 |
| 侧边栏收起宽度 | `64px` | 收起状态 |
| 头部高度 | `56px` | 固定头部 |
| 内容区内边距 | `24px` | 页面内容区域 |
| 表格行高 | `54px` | 数据表格 |

### 4.7 交互规范

1. **按钮状态**
   - 默认状态：正常颜色
   - Hover 状态：颜色加深 10%
   - Active 状态：颜色加深 20%
   - Disabled 状态：透明度 50%，禁止点击

2. **加载状态**
   - 页面加载：顶部进度条 (NProgress)
   - 按钮加载：显示 loading 图标
   - 表格加载：骨架屏或 loading 遮罩

3. **表单验证**
   - 实时验证：失焦时验证
   - 提交验证：点击提交时全量验证
   - 错误提示：红色边框 + 下方错误文字

4. **消息反馈**
   - 成功：绿色 Message 提示，2 秒自动消失
   - 警告：橙色 Message 提示
   - 错误：红色 Message 提示
   - 确认操作：Modal 或 Popconfirm 二次确认

5. **快捷键**
   - `F1`：打开帮助中心
   - `F2`：聚焦搜索框
   - `F3`：新建记录
   - `F4`：导出数据
   - `Escape`：关闭弹窗
   - `Enter`：确认搜索

### 4.8 响应式断点

| 名称 | 宽度 | 说明 |
|:-----|:-----|:-----|
| 超大屏 | `≥1920px` | 大显示器 |
| 大屏 | `≥1200px` | 普通显示器 |
| 中屏 | `≥992px` | 小显示器、横屏平板 |
| 小屏 | `≥768px` | 平板 |
| 超小屏 | `<768px` | 手机 |
