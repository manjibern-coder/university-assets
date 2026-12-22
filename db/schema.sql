SET NAMES utf8mb4;
-- ============================================================
-- 高校固定资产信息管理系统 - 建库建表 SQL（按设计包版）
-- MySQL 8.0，字符集 utf8mb4，排序规则 utf8mb4_0900_ai_ci，引擎 InnoDB
-- 表名、字段名、状态编码与《高校固定资产信息管理系统设计包》
-- （fixed-assets-design-package.docx）第 1、3 章完全一致，全包只用这一套命名。
--
-- 注意：早上那份骨架里的 db/schema.sql 用的是旧表名
-- （asset / stock_in / requisition / transfer / repair …），
-- 与设计包不一致，不要再用，以这份为准。
--
-- 用法（二选一）：
--   1) DBeaver：新建查询，粘贴全文执行
--   2) 命令行：mysql -u root -p < schema.sql
-- 前提：MySQL 已启动（安装清单第 5 步的 docker 命令，库名 university_assets）
-- 外键字段只建普通索引，不建强制 FOREIGN KEY 约束，方便先插基础数据再补业务单。
-- ============================================================

CREATE DATABASE IF NOT EXISTS university_assets
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE university_assets;

-- ------------------------------------------------------------
-- 1. 部门表 sys_dept：学院、处室等组织机构，支持上下级
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_dept (
                                        id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '部门主键',
                                        dept_code        VARCHAR(32)  NOT NULL COMMENT '部门编码，全校唯一',
    dept_name        VARCHAR(100) NOT NULL COMMENT '部门名称',
    parent_id        BIGINT       NOT NULL DEFAULT 0 COMMENT '上级部门 id，0 为顶级',
    leader_user_id   BIGINT       NULL     COMMENT '部门负责人 user_id',
    sort_no          INT          NOT NULL DEFAULT 0 COMMENT '排序号',
    status           TINYINT      NOT NULL DEFAULT 1 COMMENT '1 启用，0 停用',
    create_by        BIGINT       NULL     COMMENT '创建人 user_id',
    create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by        BIGINT       NULL     COMMENT '最后修改人 user_id',
    update_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
    deleted          TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删，1 已删',
    PRIMARY KEY (id),
    UNIQUE KEY uk_dept_code (dept_code),
    KEY idx_parent_id (parent_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='部门表';

-- ------------------------------------------------------------
-- 2. 用户表 sys_user：登录账号与所属部门
--    password 存 BCrypt 哈希，不存明文（见 init-data.sql 的说明）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_user (
                                        id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户主键',
                                        username    VARCHAR(50)  NOT NULL COMMENT '登录账号，全校唯一',
    password    VARCHAR(100) NOT NULL COMMENT '密码哈希（BCrypt）',
    real_name   VARCHAR(50)  NOT NULL COMMENT '姓名',
    dept_id     BIGINT       NOT NULL COMMENT '所属部门，关联 sys_dept',
    phone       VARCHAR(20)  NULL     COMMENT '手机号',
    email       VARCHAR(100) NULL     COMMENT '邮箱',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1 启用，0 停用',
    create_by   BIGINT       NULL     COMMENT '创建人 user_id',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by   BIGINT       NULL     COMMENT '最后修改人 user_id',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删，1 已删',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    KEY idx_dept_id (dept_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ------------------------------------------------------------
-- 3. 角色表 sys_role：四个内置角色，编码固定
--    ADMIN 系统管理员，ASSET_ADMIN 资产管理员，USER 普通用户，APPROVER 审批人
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_role (
                                        id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '角色主键',
                                        role_code   VARCHAR(32)  NOT NULL COMMENT '角色编码：ADMIN / ASSET_ADMIN / USER / APPROVER',
    role_name   VARCHAR(50)  NOT NULL COMMENT '角色名称',
    remark      VARCHAR(255) NULL     COMMENT '备注',
    create_by   BIGINT       NULL     COMMENT '创建人 user_id',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by   BIGINT       NULL     COMMENT '最后修改人 user_id',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删，1 已删',
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_code (role_code)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- ------------------------------------------------------------
-- 4. 用户角色表 sys_user_role：用户与角色多对多
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_user_role (
                                             id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
                                             user_id     BIGINT       NOT NULL COMMENT '用户 id，关联 sys_user',
                                             role_id     BIGINT       NOT NULL COMMENT '角色 id，关联 sys_role',
                                             create_by   BIGINT       NULL     COMMENT '创建人 user_id',
                                             create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                             update_by   BIGINT       NULL     COMMENT '最后修改人 user_id',
                                             update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
                                             deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删，1 已删',
                                             PRIMARY KEY (id),
    UNIQUE KEY uk_user_role (user_id, role_id),
    KEY idx_role_id (role_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色表';

-- ------------------------------------------------------------
-- 5. 资产分类表 asset_category：按国标分类维护
--    如通用设备、专用设备、家具用具；depreciation_years 供折旧计算
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS asset_category (
                                              id                 BIGINT       NOT NULL AUTO_INCREMENT COMMENT '分类主键',
                                              category_code      VARCHAR(32)  NOT NULL COMMENT '分类编码，全校唯一',
    category_name      VARCHAR(100) NOT NULL COMMENT '分类名称',
    parent_id          BIGINT       NOT NULL DEFAULT 0 COMMENT '上级分类 id，0 为顶级',
    depreciation_years INT          NULL     COMMENT '折旧年限（年）',
    sort_no            INT          NOT NULL DEFAULT 0 COMMENT '排序号',
    status             TINYINT      NOT NULL DEFAULT 1 COMMENT '1 启用，0 停用',
    create_by          BIGINT       NULL     COMMENT '创建人 user_id',
    create_time        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by          BIGINT       NULL     COMMENT '最后修改人 user_id',
    update_time        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
    deleted            TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删，1 已删',
    PRIMARY KEY (id),
    UNIQUE KEY uk_category_code (category_code),
    KEY idx_parent_id (parent_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资产分类表';

-- ------------------------------------------------------------
-- 6. 资产主表 asset_info：资产台账，一件资产一行
--    资产状态只有 7 种：0 待入库、1 闲置、2 在用、3 调拨中、4 维修中、5 待处置、6 已处置
--    status 只能由业务单据在事务内更新，禁止在页面上直接改台账状态。
--    只有 status = 1（闲置）的资产可以被借用。
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS asset_info (
                                          id               BIGINT        NOT NULL AUTO_INCREMENT COMMENT '资产主键',
                                          asset_code       VARCHAR(32)   NOT NULL COMMENT '资产编码，二维码内容，全校唯一',
    asset_name       VARCHAR(100)  NOT NULL COMMENT '资产名称',
    category_id      BIGINT        NOT NULL COMMENT '所属分类，关联 asset_category',
    spec_model       VARCHAR(100)  NULL     COMMENT '规格型号',
    brand            VARCHAR(50)   NULL     COMMENT '品牌',
    serial_no        VARCHAR(64)   NULL     COMMENT '出厂序列号',
    unit             VARCHAR(20)   NULL     DEFAULT '台' COMMENT '计量单位',
    original_value   DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '原值（元）',
    net_value        DECIMAL(12,2) NULL     COMMENT '净值（元）',
    purchase_date    DATE          NULL     COMMENT '购置日期',
    supplier         VARCHAR(100)  NULL     COMMENT '供应商',
    storage_location VARCHAR(100)  NULL     COMMENT '存放地点',
    dept_id          BIGINT        NOT NULL COMMENT '归属部门，关联 sys_dept',
    current_dept_id  BIGINT        NULL     COMMENT '当前使用部门，闲置时为空',
    current_user_id  BIGINT        NULL     COMMENT '当前使用人，闲置时为空',
    status           TINYINT       NOT NULL DEFAULT 0 COMMENT '资产状态：0 待入库，1 闲置，2 在用，3 调拨中，4 维修中，5 待处置，6 已处置',
    is_qr_printed    TINYINT       NOT NULL DEFAULT 0 COMMENT '二维码标签是否已打印：0 否，1 是',
    remark           VARCHAR(255)  NULL     COMMENT '备注',
    create_by        BIGINT        NULL     COMMENT '创建人 user_id',
    create_time      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by        BIGINT        NULL     COMMENT '最后修改人 user_id',
    update_time      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
    deleted          TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删，1 已删',
    PRIMARY KEY (id),
    UNIQUE KEY uk_asset_code (asset_code),
    KEY idx_status_dept (status, dept_id),
    KEY idx_category_id (category_id),
    KEY idx_current_user_id (current_user_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资产主表';

-- ------------------------------------------------------------
-- 7. 入库登记单 asset_inbound：登记模块单据
--    一张入库单登记一件资产，验收通过后资产由待入库变为闲置
--    单据编号 bill_no：前缀 RK + 日期 + 四位流水，如 RK202611200001
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS asset_inbound (
                                             id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
                                             bill_no        VARCHAR(32)  NOT NULL COMMENT '单据编号，前缀 RK',
    asset_id       BIGINT       NOT NULL COMMENT '资产 id，关联 asset_info',
    source_type    TINYINT      NOT NULL DEFAULT 1 COMMENT '来源：1 购置，2 调入，3 捐赠，4 自制',
    invoice_no     VARCHAR(64)  NULL     COMMENT '发票号',
    accept_user_id BIGINT       NULL     COMMENT '验收人 user_id',
    accept_time    DATETIME     NULL     COMMENT '验收时间',
    status         TINYINT      NOT NULL DEFAULT 0 COMMENT '0 待验收，1 已验收，2 已退回',
    remark         VARCHAR(255) NULL     COMMENT '备注',
    create_by      BIGINT       NULL     COMMENT '创建人 user_id',
    create_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by      BIGINT       NULL     COMMENT '最后修改人 user_id',
    update_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
    deleted        TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删，1 已删',
    PRIMARY KEY (id),
    UNIQUE KEY uk_bill_no (bill_no),
    KEY idx_asset_id (asset_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='入库登记单';

-- ------------------------------------------------------------
-- 8. 借用单 asset_borrow：借用模块单据
--    记录谁在何时借走了哪件资产、应还日期；借出确认时资产由闲置变为在用
--    单据编号 bill_no：前缀 JY，如 JY202602180001
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS asset_borrow (
                                            id                   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
                                            bill_no              VARCHAR(32)  NOT NULL COMMENT '单据编号，前缀 JY',
    asset_id             BIGINT       NOT NULL COMMENT '资产 id，关联 asset_info',
    borrow_user_id       BIGINT       NOT NULL COMMENT '借用人 user_id',
    borrow_dept_id       BIGINT       NOT NULL COMMENT '借用部门 dept_id',
    borrow_time          DATETIME     NOT NULL COMMENT '借出时间',
    expected_return_date DATE         NOT NULL COMMENT '应还日期',
    actual_return_time   DATETIME     NULL     COMMENT '实际归还时间（归还时回填）',
    purpose              VARCHAR(255) NULL     COMMENT '借用用途',
    confirm_user_id      BIGINT       NULL     COMMENT '借出确认人（资产管理员）',
    status               TINYINT      NOT NULL DEFAULT 0 COMMENT '0 待确认，1 借用中，2 已归还，3 已逾期，4 已取消',
    create_by            BIGINT       NULL     COMMENT '创建人 user_id',
    create_time          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by            BIGINT       NULL     COMMENT '最后修改人 user_id',
    update_time          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
    deleted              TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删，1 已删',
    PRIMARY KEY (id),
    UNIQUE KEY uk_bill_no (bill_no),
    KEY idx_asset_status (asset_id, status),
    KEY idx_borrow_user_id (borrow_user_id),
    KEY idx_expected_return_date (expected_return_date)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='借用单';

-- ------------------------------------------------------------
-- 9. 归还单 asset_return：归还模块单据，与借用单一一对应
--    记录归还验损结果；确认归还后资产由在用变为闲置（损坏则转维修）
--    单据编号 bill_no：前缀 GH，如 GH202608180001
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS asset_return (
                                            id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
                                            bill_no         VARCHAR(32)  NOT NULL COMMENT '单据编号，前缀 GH',
    borrow_id       BIGINT       NOT NULL COMMENT '对应借用单 id，关联 asset_borrow',
    asset_id        BIGINT       NOT NULL COMMENT '资产 id（冗余，便于查询）',
    return_user_id  BIGINT       NOT NULL COMMENT '归还人 user_id',
    return_time     DATETIME     NOT NULL COMMENT '归还时间',
    condition_type  TINYINT      NOT NULL DEFAULT 1 COMMENT '完好情况：1 完好，2 轻微损坏，3 严重损坏',
    damage_desc     VARCHAR(255) NULL     COMMENT '损坏说明',
    confirm_user_id BIGINT       NULL     COMMENT '归还确认人（资产管理员）',
    status          TINYINT      NOT NULL DEFAULT 0 COMMENT '0 待确认，1 已确认，2 已驳回',
    create_by       BIGINT       NULL     COMMENT '创建人 user_id',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by       BIGINT       NULL     COMMENT '最后修改人 user_id',
    update_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
    deleted         TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删，1 已删',
    PRIMARY KEY (id),
    UNIQUE KEY uk_bill_no (bill_no),
    KEY idx_borrow_id (borrow_id),
    KEY idx_asset_id (asset_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='归还单';

-- ------------------------------------------------------------
-- 10. 调拨单 asset_transfer：调拨模块单据，资产在部门之间转移归属
--     发出后资产变为调拨中，接收部门确认后恢复闲置并更新归属部门
--     单据编号 bill_no：前缀 DB，如 DB202609010001
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS asset_transfer (
                                              id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
                                              bill_no          VARCHAR(32)  NOT NULL COMMENT '单据编号，前缀 DB',
    asset_id         BIGINT       NOT NULL COMMENT '资产 id，关联 asset_info',
    from_dept_id     BIGINT       NOT NULL COMMENT '调出部门 dept_id',
    to_dept_id       BIGINT       NOT NULL COMMENT '调入部门 dept_id',
    apply_user_id    BIGINT       NOT NULL COMMENT '申请人 user_id',
    apply_time       DATETIME     NOT NULL COMMENT '申请时间',
    receive_user_id  BIGINT       NULL     COMMENT '接收确认人 user_id',
    receive_time     DATETIME     NULL     COMMENT '接收确认时间',
    reason           VARCHAR(255) NULL     COMMENT '调拨原因',
    status           TINYINT      NOT NULL DEFAULT 0 COMMENT '0 待发出，1 调拨中，2 已接收，3 已退回，4 已取消',
    create_by        BIGINT       NULL     COMMENT '创建人 user_id',
    create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by        BIGINT       NULL     COMMENT '最后修改人 user_id',
    update_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
    deleted          TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删，1 已删',
    PRIMARY KEY (id),
    UNIQUE KEY uk_bill_no (bill_no),
    KEY idx_asset_id (asset_id),
    KEY idx_from_dept_id (from_dept_id),
    KEY idx_to_dept_id (to_dept_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='调拨单';

-- ------------------------------------------------------------
-- 11. 维修单 asset_maintenance：维修模块单据，报修、送修、修复验收全过程
--     送修确认后资产变为维修中，验收合格后恢复闲置
--     单据编号 bill_no：前缀 WX，如 WX202610080001
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS asset_maintenance (
                                                 id              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
                                                 bill_no         VARCHAR(32)   NOT NULL COMMENT '单据编号，前缀 WX',
    asset_id        BIGINT        NOT NULL COMMENT '资产 id，关联 asset_info',
    report_user_id  BIGINT        NOT NULL COMMENT '报修人 user_id',
    report_time     DATETIME      NOT NULL COMMENT '报修时间',
    fault_desc      VARCHAR(500)  NOT NULL COMMENT '故障描述',
    repair_type     TINYINT       NOT NULL DEFAULT 1 COMMENT '维修方式：1 校内维修，2 外送维修',
    repair_company  VARCHAR(100)  NULL     COMMENT '外送维修单位',
    repair_cost     DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '维修费用（元）',
    finish_time     DATETIME      NULL     COMMENT '修复完成时间',
    accept_user_id  BIGINT        NULL     COMMENT '修复验收人 user_id',
    accept_result   TINYINT       NULL     COMMENT '验收结果：1 合格，2 不合格，3 无法修复',
    status          TINYINT       NOT NULL DEFAULT 0 COMMENT '0 待受理，1 维修中，2 已修复，3 无法修复，4 已取消',
    create_by       BIGINT        NULL     COMMENT '创建人 user_id',
    create_time     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by       BIGINT        NULL     COMMENT '最后修改人 user_id',
    update_time     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
    deleted         TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删，1 已删',
    PRIMARY KEY (id),
    UNIQUE KEY uk_bill_no (bill_no),
    KEY idx_asset_id (asset_id),
    KEY idx_report_user_id (report_user_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='维修单';

-- ------------------------------------------------------------
-- 12. 盘点单 asset_inventory：盘点模块主表，一次盘点任务一行
--     按部门或全校范围生成明细；盘点本身不改变资产状态，只记录差异
--     单据编号 bill_no：前缀 PD，如 PD202701100001
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS asset_inventory (
                                               id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
                                               bill_no       VARCHAR(32)  NOT NULL COMMENT '单据编号，前缀 PD',
    inventory_name VARCHAR(100) NOT NULL COMMENT '盘点名称，如 2027 年度盘点',
    dept_id       BIGINT       NULL     COMMENT '盘点部门，NULL 为全校',
    start_date    DATE         NOT NULL COMMENT '盘点开始日期',
    end_date      DATE         NULL     COMMENT '盘点结束日期',
    total_count   INT          NOT NULL DEFAULT 0 COMMENT '应盘数量',
    checked_count INT          NOT NULL DEFAULT 0 COMMENT '已盘数量',
    diff_count    INT          NOT NULL DEFAULT 0 COMMENT '差异数量',
    status        TINYINT      NOT NULL DEFAULT 0 COMMENT '0 未开始，1 盘点中，2 已完成，3 已取消',
    create_by     BIGINT       NULL     COMMENT '创建人 user_id',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by     BIGINT       NULL     COMMENT '最后修改人 user_id',
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
    deleted       TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删，1 已删',
    PRIMARY KEY (id),
    UNIQUE KEY uk_bill_no (bill_no),
    KEY idx_dept_id (dept_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='盘点单';

-- ------------------------------------------------------------
-- 13. 盘点明细表 asset_inventory_detail：盘点从表
--     一件应盘资产一行，扫码即标记已盘；账实不符记差异类型，处理结果回填 handle_result
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS asset_inventory_detail (
                                                      id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
                                                      inventory_id    BIGINT       NOT NULL COMMENT '盘点单 id，关联 asset_inventory',
                                                      asset_id        BIGINT       NOT NULL COMMENT '资产 id，关联 asset_info',
                                                      book_status     TINYINT      NOT NULL COMMENT '账面状态（生成明细时快照）',
                                                      book_location   VARCHAR(100) NULL     COMMENT '账面存放地点',
    check_result    TINYINT      NOT NULL DEFAULT 0 COMMENT '盘点结果：0 未盘，1 相符，2 盘亏，3 盘盈，4 位置不符，5 状态不符',
    actual_location VARCHAR(100) NULL     COMMENT '实际存放地点',
    check_user_id   BIGINT       NULL     COMMENT '盘点人 user_id',
    check_time      DATETIME     NULL     COMMENT '盘点时间',
    handle_result   VARCHAR(255) NULL     COMMENT '差异处理结果',
    create_by       BIGINT       NULL     COMMENT '创建人 user_id',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by       BIGINT       NULL     COMMENT '最后修改人 user_id',
    update_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
    deleted         TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删，1 已删',
    PRIMARY KEY (id),
    UNIQUE KEY uk_inventory_asset (inventory_id, asset_id),
    KEY idx_asset_id (asset_id),
    KEY idx_check_result (check_result)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='盘点明细表';

-- ------------------------------------------------------------
-- 14. 处置单 asset_disposal：处置模块单据，报废、报损、捐赠等退出方式
--     三级审批字段逐级记录；申请提交后资产变为待处置，三级全部通过后变为已处置
--     单据编号 bill_no：前缀 CZ，如 CZ202603150001
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS asset_disposal (
                                              id                     BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
                                              bill_no                VARCHAR(32)   NOT NULL COMMENT '单据编号，前缀 CZ',
    asset_id               BIGINT        NOT NULL COMMENT '资产 id，关联 asset_info',
    disposal_type          TINYINT       NOT NULL DEFAULT 1 COMMENT '处置方式：1 报废，2 报损，3 捐赠，4 出售',
    reason                 VARCHAR(500)  NOT NULL COMMENT '处置原因',
    apply_user_id          BIGINT        NOT NULL COMMENT '申请人 user_id',
    apply_time             DATETIME      NOT NULL COMMENT '申请时间',
    dept_approve_user_id   BIGINT        NULL     COMMENT '一级审批人（部门负责人）',
    dept_approve_time      DATETIME      NULL     COMMENT '一级审批时间',
    asset_approve_user_id  BIGINT        NULL     COMMENT '二级审批人（资产管理部门）',
    asset_approve_time     DATETIME      NULL     COMMENT '二级审批时间',
    school_approve_user_id BIGINT        NULL     COMMENT '三级审批人（校级）',
    school_approve_time    DATETIME      NULL     COMMENT '三级审批时间',
    residual_value         DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '残值收入（元）',
    status                 TINYINT       NOT NULL DEFAULT 0 COMMENT '0 待一级审批，1 待二级审批，2 待三级审批，3 已通过，4 已驳回，5 已取消',
    create_by              BIGINT        NULL     COMMENT '创建人 user_id',
    create_time            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by              BIGINT        NULL     COMMENT '最后修改人 user_id',
    update_time            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
    deleted                TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删，1 已删',
    PRIMARY KEY (id),
    UNIQUE KEY uk_bill_no (bill_no),
    KEY idx_asset_id (asset_id),
    KEY idx_apply_user_id (apply_user_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='处置单';

-- ------------------------------------------------------------
-- 15. 资产流水表 asset_flow_log：全系统流水账
--     资产状态每变化一次写一行，只增不改；资产档案页的流转时间线即按 asset_id 查本表
--     bill_type：INBOUND / BORROW / RETURN / TRANSFER / MAINTENANCE / INVENTORY / DISPOSAL
--     本表不设 deleted，不做逻辑删除；也不设 create_by 等审计字段
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS asset_flow_log (
                                              id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
                                              asset_id     BIGINT       NOT NULL COMMENT '资产 id，关联 asset_info',
                                              bill_type    VARCHAR(20)  NOT NULL COMMENT '单据类型：INBOUND / BORROW / RETURN / TRANSFER / MAINTENANCE / INVENTORY / DISPOSAL',
    bill_id      BIGINT       NOT NULL COMMENT '单据 id',
    bill_no      VARCHAR(32)  NOT NULL COMMENT '单据编号（冗余，便于展示）',
    from_status  TINYINT      NULL     COMMENT '变化前状态，首次登记为空',
    to_status    TINYINT      NOT NULL COMMENT '变化后状态',
    operator_id  BIGINT       NOT NULL COMMENT '操作人 user_id',
    operate_time DATETIME     NOT NULL COMMENT '操作时间',
    remark       VARCHAR(255) NULL     COMMENT '备注',
    PRIMARY KEY (id),
    KEY idx_asset_time (asset_id, operate_time),
    KEY idx_bill (bill_type, bill_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资产流水表';
