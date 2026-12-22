SET NAMES utf8mb4;
-- ============================================================
-- 高校固定资产信息管理系统 - 初始化数据（按设计包版）
-- 执行顺序：先跑 schema.sql 建表，再跑这个文件插数据
-- 用法：mysql -u root -p university_assets < init-data.sql
--       或在 DBeaver 里新建查询，粘贴全文执行
--
-- 账号说明（密码统一是 123456，演示和写论文截图用）：
--   admin     系统管理员   资产管理处
--   wangzc    王资产       资产管理处（资产管理员）
--   zhangsan  张三         信息工程学院（普通用户）
--   其余老师账号见下表，密码同样是 123456
-- 密码存的是 BCrypt 哈希，不是明文，不要直接在数据库里改成 123456，
-- 那样登不上去。正式使用前先在系统里把密码改掉。
-- 角色按设计包是四个：ADMIN / ASSET_ADMIN / USER / APPROVER。
-- ============================================================

USE university_assets;

-- ------------------------------------------------------------
-- 角色：四个内置角色，编码固定不变
-- ------------------------------------------------------------
INSERT INTO sys_role (id, role_code, role_name, remark) VALUES
                                                            (1, 'ADMIN',       '系统管理员', '全部权限，包括用户和角色管理'),
                                                            (2, 'ASSET_ADMIN', '资产管理员', '资产档案、入库、借用审批、调拨、维修、盘点、处置'),
                                                            (3, 'USER',        '普通用户',   '只能看资产、提交借用/报修/处置申请、参与盘点'),
                                                            (4, 'APPROVER',    '审批人',     '处置三级审批：部门负责人、资产管理部门、校级审批')
    ON DUPLICATE KEY UPDATE role_name = VALUES(role_name);

-- ------------------------------------------------------------
-- 部门：5 个示例部门
-- ------------------------------------------------------------
INSERT INTO sys_dept (id, dept_code, dept_name, parent_id, leader_user_id, sort_no, status) VALUES
                                                                                                (1, 'ZCGLC',  '资产管理处', 0, 2, 1, 1),
                                                                                                (2, 'XXGCXY', '信息工程学院', 0, NULL, 2, 1),
                                                                                                (3, 'TSG',    '图书馆',     0, NULL, 3, 1),
                                                                                                (4, 'SYZX',   '实验中心',   0, NULL, 4, 1),
                                                                                                (5, 'WLZX',   '网络中心',   0, NULL, 5, 1)
    ON DUPLICATE KEY UPDATE dept_name = VALUES(dept_name);

-- ------------------------------------------------------------
-- 用户：12 个示例账号，密码统一是 123456（BCrypt 哈希）
-- ------------------------------------------------------------
INSERT INTO sys_user (id, username, password, real_name, dept_id, phone, email, status) VALUES
                                                                                            (1,  'admin',          '$2b$10$p9subzF0uPrzWjIQGdKMxOpsnbY.p4o4XlPqgvKMG7aig06DDYXXC', '系统管理员', 1, '13800000001', NULL, 1),
                                                                                            (2,  'wangzc',         '$2b$10$p9subzF0uPrzWjIQGdKMxOpsnbY.p4o4XlPqgvKMG7aig06DDYXXC', '王资产',     1, '13800000002', NULL, 1),
                                                                                            (3,  'zhangsan',       '$2b$10$p9subzF0uPrzWjIQGdKMxOpsnbY.p4o4XlPqgvKMG7aig06DDYXXC', '张三',       2, '13800000003', NULL, 1),
                                                                                            (4,  'lilaoshi',       '$2b$10$p9subzF0uPrzWjIQGdKMxOpsnbY.p4o4XlPqgvKMG7aig06DDYXXC', '李老师',     2, '13800000004', NULL, 1),
                                                                                            (5,  'wangshiyanyuan', '$2b$10$p9subzF0uPrzWjIQGdKMxOpsnbY.p4o4XlPqgvKMG7aig06DDYXXC', '王实验员',   4, '13800000005', NULL, 1),
                                                                                            (6,  'zhanglaoshi',    '$2b$10$p9subzF0uPrzWjIQGdKMxOpsnbY.p4o4XlPqgvKMG7aig06DDYXXC', '张老师',     2, '13800000006', NULL, 1),
                                                                                            (7,  'liulaoshi',      '$2b$10$p9subzF0uPrzWjIQGdKMxOpsnbY.p4o4XlPqgvKMG7aig06DDYXXC', '刘老师',     2, '13800000007', NULL, 1),
                                                                                            (8,  'chenguan',       '$2b$10$p9subzF0uPrzWjIQGdKMxOpsnbY.p4o4XlPqgvKMG7aig06DDYXXC', '陈网管',     5, '13800000008', NULL, 1),
                                                                                            (9,  'zhaoshiyanyuan', '$2b$10$p9subzF0uPrzWjIQGdKMxOpsnbY.p4o4XlPqgvKMG7aig06DDYXXC', '赵实验员',   4, '13800000009', NULL, 1),
                                                                                            (10, 'sunyuanguan',    '$2b$10$p9subzF0uPrzWjIQGdKMxOpsnbY.p4o4XlPqgvKMG7aig06DDYXXC', '孙馆员',     3, '13800000010', NULL, 1),
                                                                                            (11, 'zhoulaoshi',     '$2b$10$p9subzF0uPrzWjIQGdKMxOpsnbY.p4o4XlPqgvKMG7aig06DDYXXC', '周老师',     2, '13800000011', NULL, 1),
                                                                                            (12, 'wushiyanyuan',   '$2b$10$p9subzF0uPrzWjIQGdKMxOpsnbY.p4o4XlPqgvKMG7aig06DDYXXC', '吴实验员',   4, '13800000012', NULL, 1)
    ON DUPLICATE KEY UPDATE real_name = VALUES(real_name);

