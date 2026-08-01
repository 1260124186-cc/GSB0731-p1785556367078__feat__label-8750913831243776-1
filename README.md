# 橡胶出入库管理系统

基于 Vue 3 + Spring Boot 3 的橡胶原料与产品出入库管理系统，实现数字化库存管理、原料来源追溯、产品流向跟踪和实时数据分析。
## How to Run

```bash
# 克隆项目后，在根目录执行
docker compose up --build -d

# 查看服务状态
docker compose ps

# 查看日志
docker compose logs -f

# 停止服务
docker compose down
```

首次启动需要等待 MySQL 初始化完成（约 30-60 秒），之后访问：
- 前端管理后台: http://localhost:8081
- 后端 API: http://localhost:8080/api

> **升级已部署环境（已有 MySQL 数据卷）**：库存预警增强、批次追踪、库存异动分析、预警处理记录相关的新表与字段仅在全新初始化的库中通过 `schema.sql` 自动创建。若数据库已存在，请手动执行幂等迁移脚本（新增 `biz_inventory_movement`、`biz_inventory_alert_record` 表，为 `biz_inventory_alert` 补充来源/级别/阈值/处理状态等字段，并回填历史出入库流水）：
>
> ```bash
> docker exec -i rubber-mysql mysql -uroot -proot rubber_inventory < backend/src/main/resources/db/migration_v2.sql
> ```

## Services

| 服务 | 端口 | 说明 |
|:-----|:-----|:-----|
| frontend-admin | 8081 | 前端管理后台 (Vue 3 + Element Plus) |
| backend | 8080 | 后端 API 服务 (Spring Boot 3) |
| mysql | 3306 | MySQL 8.0 数据库 |
| redis | 6379 | Redis 7 缓存 |

## 测试账号

| 用户名 | 密码 | 角色 | 权限说明 |
|:-------|:-----|:-----|:---------|
| admin | 123456 | 系统管理员 | 全部权限，包括用户管理、数据备份等 |
| warehouse | 123456 | 仓库管理员 | 出入库管理、库存管理、基础数据管理 |
| user | 123456 | 普通用户 | 只读权限，仅查看数据 |

## 题目内容

#橡胶出入库管理系统需求文档

## 1.项目概述

### 1.1项目背景
随着公司橡胶业务规模的扩大，传统的人工记录方式已无法满足对原料采购、库存管理和产品销售的精准控制需求。为提高运营效率、降低库存成本、实现数据化管理，特开发橡胶出入库管理系统。

### 1.2项目目标
-实现橡胶原料与产品的数字化库存管理
-跟踪原料来源与产品流向，建立完整追溯体系
-提供实时库存数据，支持决策分析
-减少人为错误，提高出入库操作效率

## 2.功能需求

### 2.1原料入库管理
#### 2.1.1入库登记
-原料基本信息：原料编号、品名（如天然橡胶、合成橡胶）、等级、批次号
-入库信息：入库日期、入库单号、数量（支持公斤/吨等单位选择）、单价（元/公斤）、总金额
-来源信息：供应商名称、来源地（精确到省市）、联系人、联系电话
-质量信息：检验报告编号、检验结果、检验员
-仓库信息：存放仓库、库位编号

#### 2.1.2入库记录管理
-查看所有入库记录，支持多条件筛选（日期范围、供应商、原料类型等）
-入库记录修改与删除（需权限控制）
-入库单打印与导出（Excel、PDF格式）

### 2.2产品出库管理
#### 2.2.1出库登记
-产品基本信息：产品编号、品名、规格、批次号
-出库信息：出库日期、出库单号、数量、单价、总金额
-客户信息：客户名称、发出地（精确到省市）、联系人、联系电话
-物流信息：运输方式、承运商、运单号
-仓库信息：出库仓库、库位编号

#### 2.2.2出库记录管理
-查看所有出库记录，支持多条件筛选
-出库记录修改与删除（需权限控制）
-出库单打印与导出

### 2.3库存管理
#### 2.3.1实时库存查看
-按原料/产品分类显示当前库存
-按仓库/库位查看库存分布
-库存数量、平均成本、总价值统计

#### 2.3.2库存预警
-设置原料最低库存警戒线，低于警戒线时自动提醒
-设置产品最高库存限额，超过限额时自动提醒
-临期原料提醒（针对有保质期要求的原料）

#### 2.3.3库存盘点
-生成盘点计划
-盘点数据录入与差异分析
-盘点报告生成

### 2.4查询与报表
#### 2.4.1综合查询
-出入库记录查询（按时间、物料、客户/供应商等维度）
-库存历史查询（查看指定物料库存变化历史）

#### 2.4.2统计分析报表
-原料采购统计报表（按供应商、时间段、原料类型统计）
-产品销售统计报表（按客户、时间段、产品类型统计）
-库存周转率分析
-毛利分析报表（销售收入-原料成本）

### 2.5基础数据管理
-原料品类管理：增删改查原料类别与属性
-产品信息管理：增删改查产品信息
-供应商管理：供应商档案管理
-客户管理：客户档案管理
-仓库与库位管理：仓库结构设置

