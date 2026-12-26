package com.campus.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.common.event.SystemNoticeEvent;
import com.campus.system.entity.Order;
import com.campus.system.entity.OrderReview;
import com.campus.system.entity.User;
import com.campus.system.entity.dto.ReviewSubmitDTO;
import com.campus.system.entity.vo.ReviewVO;
import com.campus.system.mapper.OrderMapper;
import com.campus.system.mapper.OrderReviewMapper;
import com.campus.common.utils.FileGCEngine;
import com.campus.system.service.IBookService;
import com.campus.system.service.IOrderReviewService;
import com.campus.system.service.IUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.time.LocalDateTime;

@Service
public class OrderReviewServiceImpl extends ServiceImpl<OrderReviewMapper, OrderReview> implements IOrderReviewService {
    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private IUserService userService;
    @Autowired
    private IBookService bookService;
    @Autowired
    private ApplicationEventPublisher eventPublisher;
    @Autowired
    private FileGCEngine fileGCEngine;

    private static void checkScore(java.math.BigDecimal score) {
        if (score == null || score.compareTo(java.math.BigDecimal.ONE) < 0
                || score.compareTo(java.math.BigDecimal.valueOf(5)) > 0
                || score.remainder(new java.math.BigDecimal("0.5")).signum() != 0) {
            throw new IllegalArgumentException("评分范围为 1 到 5 星，可选半星");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitReview(Long userId, ReviewSubmitDTO dto) {
        checkScore(dto.getScore());
        if (dto.getContent() != null && dto.getContent().length() > 500) {
            throw new IllegalArgumentException("评价不能超过 500 字");
        }
        // 同时互评时，后提交的一方需要读到前一条评价，才能解除双盲。
        Order order = orderMapper.lockById(dto.getOrderId());
        if (order == null || order.getOrderStatus() != 2) {
            throw new IllegalArgumentException("订单不存在或尚未完成，无法评价");
        }

        // 确认评价者在订单中的角色
        int evaluateRole;
        Long targetId;
        if (order.getBuyerId().equals(userId)) {
            evaluateRole = 1; // 买家评卖家
            targetId = order.getSellerId();
        } else if (order.getSellerId().equals(userId)) {
            evaluateRole = 2; // 卖家评买家
            targetId = order.getBuyerId();
        } else {
            throw new SecurityException("无权评价此订单");
        }

        Map<Long, User> participants = lockParticipants(order);
        long count = this.count(new QueryWrapper<OrderReview>()
                .eq("order_id", order.getId())
                .eq("evaluate_role", evaluateRole));
        if (count > 0) throw new IllegalArgumentException("您已对该订单做过评价，切勿重复提交");

        OrderReview review = new OrderReview();
        review.setOrderId(order.getId());
        review.setBookId(order.getBookId());
        review.setReviewerId(userId);
        review.setTargetId(targetId);
        review.setEvaluateRole(evaluateRole);
        review.setScore(dto.getScore());
        review.setContent(dto.getContent());
        review.setImages(dto.getImages());

        User seller = participants.get(order.getSellerId());
        if (evaluateRole == 1 && seller != null && Byte.valueOf((byte) 1).equals(seller.getUserType())
                && dto.getLogisticsScore() != null) {
            checkScore(dto.getLogisticsScore());
            review.setLogisticsScore(dto.getLogisticsScore());
        }

        boolean singleSided = ReviewPolicy.singleSided(order, seller, bookService.getById(order.getBookId()));
        int peerRole = evaluateRole == 1 ? 2 : 1;
        OrderReview peer = this.getOne(new QueryWrapper<OrderReview>()
                .eq("order_id", order.getId()).eq("evaluate_role", peerRole));
        boolean waitForReply = !singleSided && peer == null;
        review.setIsBlind(waitForReply ? 1 : 0);
        this.save(review);

        User author = participants.get(userId);
        String nickname = author == null ? "用户" : author.getNickname();
        if (waitForReply) {
            sendNotice(order, targetId, "【待回评】", nickname + " 已评价。回评后立即公开，否则在对方提交满 7 天后公开。");
            return;
        }

        // 对方的评价可能已经到期公开。此时只处理本次新提交的评价。
        if (peer != null && baseMapper.publishOnReply(peer.getId()) == 1) {
            recalculateUserRating(userId, peerRole);
            sendNotice(order, userId, "【评价公开】", "双方的评价均已公开。");
        }
        recalculateUserRating(targetId, evaluateRole);
        sendNotice(order, targetId, "【评价公开】", nickname + " 对您的评价已公开。");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishExpiredReview(Long reviewId, Long orderId) {
        // 与提交评价按相同顺序加锁，等锁期间的回评、屏蔽或其他实例的处理都可能令候选记录失效。
        Order order = orderMapper.lockById(orderId);
        if (order == null || !Byte.valueOf((byte) 2).equals(order.getOrderStatus())) return;
        lockParticipants(order);
        if (baseMapper.publishIfDue(reviewId, orderId) == 0) return;

        OrderReview review = baseMapper.selectById(reviewId);
        recalculateUserRating(review.getTargetId(), review.getEvaluateRole());
        sendNotice(order, review.getTargetId(), "【评价公开】", "对方的评价已满 7 天，现已公开。");
    }

    private Map<Long, User> lockParticipants(Order order) {
        // 不同订单也可能更新同一人的评分。首次普通查询前按用户编号加锁，避免用旧快照覆盖新分数。
        List<User> users = userService.list(new QueryWrapper<User>()
                .select("id", "nickname", "user_type")
                .in("id", order.getBuyerId(), order.getSellerId())
                .orderByAsc("id").last("FOR UPDATE"));
        Map<Long, User> participants = new HashMap<>();
        for (User user : users) participants.put(user.getId(), user);
        return participants;
    }

    private void sendNotice(Order order, Long recipient, String title, String message) {
        String sn = order.getOrderSn();
        String tail = sn.substring(Math.max(0, sn.length() - 4));
        String text = title + "订单尾号 " + tail + "，" + message;
        String data = String.format("{\"orderId\": %d}", order.getId());
        eventPublisher.publishEvent(new SystemNoticeEvent(this, recipient, text, data));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void appendReview(Long userId, Map<String, Object> params) {
        // 检查追评必填项
        if (!params.containsKey("reviewId") || params.get("reviewId") == null) {
            throw new IllegalArgumentException("评价主键(reviewId)丢失，请刷新重试");
        }
        if (!params.containsKey("appendContent") || params.get("appendContent") == null) {
            throw new IllegalArgumentException("追评内容不能为空");
        }

        Long reviewId = Long.valueOf(params.get("reviewId").toString());
        String appendContent = params.get("appendContent").toString();
        // 追评图片允许为空
        String newImages = params.get("images") != null ? params.get("images").toString() : "";

        OrderReview review = this.getById(reviewId);
        if (review == null || !review.getReviewerId().equals(userId)) {
            throw new SecurityException("无权操作");
        }
        if (review.getAppendContent() != null) {
            throw new IllegalArgumentException("已经追评过了，不可反复追评");
        }

        //  比对新旧图片，回收不再使用的文件
        String oldImages = review.getImages();
        fileGCEngine.compareAndDestroy(oldImages, newImages);

        OrderReview changes = new OrderReview();
        changes.setId(reviewId);
        if ((oldImages == null && newImages != null && !newImages.isEmpty()) ||
                (oldImages != null && !oldImages.equals(newImages))) {
            changes.setImages(newImages);
            changes.setImagesUpdateTime(LocalDateTime.now());
        }

        changes.setAppendContent(appendContent);
        changes.setAppendTime(LocalDateTime.now());
        this.updateById(changes);
    }

    /**
     * 按交易角色重新计算信用分
     */
    private void recalculateUserRating(Long targetUserId, int roleType) {
        // 取该角色最近50条公开评价
        QueryWrapper<OrderReview> qw = new QueryWrapper<>();
        qw.select("score", "logistics_score").eq("target_id", targetUserId)
                .eq("evaluate_role", roleType)
                .eq("is_blind", 0)
                .eq("status", 0)
                .orderByDesc("create_time", "id")
                .last("LIMIT 50");

        java.util.List<OrderReview> recentReviews = this.list(qw);

        // 计算平均分
        double avgScore = 0.0;
        double avgLogisticsScore = 0.0;
        int validLogisticsCount = 0;    //  记录有效物流评分的笔数

        if (!recentReviews.isEmpty()) {
            double totalScore = 0;
            double totalLogistics = 0;

            for (OrderReview r : recentReviews) {
                totalScore += r.getScore().doubleValue();
                // 累加物流分
                if (r.getLogisticsScore() != null && r.getLogisticsScore().doubleValue() > 0) {
                    totalLogistics += r.getLogisticsScore().doubleValue();
                    validLogisticsCount++;
                }
            }
            avgScore = totalScore / recentReviews.size();
            if (validLogisticsCount > 0) {
                avgLogisticsScore = totalLogistics / validLogisticsCount;
            }
        }

        // 汇总用户作为买家和卖家收到的公开有效评价数
        long totalReviews = this.count(new QueryWrapper<OrderReview>()
                .eq("target_id", targetUserId)
                .eq("is_blind", 0)
                .eq("status", 0));

        // 按角色更新对应评分
        com.campus.system.entity.User userUpdate = new com.campus.system.entity.User();
        userUpdate.setId(targetUserId);
        userUpdate.setReviewCount((int) totalReviews);

        if (roleType == 1) {
            // 卖家评分
            userUpdate.setSellerRating(java.math.BigDecimal.valueOf(avgScore));
            // 回写物流分数
            if (validLogisticsCount > 0) {
                userUpdate.setLogisticsRating(java.math.BigDecimal.valueOf(avgLogisticsScore));
            }
        } else {
            // 买家评分
            userUpdate.setBuyerRating(java.math.BigDecimal.valueOf(avgScore));
        }

        userService.updateById(userUpdate);
    }

    @Override
    public Map<String, Object> getUserReviewList(Long targetUserId, String queryType, Long currentUserId, Integer pageNum, Integer pageSize) {
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<OrderReview> page =
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(pageNum, pageSize);

        QueryWrapper<OrderReview> qw = new QueryWrapper<>();
        // 排除已删除的评价
        qw.eq("status", 0);

        if ("given".equals(queryType)) {
            // 查询由该用户发出的评价
            qw.eq("reviewer_id", targetUserId);

            // 双盲期内，已发出的评价仅作者本人可见
            if (currentUserId == null || !currentUserId.equals(targetUserId)) {
                qw.eq("is_blind", 0);
            }
        } else {
            // 查询该用户收到的评价
            qw.eq("target_id", targetUserId);
            // 收到的评价在双盲期内对所有人隐藏
            qw.eq("is_blind", 0);
        }

        qw.orderByDesc("create_time");
        this.page(page, qw);

        java.util.List<ReviewVO> voList = new java.util.ArrayList<>();
        for (OrderReview review : page.getRecords()) {
            ReviewVO vo = new ReviewVO();
            org.springframework.beans.BeanUtils.copyProperties(review, vo);

            // 评价者资料
            com.campus.system.entity.User reviewer = userService.getById(review.getReviewerId());
            if (reviewer != null) {
                vo.setReviewerNickname(reviewer.getNickname());
                vo.setReviewerAvatar(reviewer.getAvatar());
            }

            // 被评价者资料
            com.campus.system.entity.User target = userService.getById(review.getTargetId());
            if (target != null) {
                vo.setTargetNickname(target.getNickname());
                vo.setTargetAvatar(target.getAvatar());
            }

            // 补充商品信息
            com.campus.system.entity.Book book = bookService.getById(review.getBookId());
            if (book != null) {
                vo.setBookTitle(book.getTitle());
                vo.setBookCover(book.getCoverImage());
            } else {
                vo.setBookTitle("该商品信息已失效");
            }

            // 从关联订单读取完成时间
            com.campus.system.entity.Order order = orderMapper.selectById(review.getOrderId());
            if (order != null) {
                vo.setFinishTime(order.getFinishTime());
                vo.setOrderSn(order.getOrderSn());
            }else {
                vo.setBookTitle("该订单信息已失效");
            }

            voList.add(vo);
        }

        java.util.Map<String, Object> resultData = new java.util.HashMap<>();
        resultData.put("records", voList);
        resultData.put("total", page.getTotal());
        return resultData;
    }

    // 统计各评分区间的评价数
    @Override
    public Map<String, Object> getBookReviewStats(Long bookId) {
        QueryWrapper<OrderReview> baseQw = new QueryWrapper<>();
        baseQw.eq("book_id", bookId).eq("is_blind", 0).eq("status", 0).eq("evaluate_role", 1);

        List<OrderReview> allReviews = this.list(baseQw);

        long total = allReviews.size();
        long star5 = 0, star4 = 0, star3 = 0, star2 = 0, star1 = 0;
        long hasImageCount = 0;
        long hasAppendCount = 0;
        double totalScore = 0.0;

        for (OrderReview r : allReviews) {
            double s = r.getScore().doubleValue();
            totalScore += s;

            // 按分值区间统计
            if (s == 5.0) star5++;
            else if (s >= 4.0) star4++;
            else if (s >= 3.0) star3++;
            else if (s >= 2.0) star2++;
            else star1++;

            if (r.getImages() != null && !r.getImages().isEmpty()) hasImageCount++;
            if (r.getAppendContent() != null && !r.getAppendContent().isEmpty()) hasAppendCount++;
        }

        double avgScore = total == 0 ? 0.0 : totalScore / total;
        avgScore = Math.round(avgScore * 10.0) / 10.0;

        Map<String, Object> stats = new HashMap<>();
        stats.put("total", total);
        stats.put("avgScore", avgScore);
        stats.put("star5", star5);
        stats.put("star4", star4);
        stats.put("star3", star3);
        stats.put("star2", star2);
        stats.put("star1", star1);
        stats.put("hasImageCount", hasImageCount);
        stats.put("hasAppendCount", hasAppendCount);

        return stats;
    }

    @Override
    public Map<String, Object> getBookReviewList(Long bookId, String filterType, Integer pageNum, Integer pageSize) {
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<OrderReview> page =
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(pageNum, pageSize);

        QueryWrapper<OrderReview> qw = new QueryWrapper<>();
        qw.eq("book_id", bookId).eq("is_blind", 0).eq("status", 0).eq("evaluate_role", 1);

        // 按1至5星筛选
        if ("5".equals(filterType)) {
            qw.eq("score", 5);
        } else if ("4".equals(filterType)) {
            qw.ge("score", 4).lt("score", 5);
        } else if ("3".equals(filterType)) {
            qw.ge("score", 3).lt("score", 4);
        } else if ("2".equals(filterType)) {
            qw.ge("score", 2).lt("score", 3);
        } else if ("1".equals(filterType)) {
            qw.lt("score", 2);
        } else if ("hasImage".equals(filterType)) {
            qw.isNotNull("images").ne("images", "");
        } else if ("hasAppend".equals(filterType)) {
            qw.isNotNull("append_content").ne("append_content", "");
        }

        qw.orderByDesc("create_time");
        this.page(page, qw);

        java.util.List<ReviewVO> voList = new java.util.ArrayList<>();
        for (OrderReview review : page.getRecords()) {
            ReviewVO vo = new ReviewVO();
            org.springframework.beans.BeanUtils.copyProperties(review, vo);

            // 补充买家资料
            com.campus.system.entity.User reviewer = userService.getById(review.getReviewerId());
            if (reviewer != null) {
                vo.setReviewerNickname(reviewer.getNickname());
                vo.setReviewerAvatar(reviewer.getAvatar());
            } else {
                vo.setReviewerNickname("匿名买家");
            }
            voList.add(vo);
        }

        java.util.Map<String, Object> resultData = new java.util.HashMap<>();
        resultData.put("records", voList);
        resultData.put("total", page.getTotal());
        return resultData;
    }
}
