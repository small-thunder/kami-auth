-- ============================================================
-- 初始化数据
-- ============================================================
USE `kami_auth`;

-- 默认管理员：admin / admin123（BCrypt cost=10）
-- 在线生成：org.springframework.security.crypto.bcrypt.BCrypt.hashpw("admin123", BCrypt.gensalt())
INSERT IGNORE INTO `admin_user`
  (`username`, `password`, `nickname`, `role`, `status`)
VALUES
  ('admin', '$2a$10$N9Ywiwq9JZ3rTLkpL7d1iuObZP0bGZUbrtwGcZUx5XQg1nMxDqRcm', '超级管理员', 'super', 1);

-- 默认系统配置
INSERT IGNORE INTO `sys_config`
  (`config_key`, `config_value`, `remark`)
VALUES
  ('site.title',         'Kami-Auth 卡密授权系统', '后台标题'),
  ('login.maxFailTimes', '5',                       '登录失败上限，超过临时锁定'),
  ('login.lockMinutes',  '15',                      '锁定时长(分钟)'),
  ('client.requestTtl',  '300',                     '客户端请求时间窗口(秒)，防重放');
