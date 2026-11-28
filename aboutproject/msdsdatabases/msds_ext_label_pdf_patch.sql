-- 危化品标签 PDF 归档（P2）
-- 幂等补丁：可重复执行
USE msds_dev;

CREATE TABLE IF NOT EXISTS msds_label_pdf_archive (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  msds_id       BIGINT       NOT NULL COMMENT 'MSDS 主键',
  product_name  VARCHAR(255) DEFAULT NULL COMMENT '化学品名称',
  cas_number    VARCHAR(64)  DEFAULT NULL COMMENT 'CAS 号',
  template_code VARCHAR(64)  DEFAULT NULL COMMENT '模板编码',
  label_size    VARCHAR(64)  DEFAULT NULL COMMENT '标签尺寸',
  file_name     VARCHAR(255) DEFAULT NULL COMMENT '文件名',
  file_path     VARCHAR(500) DEFAULT NULL COMMENT '归档路径',
  file_size     BIGINT       DEFAULT NULL COMMENT '文件字节数',
  file_hash     VARCHAR(128) DEFAULT NULL COMMENT 'SHA-256',
  page_count    INT          DEFAULT 1 COMMENT '页数',
  create_by     VARCHAR(64)  DEFAULT NULL COMMENT '创建人',
  create_time   DATETIME     DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_pdf_archive_msds (msds_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='标签 PDF 归档';

-- 菜单：标签 PDF 归档（挂在「危化品标签」目录下）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type,
                      visible, status, perms, icon, create_by, create_time, remark)
SELECT 2315, '标签PDF归档', 2300, 5, 'pdf', 'Msds/LabelPdf', 1, 0, 'C', '0', '0', 'system:msds:label:pdf:list',
       'documentation', 'admin', NOW(), '标签 PDF 归档查询与下载'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2315);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type,
                      visible, status, perms, icon, create_by, create_time, remark)
SELECT 2316, 'PDF归档查询', 2315, 1, '', NULL, 1, 0, 'F', '0', '0', 'system:msds:label:pdf:list', '#',
       'admin', NOW(), ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2316);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type,
                      visible, status, perms, icon, create_by, create_time, remark)
SELECT 2317, 'PDF归档下载', 2315, 2, '', NULL, 1, 0, 'F', '0', '0', 'system:msds:label:pdf:download', '#',
       'admin', NOW(), ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2317);

-- 角色授权（admin 全量；common 可查询与下载）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id FROM sys_role r, sys_menu m
WHERE r.role_key IN ('admin','common') AND m.menu_id IN (2315, 2316, 2317);