### 2.6系统管理
-用户管理：用户账号、角色、权限设置
-操作日志：记录所有关键操作（增删改查）
-数据备份与恢复
-系统参数配置

## 3.非功能需求

### 3.1性能需求
-系统响应时间：常规操作响应时间小于2秒，复杂查询小于5秒
-支持至少50个并发用户
-数据加载：万级数据记录查询时间不超过3秒

### 3.2安全性需求
-用户登录验证与权限控制
-敏感数据加密存储
-防止SQL注入等常见网络攻击
-操作日志记录与审计

### 3.3可用性需求
-界面简洁直观，操作流程不超过3步
-提供完整操作提示与验证
-支持键盘快捷键操作
-提供操作手册与在线帮助

### 3.4兼容性需求
-支持主流浏览器（Chrome、Edge、Firefox最新版本）
-支持Windows、macOS操作系统
-移动端适配（至少支持平板设备查看）

## 4.数据需求

### 4.1主要数据表结构
#### 4.1.1原料入库表
|字段名|类型|说明|必填|
|--------|------|------|------|
| id |整数|主键|是|
| entry_no |字符串|入库单号|是|
| material_id |整数|原料ID |是|
| batch_no |字符串|批次号|是|
| quantity |小数|数量|是|
| unit |字符串|单位|是|
| unit_price |小数|单价|是|
| total_amount |小数|总金额|是|
| supplier_id |整数|供应商ID |是|
| origin_location |字符串|来源地|是|
| warehouse_id |整数|仓库ID |是|
| storage_location |字符串|库位|是|
| entry_date |日期|入库日期|是|
| inspector |字符串|检验员|否|
| remark |文本|备注|否|

#### 4.1.2产品出库表
|字段名|类型|说明|必填|
|--------|------|------|------|
| id |整数|主键|是|
| outbound_no |字符串|出库单号|是|
| product_id |整数|产品ID |是|
| batch_no |字符串|批次号|是|
| quantity |小数|数量|是|
| unit |字符串|单位|是|
| unit_price |小数|单价|是|
| total_amount |小数|总金额|是|
| customer_id |整数|客户ID |是|
| destination |字符串|发出地|是|
| warehouse_id |整数|仓库ID |是|
| storage_location |字符串|库位|是|
| outbound_date |日期|出库日期|是|
| transporter |字符串|承运商|否|
| remark |文本|备注|否|

## 5.接口需求（可选）
-与公司ERP系统对接（如SAP、金蝶等）
-与财务系统数据对接
-与供应商/客户系统对接
-条形码/二维码扫描设备接口

## 6.部署环境
-服务器操作系统：Windows Server 2019或Linux CentOS 7+
-数据库：MySQL 8.0+或SQL Server 2019+
- Web服务器：nginx
-客户端：支持HTML5的现代浏览器
-技术要求：前段vue，后端java，整体架构为微服务

## 7.项目交付物
1.可运行的系统软件
2.数据库设计文档
3.系统安装部署文档
4.用户操作手册
5.系统管理员手册
6.源代码及开发文档（如适用）

## 8.附录

### 8.1术语解释
-原料：指生产用的橡胶原材料
-产品：指加工后的橡胶制品
-来源地：原料采购的具体地理位置
-发出地：产品发送到的具体地理位置

### 8.2相关文档引用
（此处可列出相关的业务规范、技术标准等参考文档）

---

**文档版本记录**

| 版本 | 日期 | 修改内容 | 修改人 |
|:-----|:-----|:---------|:-------|
| 1.0 | 2023-10-15 | 初始版本创建 | 系统分析师 |
| 1.1 | 2023-10-18 | 增加数据表结构说明 | 系统分析师 |

---

这份需求文档涵盖了橡胶出入库管理系统的主要功能和非功能需求。您可以根据实际业务需求调整具体细节，如增加特殊的业务规则、报表格式或集成需求等。建议在系统开发前，与各相关部门（采购、生产、销售、仓库）进一步沟通，确认具体业务细节。

---

## 项目介绍

一套完整的橡胶原料与产品出入库管理系统，实现数字化库存管理、原料来源追溯、产品流向跟踪和实时数据分析。

## 功能特性

### 核心功能
- **原料入库管理**: 原料登记、入库单管理、检验记录、Excel/PDF 导出、打印
- **产品出库管理**: 产品出库、客户发货、物流跟踪、Excel/PDF 导出、打印
- **库存管理**: 实时库存查询、库存预警、库存盘点、手动入库调整
- **报表统计**: 采购报表、销售报表、库存周转分析、ECharts 可视化

### 基础数据
- 原料品类与信息管理
- 产品品类与信息管理
- 供应商档案管理
- 客户档案管理
- 仓库与库位管理

### 系统管理
- 用户管理与权限控制
- 角色权限配置
- 操作日志审计
- 系统参数配置
- 数据库备份与恢复
- 帮助中心与快捷键支持

### 用户体验
- 响应式设计，支持平板和移动端
- 全局键盘快捷键 (F1-F4)
- 搜索框 Enter 键快速搜索
- 在线帮助文档

