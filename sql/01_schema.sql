-- ============================================================================
-- 高校学生活动全流程管理系统 - MySQL 8.4 建表脚本
-- 字符集：utf8mb4 / 存储引擎：InnoDB / 时区约定：Asia/Shanghai
-- ============================================================================

CREATE DATABASE IF NOT EXISTS xdu_activity
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE xdu_activity;

-- 1. 管理员表
CREATE TABLE IF NOT EXISTS t_admin (
    id            BIGINT       NOT NULL,
    username      VARCHAR(50)  NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    display_name  VARCHAR(50)  NOT NULL,
    enabled       SMALLINT     NOT NULL DEFAULT 1,
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_admin_username (username),
    CONSTRAINT chk_admin_enabled CHECK (enabled IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='活动管理员表';

-- 2. 学院字典表
CREATE TABLE IF NOT EXISTS t_college (
    id         BIGINT       NOT NULL,
    name       VARCHAR(100) NOT NULL,
    enabled    SMALLINT     NOT NULL DEFAULT 1,
    sort_order INT          NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uq_college_name (name),
    CONSTRAINT chk_college_enabled CHECK (enabled IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学院字典表';

-- 3. 活动表
CREATE TABLE IF NOT EXISTS t_activity (
    id                    BIGINT        NOT NULL,
    created_by            BIGINT        NOT NULL,
    name                  VARCHAR(100)  NOT NULL,
    type                  VARCHAR(20)   NOT NULL,
    intro                 LONGTEXT      NOT NULL,
    start_time            DATETIME      NOT NULL,
    end_time              DATETIME      NOT NULL,
    location              VARCHAR(200)  NOT NULL,
    registration_start    DATETIME      NOT NULL,
    registration_deadline DATETIME      NOT NULL,
    capacity              INT           NOT NULL,
    live_url              VARCHAR(1000) NULL,
    published_at          DATETIME      NULL,
    poster_version        INT           NOT NULL DEFAULT 0,
    is_deleted            SMALLINT      NOT NULL DEFAULT 0,
    version               INT           NOT NULL DEFAULT 0,
    created_at            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_activity_created_by (created_by),
    KEY idx_activity_type_start_id (type, start_time, id),
    CONSTRAINT fk_activity_created_by FOREIGN KEY (created_by) REFERENCES t_admin (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_activity_type CHECK (type IN ('LECTURE', 'CAREER', 'RECRUIT', 'OTHER')),
    CONSTRAINT chk_activity_capacity CHECK (capacity > 0),
    CONSTRAINT chk_activity_poster_version CHECK (poster_version >= 0),
    CONSTRAINT chk_activity_is_deleted CHECK (is_deleted IN (0, 1)),
    CONSTRAINT chk_activity_version CHECK (version >= 0),
    CONSTRAINT chk_activity_time_order CHECK (
        registration_start < registration_deadline
        AND registration_deadline <= start_time
        AND start_time < end_time
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='活动主表';

-- 4. 活动附件表
CREATE TABLE IF NOT EXISTS t_attachment (
    id            BIGINT       NOT NULL,
    activity_id   BIGINT       NOT NULL,
    original_name VARCHAR(255) NOT NULL,
    storage_key   VARCHAR(255) NOT NULL,
    mime_type     VARCHAR(100) NOT NULL,
    file_size     BIGINT       NOT NULL,
    uploaded_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_attachment_storage_key (storage_key),
    KEY idx_attachment_activity_id (activity_id),
    CONSTRAINT fk_attachment_activity FOREIGN KEY (activity_id) REFERENCES t_activity (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_attachment_file_size CHECK (file_size > 0 AND file_size <= 10485760)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='活动附件元数据表';

-- 5. 宣传页版本表
CREATE TABLE IF NOT EXISTS t_poster (
    id           BIGINT      NOT NULL,
    activity_id  BIGINT      NOT NULL,
    version_no   INT         NOT NULL,
    public_code  VARCHAR(64) NOT NULL,
    valid_from   DATETIME    NOT NULL,
    valid_until  DATETIME    NOT NULL,
    is_revoked   SMALLINT    NOT NULL DEFAULT 0,
    generated_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_poster_public_code (public_code),
    UNIQUE KEY uq_poster_activity_version (activity_id, version_no),
    CONSTRAINT fk_poster_activity FOREIGN KEY (activity_id) REFERENCES t_activity (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_poster_version_no CHECK (version_no > 0),
    CONSTRAINT chk_poster_is_revoked CHECK (is_revoked IN (0, 1)),
    CONSTRAINT chk_poster_valid_range CHECK (valid_from < valid_until)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='活动宣传页版本表';

-- 6. 报名记录表
CREATE TABLE IF NOT EXISTS t_registration (
    id            BIGINT      NOT NULL,
    activity_id   BIGINT      NOT NULL,
    name          VARCHAR(50) NOT NULL,
    phone         VARCHAR(11) NOT NULL,
    college_id    BIGINT      NOT NULL,
    registered_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_registration_activity_phone (activity_id, phone),
    KEY idx_registration_college_id (college_id),
    CONSTRAINT fk_registration_activity FOREIGN KEY (activity_id) REFERENCES t_activity (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_registration_college FOREIGN KEY (college_id) REFERENCES t_college (id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='参与人报名记录表';

-- 7. 签到策略表
CREATE TABLE IF NOT EXISTS t_checkin_policy (
    activity_id     BIGINT        NOT NULL,
    mode            VARCHAR(20)   NOT NULL,
    open_time       DATETIME      NOT NULL,
    close_time      DATETIME      NOT NULL,
    center_lat      DECIMAL(10,7) NULL,
    center_lng      DECIMAL(10,7) NULL,
    radius_m        INT           NULL,
    max_accuracy_m  INT           NULL,
    refresh_seconds INT           NOT NULL DEFAULT 30,
    updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (activity_id),
    CONSTRAINT fk_checkin_policy_activity FOREIGN KEY (activity_id) REFERENCES t_activity (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_checkin_policy_mode CHECK (mode IN ('BASIC', 'DYNAMIC', 'GEO', 'BOTH')),
    CONSTRAINT chk_checkin_policy_time CHECK (open_time < close_time),
    CONSTRAINT chk_checkin_policy_lat CHECK (center_lat IS NULL OR (center_lat >= -90 AND center_lat <= 90)),
    CONSTRAINT chk_checkin_policy_lng CHECK (center_lng IS NULL OR (center_lng >= -180 AND center_lng <= 180)),
    CONSTRAINT chk_checkin_policy_radius CHECK (radius_m IS NULL OR radius_m > 0),
    CONSTRAINT chk_checkin_policy_accuracy CHECK (max_accuracy_m IS NULL OR max_accuracy_m > 0),
    CONSTRAINT chk_checkin_policy_refresh CHECK (refresh_seconds = 30),
    CONSTRAINT chk_checkin_policy_geo_required CHECK (
        mode IN ('BASIC', 'DYNAMIC')
        OR (center_lat IS NOT NULL AND center_lng IS NOT NULL AND radius_m IS NOT NULL AND max_accuracy_m IS NOT NULL)
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='活动签到防作弊策略表';

-- 8. 动态令牌表
CREATE TABLE IF NOT EXISTS t_checkin_token (
    id          BIGINT      NOT NULL,
    activity_id BIGINT      NOT NULL,
    token_hash  VARCHAR(64) NOT NULL,
    issued_at   DATETIME    NOT NULL,
    expires_at  DATETIME    NOT NULL,
    is_revoked  SMALLINT    NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uq_checkin_token_hash (token_hash),
    KEY idx_checkin_token_activity_expires (activity_id, expires_at),
    CONSTRAINT fk_checkin_token_policy FOREIGN KEY (activity_id) REFERENCES t_checkin_policy (activity_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_checkin_token_time CHECK (issued_at < expires_at),
    CONSTRAINT chk_checkin_token_revoked CHECK (is_revoked IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='30秒动态签到令牌表';

-- 9. 签到记录表
CREATE TABLE IF NOT EXISTS t_checkin (
    id              BIGINT        NOT NULL,
    registration_id BIGINT        NOT NULL,
    token_id        BIGINT        NULL,
    method          VARCHAR(20)   NOT NULL,
    checked_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    latitude        DECIMAL(10,7) NULL,
    longitude       DECIMAL(10,7) NULL,
    accuracy_m      DECIMAL(10,2) NULL,
    distance_m      DECIMAL(10,2) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_checkin_registration (registration_id),
    KEY idx_checkin_token_id (token_id),
    CONSTRAINT fk_checkin_registration FOREIGN KEY (registration_id) REFERENCES t_registration (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_checkin_token FOREIGN KEY (token_id) REFERENCES t_checkin_token (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_checkin_method CHECK (method IN ('BASIC', 'DYNAMIC', 'GEO', 'BOTH')),
    CONSTRAINT chk_checkin_lat CHECK (latitude IS NULL OR (latitude >= -90 AND latitude <= 90)),
    CONSTRAINT chk_checkin_lng CHECK (longitude IS NULL OR (longitude >= -180 AND longitude <= 180)),
    CONSTRAINT chk_checkin_accuracy CHECK (accuracy_m IS NULL OR accuracy_m >= 0),
    CONSTRAINT chk_checkin_distance CHECK (distance_m IS NULL OR distance_m >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='现场签到记录表';
