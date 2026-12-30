-- ============================================================================
-- 管理员影院维度隔离补丁脚本
-- 作用：为 sys_user 增加 cinema_id 字段，用于把管理员账号绑定到某个影院。
--   cinema_id IS NULL  -> 全域管理员，可查看/操作全部影院数据（原行为不变）
--   cinema_id = N      -> 影院管理员，只能查看/操作该影院的数据
-- 注意：本脚本仅执行一次，重复执行会因字段已存在而报错（可忽略该报错）。
--       执行前请先备份数据库。
-- ============================================================================

ALTER TABLE `sys_user`
    ADD COLUMN `cinema_id` BIGINT NULL COMMENT '管理员所属影院ID；NULL=全域管理员' AFTER `status`;

-- 可选：为已有管理员账号绑定影院（按需取消注释并修改影院的 id / username）
-- UPDATE sys_user SET cinema_id = 1 WHERE username = 'admin';

-- 可选：解除绑定（恢复为全域管理员）
-- UPDATE sys_user SET cinema_id = NULL WHERE username = 'admin';

-- 校验：查看当前管理员的影院绑定情况
-- SELECT u.id, u.username, u.cinema_id, c.name AS cinema_name
-- FROM sys_user u
-- LEFT JOIN cinema c ON c.id = u.cinema_id
-- WHERE u.deleted = 0;
