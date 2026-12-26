package com.campus.system.service.impl.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.system.entity.*;
import com.campus.system.mapper.*;
import com.campus.system.service.admin.IAdminFeedbackService;
import com.campus.system.service.cache.UserAuthCacheService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import com.campus.common.utils.FileGCEngine;

/**
 * 反馈审核与申诉处理
 */
@Service
public class AdminFeedbackServiceImpl implements IAdminFeedbackService {
    @Autowired
    private SystemFeedbackMapper feedbackMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private com.campus.system.service.admin.IAdminOrderService adminOrders;
    @Autowired
    private BookMapper bookMapper;
    @Autowired
    private ChatMessageMapper chatMessageMapper;
    @Autowired
    private CommentMapper commentMapper;
    @Autowired
    private OrderReviewMapper orderReviewMapper;

    @Autowired
    private PostMapper postMapper;
    @Autowired
    private CommunityRelationMapper relationMapper;
    @Autowired
    private FileGCEngine fileGCEngine;

    @Autowired
    private UserAuthCacheService userAuthCacheService;

    @Override
    public Page<SystemFeedback> getFeedbackList(Integer type, Integer status, Integer pageNum, Integer pageSize) {
        Page<SystemFeedback> page = new Page<>(pageNum, pageSize);
        QueryWrapper<SystemFeedback> qw = new QueryWrapper<>();

        if (type != null) qw.eq("type", type);
        if (status != null) qw.eq("status", status);
        qw.orderByDesc("create_time");

        feedbackMapper.selectPage(page, qw);

        // 按举报对象类型补充原始内容
        for (SystemFeedback fb : page.getRecords()) {
            if (fb.getType() == 3 && fb.getTargetId() != null) {
                // 留言
                Comment comment = commentMapper.selectById(fb.getTargetId());
                if (comment != null) {
                    fb.setTargetContent(comment.getContent());
                     fb.setTargetComment(comment);
                } else {
                    fb.setTargetContent("🚫 该留言已被删除或不存在");
                }
            } else if (fb.getType() == 4 && fb.getTargetId() != null) {
                // 订单评价
                OrderReview review = orderReviewMapper.selectById(fb.getTargetId());
                if (review != null) {
                    fb.setTargetContent(review.getContent());
                     fb.setTargetReview(review);
                }
            } else if (fb.getType() == 5 && fb.getTargetId() != null) {
                // 动态同时展示标题和正文
                Post post = postMapper.selectById(fb.getTargetId());
                if (post != null) {
                    String title = post.getTitle() != null ? "【标题】" + post.getTitle() + "\n" : "";
                    fb.setTargetContent(title + "【内容】" + post.getContent());
                } else {
                    fb.setTargetContent("🚫 该动态已被删除或不存在");
                }
            }
        }

        return page;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handleFeedback(Long id, Integer targetStatus, String adminReply, BiConsumer<Long, ChatMessage> wsPusher) {
        if (targetStatus == null || (targetStatus != 1 && targetStatus != 2)) throw new IllegalArgumentException("请选择审核结果");
        SystemFeedback feedback = feedbackMapper.selectOne(new QueryWrapper<SystemFeedback>().eq("id",id)
                .eq("status",0).last("FOR UPDATE"));
        if (feedback == null) {
            throw new IllegalArgumentException("记录不存在");
        }

        // 保存审核结果
        feedback.setStatus((int) targetStatus.byteValue());
        feedback.setAdminReply(adminReply);
        feedbackMapper.updateById(feedback);

        // 仅审核通过时变更关联业务数据
        if (targetStatus == 1) {
            switch (feedback.getType()) {
                case 1: // 商家申请
                    User user = userMapper.selectById(feedback.getUserId());
                    if (user != null && user.getUserType() == 0) {
                        User approved = new User();
                        approved.setId(user.getId());
                        approved.setUserType((byte) 1);
                        userMapper.updateById(approved);
                        userAuthCacheService.invalidateUserAuth(user.getId());
                        sendSystemNotice(user.getId(), "【认证成功】恭喜！您的一手商家入驻申请已通过审核。您现在可以前往发布页，开启一手书籍销售权限，并享受多库存管理功能。", wsPusher);
                    }
                    break;

                case 2: // 订单申诉
                    if (feedback.getTargetId() != null) {
                        Order order = orderMapper.lockById(feedback.getTargetId());
                        if (order == null || (!feedback.getUserId().equals(order.getBuyerId())
                                && !feedback.getUserId().equals(order.getSellerId()))) {
                            throw new IllegalArgumentException("申诉人不是该笔订单的买家或卖家");
                        }
                        // 已付款或正在对账的订单只能记录处理意见，不能把申诉通过当成退款成功。
                        boolean cancellable = order.getOrderStatus() == 0 && order.getPayStatus() == 0
                                && orderMapper.paymentNo(order.getId()) == null;
                        String result = "订单状态未改变。";
                        if (cancellable) {
                            adminOrders.forceCancel(order.getId(), Map.of("reason", adminReply == null ? "申诉通过" : adminReply));
                            result = "未付款订单已取消。";
                        }
                        sendSystemNotice(feedback.getUserId(), "【申诉通过】" + result + (adminReply == null ? "" : adminReply), wsPusher);
                    }
                    break;

                case 3: // 留言举报
                    if (feedback.getTargetId() != null) {
                        Comment comment = commentMapper.selectById(feedback.getTargetId());
                        if (comment != null) {
                            comment.setStatus(1); // 标记违规留言
                            commentMapper.updateById(comment);
                            sendSystemNotice(comment.getUserId(), "【违规警告】您在平台发布的留言因违反社区规定，已被管理员屏蔽。请注意您的言行，多次违规将面临封号风险。处理备注：" + adminReply, wsPusher);
                        }
                        sendSystemNotice(feedback.getUserId(), "【举报成功回执】您举报的留言已被官方受理并屏蔽。处理备注：" + adminReply, wsPusher);
                    }
                    break;

                case 4: // 订单评价举报
                    if (feedback.getTargetId() != null) {
                        OrderReview review = orderReviewMapper.selectById(feedback.getTargetId());
                        if (review != null) {
                            review.setStatus(1); // 标记违规评价
                            orderReviewMapper.updateById(review);
                            sendSystemNotice(review.getReviewerId(), "【违规警告】您发布的评价因被判定为恶意评价/含有违规内容，已被管理员隐藏。处理备注：" + adminReply, wsPusher);
                        }
                        sendSystemNotice(feedback.getUserId(), "【举报成功回执】您举报的恶意评价已被官方受理并隐藏。处理备注：" + adminReply, wsPusher);
                    }
                    break;

                // 动态举报

                case 5:
                    if (feedback.getTargetId() != null) {
                        Post post = postMapper.selectById(feedback.getTargetId());
                        if (post != null) {
                            // 回收动态图片
                            if (post.getImages() != null && !post.getImages().trim().isEmpty()) {
                                fileGCEngine.compareAndDestroy(post.getImages(), "");
                            }

                            // 删除评论前先回收附图
                            QueryWrapper<Comment> commentPicQw = new QueryWrapper<>();
                            commentPicQw.eq("target_type", 2).eq("target_id", post.getId())
                                    .isNotNull("images").ne("images", "");
                            List<Comment> imageComments = commentMapper.selectList(commentPicQw);
                            for (Comment c : imageComments) {
                                fileGCEngine.compareAndDestroy(c.getImages(), "");
                            }

                            // 批量删除动态下的评论
                            commentMapper.delete(new QueryWrapper<Comment>().eq("target_type", 2).eq("target_id", post.getId()));

                            // 清除动态的点赞、点踩和收藏记录
                            relationMapper.delete(new QueryWrapper<CommunityRelation>().eq("target_type", 2).eq("target_id", post.getId()));

                            // 最后删除动态
                            postMapper.deleteById(post.getId());

                            // 通知作者处理结果
                            sendSystemNotice(post.getUserId(), "【违规封禁】您发布的动态因严重违反社区规定，已被管理员强制删除。请严格遵守平台公约，多次违规将面临永久封停风险。处理备注：" + adminReply, wsPusher);
                        }
                        // 向举报人发送回执
                        sendSystemNotice(feedback.getUserId(), "【举报成功回执】感谢您的正义之举！您举报的违规动态已被官方彻底抹除并警告发帖人。处理备注：" + adminReply, wsPusher);
                    }
                    break;

                case 0: // 意见建议
                    sendSystemNotice(feedback.getUserId(), "【反馈回执】感谢您的宝贵建议！管理员已回复：" + adminReply, wsPusher);
                    break;
            }
        }
        // 按反馈类型发送驳回通知
        else if (targetStatus == 2) {
            switch (feedback.getType()) {
                case 1:
                    sendSystemNotice(feedback.getUserId(), "【认证驳回】非常抱歉，您的一手商家入驻申请未能通过审核。驳回原因：" + adminReply + "。请调整后重新发起申请。", wsPusher);
                    break;
                case 2:
                    sendSystemNotice(feedback.getUserId(), "【申诉驳回】非常抱歉，经官方介入核实，您的订单申诉暂不满足强制干预条件，订单将维持原状态。审核意见：" + adminReply, wsPusher);
                    break;
                case 3:
                    sendSystemNotice(feedback.getUserId(), "【举报处理回执】感谢您的热心监督！经官方复核，您举报的留言暂未发现明显违规行为，暂不予屏蔽处理。审核备注：" + adminReply, wsPusher);
                    break;
                case 4:
                    sendSystemNotice(feedback.getUserId(), "【举报处理回执】感谢您的反馈！经官方复核，您举报的评价内容暂不构成恶意/违规标准，暂不予隐藏处理。审核备注：" + adminReply, wsPusher);
                    break;
                case 5: // 驳回动态举报
                    sendSystemNotice(feedback.getUserId(), "【举报处理回执】感谢您的监督！经官方详细复核，您举报的动态暂未突破底线，未发现明显违规行为，暂不予强制删除。审核备注：" + adminReply, wsPusher);
                    break;
                case 0:
                    sendSystemNotice(feedback.getUserId(), "【反馈回执】您的建议我们已收到并认真评估。由于当前系统规划原因暂无法落实，管理员回复：" + adminReply, wsPusher);
                    break;
            }
        }
    }

    private void sendSystemNotice(Long toUserId, String content, BiConsumer<Long, ChatMessage> wsPusher) {
        ChatMessage msg = new ChatMessage();
        msg.setFromUserId(0L); // 0 代表官方系统
        msg.setToUserId(toUserId);
        msg.setMsgType(1); // 1 代表系统通知/卡片
        msg.setContent(content);
        msg.setIsRead((byte) 0);
        msg.setCreateTime(LocalDateTime.now());

        chatMessageMapper.insert(msg);

        // 通过回调实时推送
        if (wsPusher != null) {
            wsPusher.accept(toUserId, msg);
        }
    }
}