-- ------------------------------------------------------------
-- 用户角色：admin 是系统管理员，王资产是资产管理员，其余是普通用户
-- 审批人角色先空着，等处置三级审批演示时再在系统里给对应的人加上
-- ------------------------------------------------------------
INSERT INTO sys_user_role (id, user_id, role_id) VALUES
                                                     (1, 1, 1),
                                                     (2, 2, 2),
                                                     (3, 3, 3),
                                                     (4, 4, 3),
                                                     (5, 5, 3),
                                                     (6, 6, 3),
                                                     (7, 7, 3),
                                                     (8, 8, 3),
                                                     (9, 9, 3),
                                                     (10, 10, 3),
                                                     (11, 11, 3),
                                                     (12, 12, 3)
    ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

-- ------------------------------------------------------------
-- 资产分类：6 类，折旧年限按常规填
-- ------------------------------------------------------------
INSERT INTO asset_category (id, category_code, category_name, parent_id, depreciation_years, sort_no, status) VALUES
                                                                                                                  (1, 'JSJSB', '计算机设备', 0, 6,  1, 1),
                                                                                                                  (2, 'SYQY',  '实验仪器',   0, 10, 2, 1),
                                                                                                                  (3, 'BGJJ',  '办公家具',   0, 15, 3, 1),
                                                                                                                  (4, 'WLSB',  '网络设备',   0, 5,  4, 1),
                                                                                                                  (5, 'JXSB',  '教学设备',   0, 8,  5, 1),
                                                                                                                  (6, 'DYSB',  '打印设备',   0, 6,  6, 1)
    ON DUPLICATE KEY UPDATE category_name = VALUES(category_name);

