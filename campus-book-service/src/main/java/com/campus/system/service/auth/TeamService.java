package com.campus.system.service.auth;

import com.campus.common.utils.Passwords;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
@RequiredArgsConstructor
public class TeamService {
    private final JdbcTemplate jdbc;
    public static final List<String> SELLER = List.of("dashboard", "book", "order", "interact", "chat");
    public static final List<String> ADMIN = List.of("dashboard", "book", "order", "interact", "chat", "feedback", "config", "circles");
    public record Role(Long id, String name, List<String> permissions) {}
    public record Member(Long id, String username, String password, Long roleId, Boolean enabled) {}
    public record Staff(long memberId, long ownerId, int type, String username, int revision, String permissions) {}

    public List<String> allowed(int type) {
        return switch (type) {
            case 1 -> SELLER;
            case 2 -> ADMIN;
            default -> throw new SecurityException("需要后台管理权限");
        };
    }

    public Map<String, Object> list(long owner, int type) {
        return Map.of("available", allowed(type), "roles", jdbc.query(
                "SELECT id,name,permissions FROM team_role WHERE owner_id=? AND owner_type=? ORDER BY id",
                (rs, i) -> new Role(rs.getLong(1),rs.getString(2),List.of(rs.getString(3).split(","))), owner, type),
                "members", jdbc.queryForList("""
                SELECT m.id,m.username,m.role_id AS roleId,m.enabled,r.name AS roleName
                FROM team_member m JOIN team_role r ON r.id=m.role_id AND r.owner_id=m.owner_id
                WHERE m.owner_id=? AND r.owner_type=? ORDER BY m.id
                """, owner, type));
    }

    @Transactional
    public void saveRole(long owner, int type, Role role) {
        if (role.name() == null || role.name().isBlank() || role.name().length() > 32 ||
                role.permissions() == null || role.permissions().isEmpty() || !allowed(type).containsAll(role.permissions())) {
            throw new IllegalArgumentException("请填写角色名并选择有效权限");
        }
        String grants = String.join(",", new LinkedHashSet<>(role.permissions()));
        if (role.id() == null) {
            jdbc.update("INSERT INTO team_role(owner_id,owner_type,name,permissions) VALUES (?,?,?,?)",
                    owner, type, role.name().trim(), grants);
        } else {
            check(jdbc.update("UPDATE team_role SET name=?,permissions=? WHERE id=? AND owner_id=? AND owner_type=?",
                    role.name().trim(), grants, role.id(), owner, type));
        }
    }

    @Transactional
    public void deleteRole(long owner, int type, long id) {
        check(jdbc.update("""
                DELETE FROM team_role WHERE id=? AND owner_id=? AND owner_type=?
                AND NOT EXISTS(SELECT 1 FROM team_member WHERE role_id=?)
                """,id,owner,type,id));
    }

    @Transactional
    public void saveMember(long owner, int type, Member member) {
        if (member.roleId() == null || jdbc.queryForList(
                "SELECT id FROM team_role WHERE id=? AND owner_id=? AND owner_type=? FOR UPDATE",
                Long.class,member.roleId(),owner,type).isEmpty()) throw new IllegalArgumentException("请选择本账号下的角色");
        if (member.enabled() == null) throw new IllegalArgumentException("请选择账号状态");
        if (member.id() == null) {
            if (member.username() == null || !member.username().matches("[a-zA-Z][a-zA-Z0-9_-]{3,31}")) {
                throw new IllegalArgumentException("账号以字母开头，支持 4 至 32 位字母、数字、下划线和短横线");
            }
            jdbc.update("INSERT INTO team_member(owner_id,role_id,username,password,enabled) VALUES(?,?,?,?,?)",
                    owner,member.roleId(),member.username(),Passwords.hash(member.password()),member.enabled());
        } else {
            String hash = member.password() == null || member.password().isEmpty() ? null : Passwords.hash(member.password());
            // 重新分配角色、停用或重置密码后，已签发的会话不可继续使用。
            check(jdbc.update("""
                    UPDATE team_member m JOIN team_role r ON r.id=m.role_id
                    SET m.role_id=?,m.enabled=?,m.password=COALESCE(?,m.password),m.revision=m.revision+1
                    WHERE m.id=? AND m.owner_id=? AND r.owner_type=?
                    """,member.roleId(),member.enabled(),hash,member.id(),owner,type));
        }
    }

    private void check(int count) {
        if (count != 1) throw new IllegalArgumentException("记录不存在、不可操作或仍有成员使用该角色");
    }

    public Staff verify(String username, String password) {
        List<Staff> found = jdbc.query("""
                SELECT m.id,m.owner_id,r.owner_type,m.username,m.revision,r.permissions,m.password
                FROM team_member m JOIN team_role r ON m.role_id=r.id AND m.owner_id=r.owner_id
                JOIN user u ON u.id=m.owner_id AND u.user_type=r.owner_type
                WHERE m.username=? AND m.enabled=1 AND u.status=0
                """,(rs,i) -> Passwords.matches(password,rs.getString(7))
                        ? new Staff(rs.getLong(1),rs.getLong(2),rs.getInt(3),rs.getString(4),rs.getInt(5),rs.getString(6))
                        : null,username);
        if (found.isEmpty() || found.getFirst() == null) throw new SecurityException("账号或密码错误，或子账号已停用");
        return found.getFirst();
    }

    public String permissions(long owner, long memberId, int revision, int type) {
        // 每次读取当前角色，撤销权限不依赖前端刷新菜单或等待 JWT 过期。
        return jdbc.queryForList("""
                SELECT r.permissions FROM team_member m JOIN team_role r ON m.role_id=r.id AND m.owner_id=r.owner_id
                WHERE m.id=? AND m.owner_id=? AND m.enabled=1 AND m.revision=? AND r.owner_type=?
                """,String.class,memberId,owner,revision,type).stream().findFirst().orElse(null);
    }
}
