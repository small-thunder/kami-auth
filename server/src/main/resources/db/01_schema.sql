-- ============================================================
-- Kami-Auth · 卡密授权系统 数据库 schema
-- 字符集 utf8mb4 / 引擎 InnoDB / 时区 +08:00
-- 字段命名：下划线；时间字段统一 created_at / updated_at
-- ============================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- 1. 管理员账号
-- ----------------------------
DROP TABLE IF EXISTS `admin_user`;
CREATE TABLE `admin_user` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `username`      VARCHAR(64)  NOT NULL                    COMMENT '登录名',
  `password`      VARCHAR(128) NOT NULL                    COMMENT 'BCrypt 密码',
  `nickname`      VARCHAR(64)  DEFAULT NULL                COMMENT '昵称',
  `role`          VARCHAR(32)  NOT NULL DEFAULT 'admin'    COMMENT 'super / admin / viewer',
  `status`        TINYINT      NOT NULL DEFAULT 1          COMMENT '0=禁用 1=启用',
  `last_login_at` DATETIME     DEFAULT NULL                COMMENT '上次登录时间',
  `last_login_ip` VARCHAR(64)  DEFAULT NULL                COMMENT '上次登录 IP',
  `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后台管理员';

-- ----------------------------
-- 2. 软件产品（多软件隔离，每个产品独立密钥）
-- ----------------------------
DROP TABLE IF EXISTS `product`;
CREATE TABLE `product` (
  `id`                    BIGINT       NOT NULL AUTO_INCREMENT,
  `product_key`           VARCHAR(64)  NOT NULL                       COMMENT '产品唯一 key，SDK 用',
  `name`                  VARCHAR(128) NOT NULL                       COMMENT '产品名',
  `description`           VARCHAR(512) DEFAULT NULL,
  `version`               VARCHAR(32)  DEFAULT NULL                   COMMENT '当前版本',
  `min_sdk_version`       VARCHAR(32)  DEFAULT NULL                   COMMENT '最低支持 SDK 版本',
  `rsa_pub_key`           TEXT         NOT NULL                       COMMENT '服务器 RSA 公钥（PEM，下发到客户端）',
  `rsa_priv_key`          TEXT         NOT NULL                       COMMENT '服务器 RSA 私钥（PEM，AES 加密后存储）',
  `hmac_secret`           VARCHAR(128) NOT NULL                       COMMENT 'HMAC 签名密钥（AES 加密后存储）',
  `max_device_per_card`   INT          NOT NULL DEFAULT 1             COMMENT '每张卡可绑定的最大设备数',
  `heartbeat_interval`    INT          NOT NULL DEFAULT 60            COMMENT '心跳间隔（秒）',
  `offline_timeout`       INT          NOT NULL DEFAULT 300           COMMENT '心跳超时（秒），超过判定离线',
  `auto_unbind_timeout`   INT          NOT NULL DEFAULT 0             COMMENT '自动解绑时长（秒），0=不自动解绑',
  `status`                TINYINT      NOT NULL DEFAULT 1             COMMENT '0=禁用 1=启用',
  `remark`                VARCHAR(512) DEFAULT NULL,
  `created_by`            BIGINT       DEFAULT NULL,
  `created_at`            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_product_key` (`product_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='软件产品';

-- ----------------------------
-- 3. 卡密
-- ----------------------------
DROP TABLE IF EXISTS `card_key`;
CREATE TABLE `card_key` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `product_id`    BIGINT       NOT NULL                       COMMENT '所属产品',
  `card_no`       VARCHAR(64)  NOT NULL                       COMMENT '卡密（明文展示用，可重置）',
  `card_hash`     VARCHAR(64)  NOT NULL                       COMMENT 'SHA256(card_no)，索引/校验用',
  `card_type`     TINYINT      NOT NULL DEFAULT 1             COMMENT '1=时长卡 2=次数卡 3=不限',
  `duration`      INT          NOT NULL DEFAULT 0             COMMENT '时长（秒），时长卡用',
  `total_count`   INT          NOT NULL DEFAULT 0             COMMENT '总次数，次数卡用',
  `used_count`    INT          NOT NULL DEFAULT 0             COMMENT '已用次数',
  `status`        TINYINT      NOT NULL DEFAULT 0             COMMENT '0=未激活 1=已激活 2=已禁用 3=已过期 4=已耗尽',
  `activated_at`  DATETIME     DEFAULT NULL                   COMMENT '首次激活时间',
  `expire_at`     DATETIME     DEFAULT NULL                   COMMENT '到期时间（时长卡激活后计算）',
  `batch_no`      VARCHAR(64)  DEFAULT NULL                   COMMENT '批次号',
  `remark`        VARCHAR(512) DEFAULT NULL,
  `created_by`    BIGINT       DEFAULT NULL,
  `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_card_hash` (`card_hash`),
  KEY `idx_product_status` (`product_id`, `status`),
  KEY `idx_batch` (`batch_no`),
  KEY `idx_expire` (`expire_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='卡密';

-- ----------------------------
-- 4. 设备
-- ----------------------------
DROP TABLE IF EXISTS `device`;
CREATE TABLE `device` (
  `id`                    BIGINT       NOT NULL AUTO_INCREMENT,
  `product_id`            BIGINT       NOT NULL,
  `card_id`               BIGINT       NOT NULL,
  `device_fingerprint`    VARCHAR(128) NOT NULL                COMMENT '设备指纹 SHA256',
  `device_name`           VARCHAR(128) DEFAULT NULL            COMMENT '设备名（用户可改）',
  `device_info`           JSON         DEFAULT NULL            COMMENT 'OS/CPU/MAC/磁盘等',
  `session_key_enc`       VARCHAR(512) DEFAULT NULL            COMMENT '当前会话 AES key（用产品 RSA 加密存储）',
  `session_token_hash`    VARCHAR(64)  DEFAULT NULL            COMMENT 'token hash（仅作校验，不存原 token）',
  `last_ip`               VARCHAR(64)  DEFAULT NULL,
  `last_ip_region`        VARCHAR(128) DEFAULT NULL            COMMENT '上次心跳归属地',
  `bind_at`               DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `last_heartbeat_at`     DATETIME     DEFAULT NULL,
  `online_status`         TINYINT      NOT NULL DEFAULT 0      COMMENT '0=离线 1=在线',
  `status`                TINYINT      NOT NULL DEFAULT 1      COMMENT '0=已解绑 1=正常 2=已封禁',
  `unbind_at`             DATETIME     DEFAULT NULL,
  `unbind_reason`         VARCHAR(256) DEFAULT NULL,
  `created_at`            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_card_fingerprint` (`card_id`, `device_fingerprint`),
  KEY `idx_product_status` (`product_id`, `status`),
  KEY `idx_fingerprint` (`device_fingerprint`),
  KEY `idx_last_heartbeat` (`last_heartbeat_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备';

-- ----------------------------
-- 5. 心跳/客户端操作日志
-- ----------------------------
DROP TABLE IF EXISTS `heartbeat_log`;
CREATE TABLE `heartbeat_log` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `product_id`    BIGINT       NOT NULL,
  `card_id`       BIGINT       DEFAULT NULL,
  `device_id`     BIGINT       DEFAULT NULL,
  `fingerprint`   VARCHAR(128) DEFAULT NULL,
  `ip`            VARCHAR(64)  DEFAULT NULL,
  `action`        VARCHAR(32)  NOT NULL              COMMENT 'activate / heartbeat / verify / unbind / reject',
  `result`        TINYINT      NOT NULL DEFAULT 0    COMMENT '0=失败 1=成功',
  `code`          VARCHAR(32)  DEFAULT NULL          COMMENT '业务码',
  `message`       VARCHAR(512) DEFAULT NULL,
  `latency_ms`    INT          DEFAULT NULL,
  `payload`       JSON         DEFAULT NULL,
  `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_product_action_time` (`product_id`, `action`, `created_at`),
  KEY `idx_card_time` (`card_id`, `created_at`),
  KEY `idx_device_time` (`device_id`, `created_at`),
  KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户端请求日志';

-- ----------------------------
-- 6. 管理员操作审计日志
-- ----------------------------
DROP TABLE IF EXISTS `admin_log`;
CREATE TABLE `admin_log` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `admin_id`      BIGINT       DEFAULT NULL,
  `admin_name`    VARCHAR(64)  DEFAULT NULL,
  `action`        VARCHAR(64)  NOT NULL,
  `target_type`   VARCHAR(32)  DEFAULT NULL          COMMENT 'card / device / product / admin',
  `target_id`     VARCHAR(64)  DEFAULT NULL,
  `ip`            VARCHAR(64)  DEFAULT NULL,
  `user_agent`    VARCHAR(512) DEFAULT NULL,
  `request_data`  JSON         DEFAULT NULL,
  `result`        TINYINT      DEFAULT 1,
  `error`         VARCHAR(512) DEFAULT NULL,
  `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_admin_time` (`admin_id`, `created_at`),
  KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后台操作审计';

-- ----------------------------
-- 7. 系统配置（KV）
-- ----------------------------
DROP TABLE IF EXISTS `sys_config`;
CREATE TABLE `sys_config` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `config_key`    VARCHAR(64)  NOT NULL,
  `config_value`  TEXT         DEFAULT NULL,
  `remark`        VARCHAR(256) DEFAULT NULL,
  `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统配置';

SET FOREIGN_KEY_CHECKS = 1;
