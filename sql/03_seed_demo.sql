-- ============================================================================
-- 演示活动种子数据（独立于基础数据，供本地开发联调与讲台演示使用）
-- 请先执行 01_schema.sql 与 02_seed_base.sql
-- ============================================================================

USE xdu_activity;

-- 1. 正在报名（已发布 + 直播链接 + 动态码加定位策略）
INSERT IGNORE INTO t_activity (
    id, created_by, name, type, intro,
    start_time, end_time, location,
    registration_start, registration_deadline,
    capacity, live_url, published_at, poster_version, is_deleted, version
) VALUES (
    20260401001, 1001,
    '2026年西电春季名企软件工程宣讲会', 'RECRUIT',
    '围绕云原生后端架构、高并发事务设计与 2026 年春季实习校招岗位开展深度分享与现场互动答疑。',
    DATE_ADD(NOW(), INTERVAL 7 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 7 DAY), INTERVAL 3 HOUR),
    '西安电子科技大学南校区大学生活动中心报告厅',
    DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_ADD(NOW(), INTERVAL 6 DAY),
    200, 'https://live.xdu.edu.cn/room/2026-se-01',
    DATE_SUB(NOW(), INTERVAL 2 DAY), 1, 0, 0
);

INSERT IGNORE INTO t_poster (
    id, activity_id, version_no, public_code, valid_from, valid_until, is_revoked
) VALUES (
    900001, 20260401001, 1, 'demo_recruit_2026_v1',
    DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_ADD(NOW(), INTERVAL 6 DAY), 0
);

-- 默认签到策略（南校区参考坐标 WGS84，现场演示时可在管理端随时调整为教室坐标）
INSERT IGNORE INTO t_checkin_policy (
    activity_id, mode, open_time, close_time,
    center_lat, center_lng, radius_m, max_accuracy_m, refresh_seconds
) VALUES (
    20260401001, 'BOTH',
    DATE_ADD(NOW(), INTERVAL 7 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 7 DAY), INTERVAL 2 HOUR),
    34.1235800, 108.8312400, 150, 80, 30
);

-- 2. 未发布活动
INSERT IGNORE INTO t_activity (
    id, created_by, name, type, intro,
    start_time, end_time, location,
    registration_start, registration_deadline,
    capacity, live_url, published_at, poster_version, is_deleted, version
) VALUES (
    20260401002, 1001,
    '计算机学院2026届考研与就业指导会', 'CAREER',
    '邀请往届优秀学长学姐与指导教师分享升学规划、简历优化与面试实战经验。',
    DATE_ADD(NOW(), INTERVAL 14 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 14 DAY), INTERVAL 2 HOUR),
    '南校区 B 楼 305 会议室',
    DATE_ADD(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 12 DAY),
    120, NULL,
    NULL, 0, 0, 0
);

-- 3. 正在进行中的活动（便于现场直接演示“扫码签到”）
INSERT IGNORE INTO t_activity (
    id, created_by, name, type, intro,
    start_time, end_time, location,
    registration_start, registration_deadline,
    capacity, live_url, published_at, poster_version, is_deleted, version
) VALUES (
    20260401003, 1001,
    '大模型时代软件架构演进专题学术讲座', 'LECTURE',
    '聚焦大模型辅助软件工程、高可用数据库并发事务设计及工程质量保障实践。',
    DATE_SUB(NOW(), INTERVAL 1 HOUR), DATE_ADD(NOW(), INTERVAL 4 HOUR),
    '北校区阶梯教室 J-201',
    DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 1 HOUR),
    150, 'https://live.xdu.edu.cn/room/2026-ai-lecture',
    DATE_SUB(NOW(), INTERVAL 5 DAY), 1, 0, 0
);

INSERT IGNORE INTO t_checkin_policy (
    activity_id, mode, open_time, close_time,
    center_lat, center_lng, radius_m, max_accuracy_m, refresh_seconds
) VALUES (
    20260401003, 'DYNAMIC',
    DATE_SUB(NOW(), INTERVAL 1 HOUR), DATE_ADD(NOW(), INTERVAL 4 HOUR),
    NULL, NULL, NULL, NULL, 30
);

-- 4. 已结束活动
INSERT IGNORE INTO t_activity (
    id, created_by, name, type, intro,
    start_time, end_time, location,
    registration_start, registration_deadline,
    capacity, live_url, published_at, poster_version, is_deleted, version
) VALUES (
    20260401004, 1001,
    '春季校园双选会简历优化工作坊', 'CAREER',
    '面向毕业年级与低年级实习同学提供一对一简历诊断与投递策略辅导。',
    DATE_SUB(NOW(), INTERVAL 10 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 10 DAY), INTERVAL 3 HOUR),
    '北校区科技楼报告厅',
    DATE_SUB(NOW(), INTERVAL 20 DAY), DATE_SUB(NOW(), INTERVAL 11 DAY),
    180, NULL,
    DATE_SUB(NOW(), INTERVAL 20 DAY), 1, 0, 0
);

-- 演示报名记录（用于直接演示“已报名签到”与“重复报名拦截”）
INSERT IGNORE INTO t_registration (id, activity_id, name, phone, college_id)
VALUES
  (800001, 20260401001, '李明轩', '13812345678', 3),
  (800002, 20260401001, '王思远', '13987654321', 17),
  (800003, 20260401003, '李明轩', '13812345678', 3);
