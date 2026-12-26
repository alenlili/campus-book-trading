package com.campus.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.system.entity.UserRelation;
import com.campus.system.entity.dto.UserSimpleDTO;
import com.campus.system.mapper.UserMapper;
import com.campus.system.mapper.UserRelationMapper;
import com.campus.system.service.IUserRelationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class UserRelationServiceImpl extends ServiceImpl<UserRelationMapper, UserRelation> implements IUserRelationService {
    @Autowired
    private UserMapper userMapper;

    @Autowired
    private UserRelationMapper relationMapper;

    @Override
    public List<Long> getMutualBlacklistIds(Long userId) {
        // 查询两个方向的拉黑记录（relation_type=2）
        QueryWrapper<UserRelation> qw = new QueryWrapper<>();
        qw.eq("relation_type", 2)
                .and(w -> w.eq("follower_id", userId).or().eq("target_id", userId));

        List<UserRelation> relations = this.list(qw);
        Set<Long> blackIds = new HashSet<>();

        for (UserRelation r : relations) {
            // 收集另一方的用户ID
            if (r.getFollowerId().equals(userId)) {
                blackIds.add(r.getTargetId());
            } else {
                blackIds.add(r.getFollowerId());
            }
        }

        // 空名单用-1占位，避免生成空的NOT IN条件
        if (blackIds.isEmpty()) {
            blackIds.add(-1L);
        }
        return new ArrayList<>(blackIds);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void doAction(Long myId, Long targetId, Integer action) {
        if (myId.equals(targetId)) throw new IllegalArgumentException("不能对自己操作");

        switch (action) {
            case 1: // 关注
                boolean blockedByTarget = this.count(new QueryWrapper<UserRelation>()
                        .eq("follower_id", targetId).eq("target_id", myId).eq("relation_type", 2)) > 0;
                if (blockedByTarget) throw new SecurityException("对方设置了隐私保护，无法关注");

                UserRelation existFollow = this.getOne(new QueryWrapper<UserRelation>()
                        .eq("follower_id", myId).eq("target_id", targetId));

                boolean isNewFollow = false; // 记录关注关系是否新增

                if (existFollow != null) {
                    if (existFollow.getRelationType() != 1) {
                        existFollow.setRelationType(1);
                        this.updateById(existFollow);
                        isNewFollow = true; // 其他关系转为关注时也需增加计数
                    }
                } else {
                    UserRelation newFollow = new UserRelation();
                    newFollow.setFollowerId(myId);
                    newFollow.setTargetId(targetId);
                    newFollow.setRelationType(1);
                    newFollow.setCreateTime(LocalDateTime.now());
                    this.save(newFollow);
                    isNewFollow = true;
                }

                // 增加发起者的关注数和对方的粉丝数
                if (isNewFollow) {
                    updateRelationCount(myId, 0, 1);
                    updateRelationCount(targetId, 1, 0);
                }
                break;

            case 2: // 取消关注
                boolean removed = this.remove(new QueryWrapper<UserRelation>()
                        .eq("follower_id", myId).eq("target_id", targetId).eq("relation_type", 1));

                // 仅删除成功时扣减计数，避免重复请求导致负数
                if (removed) {
                    updateRelationCount(myId, 0, -1);
                    updateRelationCount(targetId, -1, 0);
                }
                break;

            case 3: // 拉黑
                // 先记录双方原有的关注关系，用于更新计数
                boolean iFollowedThem = this.count(new QueryWrapper<UserRelation>()
                        .eq("follower_id", myId).eq("target_id", targetId).eq("relation_type", 1)) > 0;
                boolean theyFollowedMe = this.count(new QueryWrapper<UserRelation>()
                        .eq("follower_id", targetId).eq("target_id", myId).eq("relation_type", 1)) > 0;

                // 解除双向关注
                this.remove(new QueryWrapper<UserRelation>()
                        .eq("relation_type", 1)
                        .and(w -> w
                                .eq("follower_id", myId).eq("target_id", targetId)
                                .or()
                                .eq("follower_id", targetId).eq("target_id", myId)
                        ));

                // 按原关注方向扣减关注数和粉丝数
                if (iFollowedThem) {
                    updateRelationCount(myId, 0, -1);
                    updateRelationCount(targetId, -1, 0);
                }
                if (theyFollowedMe) {
                    updateRelationCount(targetId, 0, -1);
                    updateRelationCount(myId, -1, 0);
                }

                // 建立单向拉黑关系
                UserRelation existBlock = this.getOne(new QueryWrapper<UserRelation>()
                        .eq("follower_id", myId).eq("target_id", targetId));
                if (existBlock != null) {
                    existBlock.setRelationType(2);
                    this.updateById(existBlock);
                } else {
                    UserRelation newBlock = new UserRelation();
                    newBlock.setFollowerId(myId);
                    newBlock.setTargetId(targetId);
                    newBlock.setRelationType(2);
                    newBlock.setCreateTime(LocalDateTime.now());
                    this.save(newBlock);
                }
                break;

            case 4: // 解除拉黑不恢复关注关系，无需调整计数
                this.remove(new QueryWrapper<UserRelation>()
                        .eq("follower_id", myId).eq("target_id", targetId).eq("relation_type", 2));
                break;
            default:
                throw new IllegalArgumentException("未知的关系操作");
        }
    }

    @Override
    public int getRelationStatus(Long myId, Long targetId) {
        // 当前用户是否拉黑对方
        boolean iBlockedThem = this.count(new QueryWrapper<UserRelation>()
                .eq("follower_id", myId).eq("target_id", targetId).eq("relation_type", 2)) > 0;
        if (iBlockedThem) return 3;

        // 对方是否拉黑当前用户
        boolean theyBlockedMe = this.count(new QueryWrapper<UserRelation>()
                .eq("follower_id", targetId).eq("target_id", myId).eq("relation_type", 2)) > 0;
        if (theyBlockedMe) return 4;

        // 查询关注关系
        UserRelation myFollow = this.getOne(new QueryWrapper<UserRelation>()
                .eq("follower_id", myId).eq("target_id", targetId).eq("relation_type", 1));

        if (myFollow != null) {
            boolean targetFollowMe = this.count(new QueryWrapper<UserRelation>()
                    .eq("follower_id", targetId).eq("target_id", myId).eq("relation_type", 1)) > 0;
            return targetFollowMe ? 2 : 1;
        }

        return 0;
    }

    @Override
    public List<UserSimpleDTO> getRelationList(Long myId, Long targetUserId, Integer type, String keyword) {
        if (myId != null && myId.equals(targetUserId)) {
            // 本人可搜索并分页查看列表
            return relationMapper.getRelationList(targetUserId, type, keyword);
        } else {
            // 访问他人列表时仅返回部分记录，不应用搜索和分页参数
            return relationMapper.getRecentRelations(targetUserId, type);
        }
    }

    @Override
    public List<UserSimpleDTO> getBlacklist(Long myId) {
        return relationMapper.getBlacklist(myId);
    }

    // 在数据库中增减计数，避免并发覆盖
    private void updateRelationCount(Long userId, int fansDelta, int followingDelta) {
        if (fansDelta == 0 && followingDelta == 0) return;

        com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<com.campus.system.entity.User> updateWrapper =
                new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<>();

        updateWrapper.eq("id", userId);

        if (fansDelta != 0) {
            updateWrapper.setSql("fans_count = GREATEST(IFNULL(fans_count, 0) + (" + fansDelta + "), 0)");
        }
        if (followingDelta != 0) {
            updateWrapper.setSql("following_count = GREATEST(IFNULL(following_count, 0) + (" + followingDelta + "), 0)");
        }

        userMapper.update(null, updateWrapper);
    }
}
