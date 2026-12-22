# 高校固定资产信息管理系统（后端）

面向高校资产管理场景的固定资产信息管理系统后端，覆盖资产台账、入库、借用、归还、调拨、维修、盘点和处置全流程。资产状态由业务单据驱动变更，每次变更写入资产流水，可追溯。

前端仓库：https://github.com/manjibern-coder/university-assets-frontend

## 技术栈

- JDK 17
- Spring Boot 3.5.7
- MyBatis-Plus 3.5.9
- MySQL 8.0
- JWT（JJWT 0.12.6）登录鉴权
- Knife4j 接口文档

## 功能模块

- 登录与角色权限（RBAC）
- 工作台数据统计
- 资产台账：新增、编辑、详情、流水查询
- 入库：建单、验收
- 借用：建单、确认借出
- 归还：建单、确认归还
- 调拨：建单、发出、接收、驳回
- 维修：报修、受理、修复验收
- 盘点：建单、逐件盘点、结束盘点
- 处置：申请、三级审批

资产状态：0 待入库、1 闲置、2 在用、3 调拨中、4 维修中、5 待处置、6 已处置。

## 快速开始

### 1. 建库

先启动 MySQL 8.0，然后依次执行：

```bash
mysql -u root -p < db/schema.sql
mysql -u root -p university_assets < db/init-data.sql
```

`schema.sql` 创建 `university_assets` 库和 15 张表，`init-data.sql` 写入角色、部门、分类、示例用户和 20 条模拟资产。

### 2. 配置

数据库密码和 JWT 密钥通过环境变量传入，不要把真实密码写进代码仓库：

```bash
export DB_PASSWORD=你的MySQL密码
export JWT_SECRET=一串32位以上的随机字母数字
```

Windows PowerShell：

```powershell
$env:DB_PASSWORD="你的MySQL密码"
$env:JWT_SECRET="一串32位以上的随机字母数字"
```

### 3. 启动

```bash
./mvnw spring-boot:run
```

启动后后端监听 `http://localhost:8080`，接口文档在 `http://localhost:8080/doc.html`。

## Docker 一键部署

根目录新建 .env，填 DB_PASSWORD 和 JWT_SECRET 两行，然后：

```bash
docker compose up --build
```

MySQL 和后端一起启动，后端监听 8080。

## 演示账号

初始化数据自带演示账号，密码统一为 `123456`，正式使用前请先修改：

| 账号 | 角色 |
| --- | --- |
| admin | 系统管理员 |
| wangzc | 资产管理员 |
| zhangsan | 普通用户 |

## 说明

本项目为本科毕业设计作品，持续完善中。
