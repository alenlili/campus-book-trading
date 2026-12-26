package com.campus.system.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.system.entity.CircleEntry;
import com.campus.system.entity.User;
import com.campus.system.mapper.CircleMapper;
import com.campus.system.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CircleService {
    private final CircleMapper entries;
    private final UserMapper users;
    private final IUserRelationService relations;

    private static final List<String> CATEGORIES = List.of("读书笔记", "教材求助", "换书邀约", "校园闲聊");

    public record Draft(boolean local, String category, String title, String content) {}
    public record Board(String school, String campus) {}
    public record Profile(long userId, Board board, boolean moderator, List<String> categories) {}
    public record ThreadView(CircleEntry topic, Page<CircleEntry> replies) {}

    private User member(long uid) {
        User user = users.selectById(uid);
        if (user == null || !Integer.valueOf(0).equals(user.getStatus())) throw new SecurityException("账号不可用");
        return user;
    }

    private Board board(User user, boolean local) {
        if (!local) return new Board("", "");
        if (!Integer.valueOf(2).equals(user.getStudentAuthStatus()) || user.getSchool() == null || user.getSchool().isBlank())
            throw new SecurityException("请先完成学校认证");
        return new Board(user.getSchool().strip(), user.getCampus() == null ? "" : user.getCampus().strip());
    }

    public Profile profile(long uid) {
        User user = member(uid);
        Board local = null;
        if (Integer.valueOf(2).equals(user.getStudentAuthStatus()) && user.getSchool() != null && !user.getSchool().isBlank())
            local = board(user, true);
        return new Profile(uid, local, local != null && entries.isModerator(uid, local.school(), local.campus()) > 0, CATEGORIES);
    }

    private void requireAdmin(User user) {
        if (!Byte.valueOf((byte) 2).equals(user.getUserType())) throw new SecurityException("仅限平台管理员");
    }

    private Board moderationScope(long uid, boolean platform) {
        if (platform) {
            requireAdmin(member(uid));
            return null;
        }
        Profile viewer = profile(uid);
        if (!viewer.moderator()) throw new SecurityException("仅限本校区版主");
        return viewer.board();
    }

    private String required(String value, int max) {
        if (value == null || value.isBlank() || value.strip().length() > max)
            throw new IllegalArgumentException("内容不能为空且不得超过 " + max + " 字");
        return value.strip();
    }

    private Page<CircleEntry> page(int page) {
        if (page < 1) throw new IllegalArgumentException("页码无效");
        return new Page<>(page, 12);
    }

    private QueryWrapper<CircleEntry> visible(Board scope, List<Long> blocked) {
        return new QueryWrapper<CircleEntry>()
                .eq("e.school", scope.school()).eq("e.campus", scope.campus())
                .eq("e.hidden", 0).notIn(!blocked.isEmpty(), "e.user_id", blocked);
    }

    public Page<CircleEntry> topics(long uid, boolean local, String category, String keyword, boolean mine, int page) {
        Board scope = board(member(uid), local);
        QueryWrapper<CircleEntry> query = visible(scope, relations.getMutualBlacklistIds(uid))
                .eq("e.parent_id", 0).eq(mine, "e.user_id", uid)
                .eq(!category.isBlank(), "e.category", category)
                .and(!keyword.isBlank(), w -> w.like("e.title", keyword).or().like("e.content", keyword))
                .orderByDesc("e.pinned", "e.id");
        return entries.feed(page(page), query, uid);
    }

    // 回复、举报和详情均需检查主题，防止通过回复 ID 绕过隐藏和拉黑。
    private void checkVisible(User viewer, CircleEntry entry, List<Long> blocked) {
        if (entry == null || entry.getHidden() != 0 || blocked.contains(entry.getUserId()))
            throw new SecurityException("内容不可见");
        Board scope = board(viewer, !entry.getSchool().isEmpty());
        if (!scope.school().equals(entry.getSchool()) || !scope.campus().equals(entry.getCampus()))
            throw new SecurityException("内容不可见");
    }

    @Transactional(readOnly = true)
    public ThreadView thread(long uid, long id, int page) {
        User user = member(uid);
        List<Long> blocked = relations.getMutualBlacklistIds(uid);
        CircleEntry topic = entries.selectById(id);
        checkVisible(user, topic, blocked);
        if (topic.getParentId() != 0) throw new IllegalArgumentException("请选择讨论主题");
        User author = users.selectById(topic.getUserId());
        if (author != null) topic.setNickname(author.getNickname());
        Board scope = new Board(topic.getSchool(), topic.getCampus());
        return new ThreadView(topic, entries.feed(page(page), visible(scope, blocked)
                .eq("e.parent_id", id).orderByAsc("e.id"), uid));
    }

    @Transactional
    public Long publish(long uid, long parentId, Draft draft) {
        User user = member(uid);
        CircleEntry entry = new CircleEntry();
        Board scope;
        if (parentId == 0) {
            scope = board(user, draft.local());
            if (draft.category() == null || !CATEGORIES.contains(draft.category())) throw new IllegalArgumentException("请选择话题分类");
            entry.setCategory(draft.category());
            entry.setTitle(required(draft.title(), 80));
        } else {
            CircleEntry topic = entries.lock(parentId);
            checkVisible(user, topic, relations.getMutualBlacklistIds(uid));
            if (topic.getParentId() != 0) throw new IllegalArgumentException("请直接回复主题");
            scope = new Board(topic.getSchool(), topic.getCampus());
        }
        entry.setSchool(scope.school());
        entry.setCampus(scope.campus());
        entry.setUserId(uid);
        entry.setParentId(parentId);
        entry.setContent(required(draft.content(), parentId == 0 ? 4000 : 1000));
        entries.insert(entry);
        return entry.getId();
    }

    @Transactional
    public void report(long uid, long id, String reason) {
        User user = member(uid);
        CircleEntry entry = entries.lock(id);
        List<Long> blocked = relations.getMutualBlacklistIds(uid);
        checkVisible(user, entry, blocked);
        if (entry.getParentId() != 0) checkVisible(user, entries.lock(entry.getParentId()), blocked);
        if (entry.getUserId() == uid) throw new IllegalArgumentException("不能举报自己");
        entries.report(id, uid, required(reason, 200));
    }

    public Page<CircleEntry> queue(long uid, boolean platform, String filter, String keyword, int page) {
        Board scope = moderationScope(uid, platform);
        QueryWrapper<CircleEntry> query = new QueryWrapper<>();
        if (scope != null) {
            query.eq("e.school", scope.school()).eq("e.campus", scope.campus()).in("e.hidden", 0, 1)
                    .and(w -> w.eq("e.parent_id", 0).or()
                            .exists("SELECT 1 FROM circle_entry p WHERE p.id=e.parent_id AND p.hidden IN (0,1)"));
        }
        switch (filter) {
            case "reported" -> query.exists("SELECT 1 FROM circle_report r WHERE r.entry_id=e.id AND r.handled_by IS NULL");
            case "hidden" -> query.in("e.hidden", 1, 2);
            case "active" -> query.eq("e.hidden", 0);
            default -> throw new IllegalArgumentException("筛选条件无效");
        }
        query.and(!keyword.isBlank(), w -> w.like("e.school", keyword).or().like("e.campus", keyword)
                .or().like("e.title", keyword).or().like("e.content", keyword));
        return entries.queue(page(page), query.orderByDesc("e.id"));
    }

    @Transactional
    public void withdraw(long uid, long id) {
        member(uid);
        CircleEntry entry = entries.lock(id);
        if (entry == null || entry.getUserId() != uid || entry.getHidden() != 0) throw new SecurityException("无法撤回");
        entry.setHidden(3);
        entry.setPinned(false);
        entries.updateById(entry);
        entries.closeReports(id, uid, "withdraw");
        entries.logAction(id, uid, "withdraw");
    }

    @Transactional
    public void moderate(long uid, boolean platform, long id, String action) {
        Board scope = moderationScope(uid, platform);
        CircleEntry entry = entries.lock(id);
        if (entry == null || entry.getHidden() == 3) throw new IllegalArgumentException("内容已撤回");
        if (scope != null && (entry.getHidden() == 2 || !scope.equals(new Board(entry.getSchool(), entry.getCampus()))))
            throw new SecurityException("超出版主管理范围");
        if (scope != null && entry.getParentId() != 0) {
            CircleEntry topic = entries.lock(entry.getParentId());
            if (topic == null || topic.getHidden() >= 2) throw new SecurityException("超出版主管理范围");
        }
        switch (action) {
            case "pin", "unpin" -> {
                if (entry.getParentId() != 0 || entry.getHidden() != 0) throw new IllegalArgumentException("只能置顶可见主题");
                entry.setPinned("pin".equals(action));
            }
            case "hide" -> {
                entry.setHidden(platform ? 2 : 1);
                entry.setPinned(false);
            }
            case "restore" -> entry.setHidden(0);
            case "dismiss" -> {
                if (entry.getUserId() == uid) throw new SecurityException("不能驳回对本人的举报");
            }
            default -> throw new IllegalArgumentException("不支持该操作");
        }
        entries.updateById(entry);
        if ("hide".equals(action) || "dismiss".equals(action)) entries.closeReports(id, uid, action);
        entries.logAction(id, uid, action);
    }

    public List<Map<String,Object>> moderators(long uid) {
        requireAdmin(member(uid));
        return entries.moderators();
    }

    @Transactional
    public void assign(long uid, long target, boolean grant) {
        requireAdmin(member(uid));
        entries.revoke(target);
        if (grant) {
            Board scope = board(member(target), true);
            entries.grant(target, scope.school(), scope.campus(), uid);
        }
    }
}