### 快捷键

| 快捷键 | 功能 | 适用范围 |
|:-------|:-----|:---------|
| F1 | 打开帮助中心 | 全局 |
| F2 | 聚焦搜索框 | 列表页面 |
| F3 | 新建记录 | 列表页面 |
| F4 | 导出数据 | 列表页面 |
| Escape | 关闭弹窗 | 弹窗打开时 |
| Enter | 确认搜索 | 搜索框内 |

## 技术栈

### 后端 (backend)
- Java 17 + Spring Boot 3.2
- MyBatis-Plus 3.5
- MySQL 8.0
- Redis 7
- Spring Security + JWT

### 前端 (frontend-admin)
- Vue 3 + Vite 5
- Element Plus
- Pinia
- Vue Router 4
- ECharts

## 项目结构

```
├── backend/                          # 后端项目 (Spring Boot)
│   ├── Dockerfile                    # 后端 Docker 构建文件
│   ├── pom.xml                       # Maven 配置
│   └── src/main/
│       ├── java/com/rubber/inventory/
│       │   ├── RubberInventoryApplication.java  # 启动类
│       │   ├── annotation/           # 自定义注解 (OperationLog)
│       │   ├── aspect/               # AOP 切面 (OperationLogAspect)
│       │   ├── common/               # 通用类 (Result, PageResult, ResultCode, Constants)
│       │   ├── config/               # 配置类 (SecurityConfig, RedisConfig, CorsConfig,MybatisPlusConfig)
│       │   ├── controller/           # REST 控制器 (13 个: Auth, User, MaterialEntry, ProductOutbound, Inventory, Report, Backup 等)
│       │   ├── dto/                  # 数据传输对象 (LoginDTO, UserDTO, MaterialEntryDTO, ProductOutboundDTO 等)
│       │   ├── entity/               # 实体类 (22 个: User, Material, Product, Inventory, Warehouse 等)
│       │   ├── exception/            # 异常处理 (BusinessException, GlobalExceptionHandler)
│       │   ├── mapper/               # MyBatis Mapper (21 个)
│       │   ├── security/             # 安全相关 (JwtTokenProvider, JwtAuthenticationFilter, SecurityUser)
│       │   ├── service/              # 业务服务层 (接口 + impl 实现类)
│       │   └── vo/                   # 视图对象 (LoginVO, UserVO, DashboardVO, BackupVO 等)
│       └── resources/
│           ├── application.yml       # 应用配置
│           └── db/
│               ├── schema.sql        # 数据库表结构
│               └── data.sql          # 初始化数据
│
├── frontend-admin/                   # 前端项目 (Vue 3)
│   ├── Dockerfile                    # 前端 Docker 构建文件
│   ├── index.html                    # 入口 HTML
│   ├── nginx.conf                    # Nginx 配置
│   ├── package.json                  # NPM 配置
│   ├── vite.config.js                # Vite 配置
│   ├── public/                       # 静态资源
│   │   └── favicon.svg               # 网站图标
│   └── src/
│       ├── App.vue                   # 根组件
│       ├── main.js                   # 入口文件
│       ├── api/                      # API 接口封装 (auth, material, product, inventory, system)
│       ├── components/               # 公共组件
│       │   └── Layout/               # 布局组件
│       ├── router/                   # 路由配置
│       ├── store/                    # Pinia 状态管理 (app, user)
│       ├── styles/                   # 全局样式 (variables, index)
│       ├── utils/                    # 工具函数 (request, auth, shortcuts, validate)
│       └── views/                    # 页面视图
│           ├── login/                # 登录页
│           ├── dashboard/            # 工作台
│           ├── material/             # 原料管理 (category, list, entry, supplier)
│           ├── product/              # 产品管理 (category, list, outbound, customer)
│           ├── inventory/            # 库存管理 (list, warehouse, location, check, alert)
│           ├── report/               # 报表统计
│           ├── system/               # 系统管理 (user, config, log, backup)
│           ├── help/                 # 帮助中心
│           └── error/                # 错误页面 (404)
│
├── docs/                             # 项目文档
│   └── project_design.md             # 项目设计文档 (架构图、ER图、接口清单、UI规范)
│
├── docker-compose.yml                # Docker Compose 编排文件
├── .gitignore                        # Git 忽略配置
└── README.md                         # 项目说明
```

## API 接口

- `/api/auth/*` - 认证相关
- `/api/users/*` - 用户管理
- `/api/material-entries/*` - 原料入库 (含导出/打印)
- `/api/product-outbounds/*` - 产品出库 (含导出/打印)
- `/api/inventory/*` - 库存管理
- `/api/inventory-checks/*` - 库存盘点
- `/api/inventory-alerts/*` - 库存预警 (含处理流转/处理记录)
- `/api/inventory-movements/*` - 库存异动流水 (含批次追踪/异动分析/导出)
- `/api/backup/*` - 数据备份恢复
- `/api/logs/*` - 操作日志
- `/api/report/*` - 报表统计

## 许可证

MIT License
