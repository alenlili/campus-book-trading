-- 在空库执行，保留已有表时请先核对结构。
SET NAMES utf8mb4;

CREATE TABLE `book`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '发布者ID',
  `seller_type` varchar(20) NULL DEFAULT 'c2c' COMMENT '卖家类型: c2c-个人闲置, official-一手认证商家',
  `delivery_support` int NULL DEFAULT 2 COMMENT '交付支持: 0-仅快递, 1-仅面交, 2-全支持',
  `category_id` int NOT NULL COMMENT '分类ID',
  `title` varchar(255) NOT NULL COMMENT '书名',
  `author` varchar(100) NULL DEFAULT NULL COMMENT '作者',
  `isbn` varchar(20) NULL DEFAULT NULL COMMENT 'ISBN编号',
  `price` decimal(10, 2) NOT NULL COMMENT '售价',
  `original_price` decimal(10, 2) NULL DEFAULT NULL COMMENT '原价',
  `description` text NULL COMMENT '书籍状态描述(新旧、笔记等)',
  `cover_image` varchar(255) NULL DEFAULT NULL COMMENT '封面图',
  `detail_images` text NULL COMMENT '书籍内页实拍多图(多个URL以逗号拼接)',
  `is_electronic` tinyint NULL DEFAULT 0 COMMENT '是否为电子书: 0-实体, 1-电子',
  `file_url` varchar(255) NULL DEFAULT NULL COMMENT '电子书源文件/下载链接',
  `stock` int NULL DEFAULT 1 COMMENT '库存',
  `status` tinyint NULL DEFAULT 1 COMMENT '状态: 1-在售, 0-下架, 2-已售罄',
  `view_count` int NULL DEFAULT 0 COMMENT '浏览量',
  `want_count` int NULL DEFAULT 0 COMMENT '想要/收藏数',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '逻辑删除: 0-正常, 1-已删除(管理员可见)',
  `shipping_type` tinyint(1) NOT NULL DEFAULT 0 COMMENT '运费类型: 0-包邮, 1-固定运费, 2-待谈',
  `freight_fee` decimal(10, 2) NULL DEFAULT 0.00 COMMENT '运费金额 (shipping_type=1时生效)',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后更新/擦亮时间',
  PRIMARY KEY (`id`),
  INDEX `idx_isbn`(`isbn`),
  INDEX `idx_user_id`(`user_id`),
  INDEX `idx_status_time`(`status`, `create_time`),
  INDEX `idx_category_status`(`category_id`, `status`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '书籍信息表' ROW_FORMAT = Dynamic;

CREATE TABLE `category`  (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(50) NOT NULL COMMENT '分类名称',
  `parent_id` int NULL DEFAULT 0 COMMENT '父分类ID',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序权重',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '书籍分类表' ROW_FORMAT = Dynamic;

CREATE TABLE `chat_message`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `from_user_id` bigint NOT NULL COMMENT '发送者ID',
  `to_user_id` bigint NOT NULL COMMENT '接收者ID',
  `content` text NOT NULL COMMENT '消息内容',
  `msg_type` tinyint NULL DEFAULT 0 COMMENT '消息类型: 0-普通文本, 1-系统通知, 2-专属卡片, 3-附加费卡片, 4-图片, 5-文件, 6-社区互动通知(赞/踩/回复)',
  `ext_data` json NULL COMMENT '扩展数据(存放卡片需要的JSON结构)',
  `is_read` tinyint NULL DEFAULT 0 COMMENT '是否已读: 0-未读, 1-已读',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  INDEX `idx_chat_flow`(`from_user_id`, `to_user_id`),
  INDEX `idx_to_user_read`(`to_user_id`, `is_read`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '即时通讯消息表' ROW_FORMAT = Dynamic;

CREATE TABLE `comment`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `target_type` tinyint NOT NULL COMMENT '评论目标类型: 1-商城书籍, 2-社区帖子',
  `target_id` bigint NOT NULL COMMENT '目标ID (book_id 或 post_id)',
  `user_id` bigint NOT NULL COMMENT '评论人ID',
  `content` varchar(500) NOT NULL COMMENT '评论内容',
  `parent_id` bigint NULL DEFAULT 0 COMMENT '父评论ID(用于楼中楼回复, 0为顶级评论)',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评论时间',
  `reply_to_user_id` bigint NULL DEFAULT NULL COMMENT '目标用户ID(用于楼中楼@某人展示)',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态: 0-正常, 1-违规/逻辑删除',
  `images` varchar(500) NULL DEFAULT NULL COMMENT '评论附图(仅target_type=2生效, 逗号分隔)',
  `like_count` int NULL DEFAULT 0 COMMENT '点赞数(仅target_type=2生效)',
  `dislike_count` int NULL DEFAULT 0 COMMENT '点踩数(仅target_type=2生效)',
  PRIMARY KEY (`id`),
  INDEX `idx_target_status`(`target_type`, `target_id`, `status`),
  INDEX `idx_parent_id`(`parent_id`),
  INDEX `idx_target`(`target_type`, `target_id`),
  INDEX `idx_user_id`(`user_id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '万能评论表' ROW_FORMAT = Dynamic;

CREATE TABLE `community`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `name` varchar(100) NOT NULL COMMENT '社区名称',
  `type` tinyint NOT NULL COMMENT '社区维度: 1-公共圈子, 2-学校圈子',
  `cover_image` varchar(255) NULL DEFAULT NULL COMMENT '社区封面图',
  `description` varchar(255) NULL DEFAULT NULL COMMENT '社区简介',
  `member_count` int NULL DEFAULT 0 COMMENT '成员数量',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `owner_id` bigint NULL DEFAULT NULL COMMENT '圈主ID(空或0代表官方版主)',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '社区板块表' ROW_FORMAT = Dynamic;

CREATE TABLE `community_relation`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '互动用户ID',
  `target_type` tinyint NOT NULL COMMENT '1-评论，2-动态',
  `target_id` bigint NOT NULL COMMENT '评论或动态ID',
  `relation_type` tinyint NOT NULL COMMENT '1-收藏动态，3-点赞，4-点踩',
  `operator_id` bigint NULL DEFAULT NULL COMMENT '保留字段',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '动作发生时间',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_user_target_relation`(`user_id`, `target_type`, `target_id`, `relation_type`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '个人空间互动记录' ROW_FORMAT = Dynamic;

CREATE TABLE `favorite`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '收藏人ID',
  `book_id` bigint NOT NULL COMMENT '被收藏的书籍ID',
  `folder_name` varchar(50) NULL DEFAULT '默认收藏夹' COMMENT '收藏分类/文件夹名称',
  `quantity` int NULL DEFAULT 1 COMMENT '购买数量(二手书强制为1)',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_user_book`(`user_id`, `book_id`) COMMENT '防止重复收藏'
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '想要/收藏表' ROW_FORMAT = Dynamic;

CREATE TABLE `order`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `order_sn` varchar(64) NOT NULL COMMENT '订单流水号',
  `buyer_id` bigint NOT NULL COMMENT '买家ID',
  `seller_id` bigint NOT NULL COMMENT '卖家ID',
  `book_id` bigint NOT NULL COMMENT '书籍ID',
  `total_amount` decimal(10, 2) NOT NULL COMMENT '总金额',
  `original_amount` decimal(10, 2) NULL DEFAULT NULL COMMENT '订单原价总计(防篡改快照)',
  `coupon_amount` decimal(10, 2) NULL DEFAULT 0.00 COMMENT '卡券抵扣金额(预留)',
  `delivery_method` tinyint NULL DEFAULT 1 COMMENT '交货方式: 0-快递包裹, 1-线下当面交易, 2-电子交付',
  `address` varchar(255) NULL DEFAULT NULL COMMENT '收货地址/面交地点',
  `tracking_number` varchar(100) NULL DEFAULT NULL COMMENT '快递单号',
  `remark` varchar(255) NULL DEFAULT NULL COMMENT '买家留言',
  `pay_status` tinyint NULL DEFAULT 0 COMMENT '支付状态: 0-未支付, 1-已支付',
  `order_status` tinyint NULL DEFAULT 0 COMMENT '订单状态: 0-待发货, 1-待收货, 2-已完成, 3-已取消',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  `buyer_hidden` tinyint NULL DEFAULT 0 COMMENT '买家端隐藏: 0-可见, 1-隐藏',
  `seller_hidden` tinyint NULL DEFAULT 0 COMMENT '卖家端隐藏: 0-可见, 1-隐藏',
  `pay_time` datetime NULL DEFAULT NULL COMMENT '支付时间',
  `send_time` datetime NULL DEFAULT NULL COMMENT '发货/打卡时间',
  `finish_time` datetime NULL DEFAULT NULL COMMENT '订单完成时间(触发评价的基准)',
  `freight_fee` decimal(10, 2) NULL DEFAULT 0.00 COMMENT '实际支付的运费金额',
  `freight_status` tinyint(1) NOT NULL DEFAULT 0 COMMENT '运费状态: 0-已结清/包邮, 1-运费待谈/待补交',
  `cancel_time` datetime NULL DEFAULT NULL COMMENT '订单取消时间',
  `cancel_type` tinyint(1) NULL DEFAULT NULL COMMENT '取消类型: 0-买家取消, 1-卖家取消, 2-管理员强制取消',
  `cancel_reason` varchar(255) NULL DEFAULT NULL COMMENT '取消原因/申诉处理批复',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_order_sn`(`order_sn`),
  INDEX `idx_unpaid_timeout`(`order_status`, `pay_status`, `create_time`),
  INDEX `idx_buyer_status`(`buyer_id`, `order_status`),
  INDEX `idx_seller_status`(`seller_id`, `order_status`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '交易订单表' ROW_FORMAT = Dynamic;

CREATE TABLE `order_review`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `order_id` bigint NOT NULL COMMENT '关联的订单ID',
  `book_id` bigint NOT NULL COMMENT '书籍ID(冗余方便查询)',
  `reviewer_id` bigint NOT NULL COMMENT '评价人ID',
  `target_id` bigint NOT NULL COMMENT '被评价人ID',
  `evaluate_role` tinyint NOT NULL COMMENT '视角: 1-买家评卖家, 2-卖家评买家',
  `score` decimal(2, 1) NOT NULL DEFAULT 5.0 COMMENT '综合星级(1.0-5.0)',
  `logistics_score` decimal(2, 1) NULL DEFAULT NULL COMMENT '物流星级(仅买家对official卖家有效)',
  `content` varchar(500) NULL DEFAULT NULL COMMENT '文字评价',
  `images` varchar(1000) NULL DEFAULT NULL COMMENT '评价附图(逗号拼接)',
  `append_content` varchar(500) NULL DEFAULT NULL COMMENT '追评内容(防刷不可改)',
  `is_blind` tinyint NOT NULL DEFAULT 1 COMMENT '双盲状态: 1-隐藏中, 0-已公开',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态: 0-正常, 1-违规/逻辑删除',
  `append_time` datetime NULL DEFAULT NULL COMMENT '追评发表时间',
  `images_update_time` datetime NULL DEFAULT NULL COMMENT '图片最后修改时间',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_order_role`(`order_id`, `evaluate_role`),
  INDEX `idx_review_due`(`is_blind`, `status`, `create_time`),
  INDEX `idx_target_id`(`target_id`, `is_blind`),
  INDEX `idx_book_id`(`book_id`, `is_blind`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '订单双向评价表' ROW_FORMAT = DYNAMIC;

CREATE TABLE `post`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `community_id` bigint NOT NULL COMMENT '所属社区ID',
  `user_id` bigint NOT NULL COMMENT '发帖人ID',
  `title` varchar(200) NOT NULL COMMENT '帖子标题',
  `content` text NOT NULL COMMENT '帖子内容(支持富文本/多图)',
  `view_count` int NULL DEFAULT 0 COMMENT '浏览量',
  `like_count` int NULL DEFAULT 0 COMMENT '点赞数',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
  `dislike_count` int NULL DEFAULT 0 COMMENT '点踩数',
  `images` varchar(1000) NULL DEFAULT NULL COMMENT '帖子图片(多图逗号分隔, 瀑布流展示核心)',
  `comment_count` int NOT NULL DEFAULT 0 COMMENT '评论总数',
  `collect_count` int NOT NULL DEFAULT 0 COMMENT '收藏总数',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '社区帖子表' ROW_FORMAT = Dynamic;

CREATE TABLE `sys_announcement`  (
  `id` int NOT NULL AUTO_INCREMENT,
  `title` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '公告标题',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '公告内容',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '系统全局公告' ROW_FORMAT = Dynamic;

CREATE TABLE `sys_banner`  (
  `id` int NOT NULL AUTO_INCREMENT,
  `book_id` bigint NOT NULL COMMENT '关联的书籍ID',
  `custom_image` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '自定义轮播图(若为空则使用书籍封面)',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序权重',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '首页轮播书籍配置' ROW_FORMAT = Dynamic;

CREATE TABLE `system_feedback`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '提交者ID',
  `type` tinyint NOT NULL DEFAULT 0 COMMENT '类型: 0-普通建议, 1-一手商家申请, 2-订单申诉, 3-留言举报, 4-评价举报, 5-申请新圈子, 6-申请圈主',
  `target_id` bigint NULL DEFAULT NULL COMMENT '关联目标ID (申诉时存订单ID, 其他可为空)',
  `content` text NULL COMMENT '描述内容',
  `images` varchar(500) NULL DEFAULT NULL COMMENT '证明材料/截图(逗号分隔)',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态: 0-待处理, 1-已通过/已解决, 2-已驳回',
  `admin_reply` varchar(255) NULL DEFAULT NULL COMMENT '管理员回复',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  INDEX `idx_type_status`(`type`, `status`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '反馈与审核记录' ROW_FORMAT = Dynamic;

CREATE TABLE `user`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `username` varchar(160) NOT NULL COMMENT '登录账号(学号/手机号)',
  `password` varchar(255) NOT NULL COMMENT '加密密码',
  `phone` varchar(20) NULL DEFAULT NULL COMMENT '绑定的手机号',
  `nickname` varchar(50) NULL DEFAULT NULL COMMENT '用户昵称',
  `bio` varchar(255) NULL DEFAULT '这个人很懒，什么都没写~' COMMENT '个人简介/签名',
  `avatar` varchar(255) NULL DEFAULT NULL COMMENT '头像URL',
  `user_type` tinyint(1) NULL DEFAULT 0 COMMENT '用户类型: 0-普通学生(C2C), 1-一手认证商家(Official), 2-管理员',
  `school` varchar(100) NULL DEFAULT NULL COMMENT '学校名称',
  `campus` varchar(80) NOT NULL DEFAULT '' COMMENT '校区，空表示学校未划分校区',
  `student_id` varchar(50) NULL DEFAULT NULL COMMENT '学号',
  `auth_status` tinyint NULL DEFAULT 0 COMMENT '认证状态: 0-未认证, 1-认证中, 2-已认证',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `student_auth_status` tinyint NULL DEFAULT 0 COMMENT '学生认证: 0-未认证, 1-认证中, 2-已认证',
  `seller_rating` decimal(2, 1) NULL DEFAULT 0.0 COMMENT '卖家综合星级',
  `buyer_rating` decimal(2, 1) NULL DEFAULT 0.0 COMMENT '买家综合星级',
  `review_count` int NULL DEFAULT 0 COMMENT '收到的公开有效评价总数',
  `fans_count` int NULL DEFAULT 0 COMMENT '粉丝数量',
  `following_count` int NULL DEFAULT 0 COMMENT '关注数量',
  `status` tinyint(1) NOT NULL DEFAULT 0 COMMENT '账号状态: 0-正常, 1-已封禁',
  `gender` tinyint NULL DEFAULT 0 COMMENT '性别: 0-未知, 1-男, 2-女',
  `logistics_rating` decimal(2, 1) NULL DEFAULT 5.0 COMMENT '物流综合星级',
  PRIMARY KEY (`id`),
  UNIQUE INDEX uk_phone (phone),
  UNIQUE INDEX uk_student (school,student_id),
  UNIQUE INDEX `uk_username`(`username`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户基础信息表' ROW_FORMAT = Dynamic;

CREATE TABLE `user_address`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '地址主键',
  `user_id` bigint NOT NULL COMMENT '所属用户ID',
  `receiver_name` varchar(50) NOT NULL COMMENT '收件人姓名',
  `phone` varchar(20) NOT NULL COMMENT '联系电话',
  `province` varchar(50) NOT NULL COMMENT '省份',
  `city` varchar(50) NOT NULL COMMENT '城市',
  `district` varchar(50) NOT NULL COMMENT '区/县',
  `detail_address` varchar(255) NOT NULL COMMENT '详细地址(如街道、门牌号)',
  `is_default` tinyint NULL DEFAULT 0 COMMENT '是否默认地址: 0-否, 1-是',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  INDEX `idx_user_id`(`user_id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户收货地址表' ROW_FORMAT = Dynamic;

CREATE TABLE `user_relation`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '关系主键',
  `follower_id` bigint NOT NULL COMMENT '主动方(操作者)ID',
  `target_id` bigint NOT NULL COMMENT '被动方(目标)ID',
  `relation_type` tinyint NOT NULL COMMENT '关系类型: 1-关注, 2-拉黑',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_follower_target`(`follower_id`, `target_id`),
  INDEX `idx_target_id`(`target_id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户关系表(关注/拉黑/粉丝)' ROW_FORMAT = Dynamic;