-- ------------------------------------------------------------
-- 资产：20 条模拟资产，编号 ZC20260001 起
-- 7 种状态都要有例子，方便截图写论文：
--   0 待入库：ZC20260001、ZC20260002
--   1 闲置：ZC20260003、ZC20260004、ZC20260005
--   2 在用：ZC20260006 ~ ZC20260010
--   3 调拨中：ZC20260011、ZC20260012
--   4 维修中：ZC20260013、ZC20260014、ZC20260015
--   5 待处置：ZC20260016、ZC20260017
--   6 已处置：ZC20260018、ZC20260019、ZC20260020
-- ------------------------------------------------------------
INSERT INTO asset_info (id, asset_code, asset_name, category_id, spec_model, unit, original_value, purchase_date, storage_location, dept_id, current_dept_id, current_user_id, status, remark) VALUES
-- 待入库
(1,  'ZC20260001', '联想台式电脑', 1, 'ThinkCentre M720e',    '台', 4599.00,  '2026-11-20', '资产管理处仓库',             1, NULL, NULL, 0, '新到货，待确认入库'),
(2,  'ZC20260002', '爱普生投影仪', 5, 'EB-982W',               '台', 3899.00,  '2026-11-22', '资产管理处仓库',             1, NULL, NULL, 0, '新到货，待确认入库'),
-- 闲置
(3,  'ZC20260003', '戴尔台式电脑', 1, 'OptiPlex 3090',         '台', 5299.00,  '2024-03-15', '信息工程学院 3 号楼 302 室', 2, NULL, NULL, 1, '实验室淘汰下来，暂存待领用'),
(4,  'ZC20260004', '惠普打印机',   6, 'LaserJet Pro M404n',    '台', 1899.00,  '2023-09-01', '图书馆 2 楼文印室',           3, NULL, NULL, 1, '备用打印机'),
(5,  'ZC20260005', '办公桌',       3, '1200×600mm',            '张', 680.00,   '2022-06-10', '行政楼 4 楼仓库',             1, NULL, NULL, 1, '新购办公桌，未分配'),
-- 在用
(6,  'ZC20260006', '联想笔记本电脑', 1, 'ThinkBook 14',         '台', 5999.00,  '2025-02-18', '信息工程学院 3 号楼 305 室', 2, 2, 4, 2, NULL),
(7,  'ZC20260007', '示波器',         2, 'DSO-X 2002A',          '台', 12800.00, '2023-05-20', '实验中心 201 室',             4, 4, 5, 2, '电子技术实验课用'),
(8,  'ZC20260008', '索尼投影仪',     5, 'VPL-EX570',            '台', 5999.00,  '2024-08-25', '教学楼 2 号楼 101 教室',      2, 2, 6, 2, NULL),
(9,  'ZC20260009', '办公椅',         3, '人体工学椅',           '把', 899.00,   '2023-11-12', '行政楼 3 楼 301 办公室',       2, 2, 7, 2, NULL),
(10, 'ZC20260010', '华为交换机',     4, 'S5735-L24P4S-A1',      '台', 6800.00,  '2024-01-08', '网络中心机房',               5, 5, 8, 2, '核心交换机'),
-- 调拨中
(11, 'ZC20260011', '显微镜',         2, 'CX23',                 '台', 4200.00,  '2022-09-15', '实验中心 105 室',             4, 4, 9, 3, '正从实验中心调往医学院'),
(12, 'ZC20260012', '佳能复印机',     6, 'imageRUNNER 2625i',    '台', 15800.00, '2023-04-06', '图书馆 1 楼大厅',             3, 3, 10, 3, '正从图书馆调往行政楼'),
-- 维修中
(13, 'ZC20260013', '戴尔服务器',     1, 'PowerEdge R750',       '台', 35600.00, '2021-10-11', '网络中心机房',               5, 5, 8, 4, '硬盘故障，送修中'),
(14, 'ZC20260014', '电子白板',       5, 'CVTOUCH 86 寸',        '台', 12999.00, '2024-06-30', '教学楼 1 号楼 203 教室',      2, 2, 11, 4, '触摸失灵，报修中'),
(15, 'ZC20260015', '离心机',         2, 'TG16-WS',              '台', 9600.00,  '2022-12-02', '实验中心 308 室',             4, 4, 12, 4, '转速异常，维修中'),
-- 待处置
(16, 'ZC20260016', '旧台式电脑',     1, '联想启天 M430',        '台', 3200.00,  '2016-03-08', '信息工程学院 3 号楼地下仓库', 2, 2, 4, 5, '使用超 8 年，申请报废'),
(17, 'ZC20260017', '旧文件柜',       3, '五节文件柜',           '个', 450.00,   '2015-07-19', '行政楼 2 楼仓库',             1, 1, 2, 5, '柜门损坏，申请报废'),
-- 已处置
(18, 'ZC20260018', '旧投影仪',       5, '明基 MX525',           '台', 2899.00,  '2015-09-01', '已核销',                     2, NULL, NULL, 6, '2026 年 3 月报废核销'),
(19, 'ZC20260019', '旧打印机',       6, '惠普 LaserJet 1020',   '台', 1200.00,  '2014-11-23', '已核销',                     3, NULL, NULL, 6, '2025 年 12 月报废核销'),
(20, 'ZC20260020', '旧实验台',       2, '钢木实验台 2400mm',    '张', 5200.00,  '2013-05-17', '已核销',                     4, NULL, NULL, 6, '2026 年 1 月报废核销')
    ON DUPLICATE KEY UPDATE asset_name = VALUES(asset_name);

-- ------------------------------------------------------------
-- 入库单示例：对应两条“待入库”资产，验收通过后它们会变成“闲置”
-- 单据编号按设计包格式：前缀 + 日期 + 四位流水
-- ------------------------------------------------------------
INSERT INTO asset_inbound (id, bill_no, asset_id, source_type, invoice_no, accept_user_id, accept_time, status, remark) VALUES
                                                                                                                            (1, 'RK202611200001', 1, 1, 'INV2026112001', 2, NULL, 0, '2026 年 11 月采购到货'),
                                                                                                                            (2, 'RK202611220001', 2, 1, 'INV2026112201', 2, NULL, 0, '2026 年 11 月采购到货')
    ON DUPLICATE KEY UPDATE bill_no = VALUES(bill_no);

-- ------------------------------------------------------------
-- 借用单示例：张三借走了联想笔记本电脑 ZC20260006，借用中
-- ------------------------------------------------------------
INSERT INTO asset_borrow (id, bill_no, asset_id, borrow_user_id, borrow_dept_id, borrow_time, expected_return_date, actual_return_time, purpose, confirm_user_id, status) VALUES
    (1, 'JY202602180001', 6, 3, 2, '2026-02-18 09:00:00', '2026-08-18', NULL, '备课和线上教学使用', 2, 1)
    ON DUPLICATE KEY UPDATE bill_no = VALUES(bill_no);

-- ------------------------------------------------------------
-- 流水示例：资产档案页的流转时间线就是查这张表
--   ZC20260001 登记：首次登记，变化前状态为空 → 待入库
--   ZC20260006 借出：闲置 → 在用
-- ------------------------------------------------------------
INSERT INTO asset_flow_log (id, asset_id, bill_type, bill_id, bill_no, from_status, to_status, operator_id, operate_time, remark) VALUES
                                                                                                                                      (1, 1, 'INBOUND', 1, 'RK202611200001', NULL, 0, 2, '2026-11-20 10:00:00', '登记：新建资产，待入库'),
                                                                                                                                      (2, 6, 'BORROW',  1, 'JY202602180001', 1,    2, 2, '2026-02-18 09:00:00', '借出确认：闲置 → 在用');
-- 注意：流水表只增不改，没有唯一键，这段不要重复执行，否则会多出重复流水。
