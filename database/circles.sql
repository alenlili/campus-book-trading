-- 空字符串表示公共社区。学校及校区按认证信息精确匹配。
CREATE TABLE circle_entry (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  school VARCHAR(100) NOT NULL DEFAULT '',
  campus VARCHAR(100) NOT NULL DEFAULT '',
  user_id BIGINT NOT NULL,
  parent_id BIGINT NOT NULL DEFAULT 0 COMMENT '0 为主题，其他为主题 ID',
  category VARCHAR(12) NOT NULL DEFAULT '',
  title VARCHAR(80) NOT NULL DEFAULT '',
  content TEXT NOT NULL,
  pinned TINYINT NOT NULL DEFAULT 0,
  hidden TINYINT NOT NULL DEFAULT 0 COMMENT '0 正常 1 版主隐藏 2 平台隐藏 3 作者撤回',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_board (school, campus, parent_id, hidden, pinned, id),
  KEY idx_thread (parent_id, hidden, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;

CREATE TABLE circle_moderator (
  user_id BIGINT PRIMARY KEY,
  school VARCHAR(100) NOT NULL,
  campus VARCHAR(100) NOT NULL,
  granted_by BIGINT NOT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;

CREATE TABLE circle_report (
  entry_id BIGINT NOT NULL,
  reporter_id BIGINT NOT NULL,
  reason VARCHAR(200) NOT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  handled_by BIGINT NULL,
  handled_time DATETIME NULL,
  decision VARCHAR(16) NULL,
  PRIMARY KEY (entry_id, reporter_id),
  KEY idx_pending (handled_by, entry_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE circle_action (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  entry_id BIGINT NOT NULL,
  operator_id BIGINT NOT NULL,
  action_type VARCHAR(16) NOT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_entry (entry_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
