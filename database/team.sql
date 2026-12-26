CREATE TABLE team_role (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  owner_id BIGINT NOT NULL,
  owner_type TINYINT NOT NULL,
  name VARCHAR(32) NOT NULL,
  permissions VARCHAR(255) NOT NULL,
  UNIQUE KEY uk_role (owner_id, owner_type, name),
  FOREIGN KEY (owner_id) REFERENCES user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE team_member (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  owner_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  username VARCHAR(32) NOT NULL UNIQUE,
  password VARCHAR(255) NOT NULL,
  enabled BOOLEAN NOT NULL DEFAULT TRUE,
  revision INT NOT NULL DEFAULT 1,
  FOREIGN KEY (owner_id) REFERENCES user(id),
  FOREIGN KEY (role_id) REFERENCES team_role(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
