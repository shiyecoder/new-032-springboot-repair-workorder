# 基于SpringBoot+Vue的上门维修工单与备件管理系统

**项目编号** `NEW-032`  
**技术栈** Spring Boot / Vue / MySQL

需要源码、SQL 或配套资料，请通过[领取说明](https://github.com/shiyecoder/project-showcase/blob/main/GET-PROJECT.md)里的微信或抖音联系，发送「领取项目 NEW-032，基于SpringBoot+Vue的上门维修工单与备件管理系统」。具体材料以回复为准。

## 项目简介

报修、派单、上门、检测、报价、维修、收费、回访全流程线上化，师傅接单时可见历史故障与常用备件，备件库存与工单联动扣减。

家电维修、水电维修上门服务，报修靠电话、派单靠微信，师傅带什么件靠猜。到了现场发现没带配件，二次上门成本全由公司承担。

#### 适用角色

- **客户**　在线报修、上传故障照片、确认报价、评价。
- **维修师傅**　接单、上门签到、检测报价、领用备件、完工。
- **调度员**　派单、改派、紧急工单插队。

#### 核心功能

**报修与派单**

- **在线报修**　选设备类型、描述故障、传照片。
- **智能派单**　按区域、技能、在手单量分配。
- **紧急插队**　紧急工单置顶并短信通知。

**现场作业**

- **上门签到**　定位打卡，超时提醒。
- **检测报价**　标准价目表选配，自动合计。
- **领用备件**　扫码领用，库存实时扣减。
- **完工签字**　客户电子签字确认。

**备件与回访**

- **库存管理**　出入库、盘点、低库存提醒。
- **回访**　48 小时内电话或问卷。
- **返修**　7 天内同故障免上门费。

#### 业务流程与规则

**核心业务流程**

客户提交报修，填写故障描述并上传照片。调度按区域与技能派单，紧急工单标记优先级。师傅接单并上门签到，检测后提交报价。客户确认报价，师傅领用备件并维修。完工上传照片，客户签字确认并支付。48 小时内回访，同一故障 7 天内返修免上门费。

**关键业务规则**

报价未确认不可施工与领用备件。备件库存不足时不可领用，需调拨或改约。同一设备 7 天内同故障返修免收上门费。紧急工单 2 小时内未接单自动改派。

#### 系统设计

- **分层约定**　Controller 只做参数校验与协议转换，业务规则全部落在 Service，Mapper 只负责数据访问。跨表事务在 Service 层用 @Transactional 声明，禁止在 Controller 中开启事务。

#### 业务数据

- **维修工单**　相关记录包括工单号、客户、设备类型、故障描述、故障照片、地址、普通、加急、紧急。
- **维修师傅**　相关记录包括姓名、电话、擅长设备类型、服务区域、是否在岗、评分。
- **维修报价**　相关记录包括工单、人工费、备件费、合计、待确认、已确认、已拒绝。
- **备件库**　相关记录包括备件名、型号、单位、售价、库存、安全库存。
- **备件领用**　相关记录包括工单、备件、数量、领用人、领用时间。

#### 技术栈与数据关联

案例采用 Spring Boot、MyBatis-Plus、Vue 3、Element Plus 和 MySQL。前端按角色提供操作页面、详情和查询入口，后端集中处理数据校验和业务状态，数据库保存流程各阶段产生的记录。阅读项目时可以先用维修工单、维修师傅、维修报价定位核心数据，再对照页面操作前后的记录变化。查看业务页面时，可以把当前状态、提交人和处理结果放在一起核对。同一条记录从办理页面进入汇总查询之后，可以继续按对应业务条件回查详情，便于解释统计结果来自哪些操作。

## 界面截图

[![项目界面 1](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-032/01.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-032/01.jpg)
[![项目界面 2](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-032/02.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-032/02.jpg)

[![项目界面 3](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-032/03.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-032/03.jpg)
[![项目界面 4](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-032/04.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-032/04.jpg)

[![项目界面 5](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-032/05.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-032/05.jpg)
[![项目界面 6](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-032/06.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-032/06.jpg)

[![项目界面 7](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-032/07.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-032/07.jpg)
[![项目界面 8](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-032/08.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-032/08.jpg)

[![项目界面 9](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-032/09.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-032/09.jpg)
[![项目界面 10](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-032/10.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-032/10.jpg)

### 功能要点

- 报修与派单

- 现场作业

- 备件与回访

### 演示视频

原项目包含演示视频。联系时发送「领取项目 NEW-032」，可一并询问对应视频。

[返回项目总目录](https://github.com/shiyecoder/project-showcase)
