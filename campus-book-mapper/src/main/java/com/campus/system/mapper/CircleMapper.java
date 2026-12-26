package com.campus.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.system.entity.CircleEntry;
import org.apache.ibatis.annotations.*;
import java.util.List;
import java.util.Map;

@Mapper
public interface CircleMapper extends BaseMapper<CircleEntry> {
    @Select("""
            SELECT e.*, u.nickname,
                (SELECT COUNT(*) FROM circle_entry c WHERE c.parent_id=e.id AND c.hidden=0
                  AND NOT EXISTS (SELECT 1 FROM user_relation r WHERE r.relation_type=2 AND
                    ((r.follower_id=#{uid} AND r.target_id=c.user_id) OR
                     (r.target_id=#{uid} AND r.follower_id=c.user_id)))) AS reply_count
            FROM circle_entry e LEFT JOIN user u ON u.id=e.user_id
            ${ew.customSqlSegment}
            """)
    Page<CircleEntry> feed(Page<CircleEntry> page, @Param("ew") QueryWrapper<CircleEntry> filter,
                           @Param("uid") long uid);

    @Select("""
            SELECT e.*, u.nickname,
                (SELECT GROUP_CONCAT(r.reason ORDER BY r.create_time DESC SEPARATOR ' / ')
                 FROM circle_report r WHERE r.entry_id=e.id AND r.handled_by IS NULL) AS reasons
            FROM circle_entry e LEFT JOIN user u ON u.id=e.user_id
            ${ew.customSqlSegment}
            """)
    Page<CircleEntry> queue(Page<CircleEntry> page, @Param("ew") QueryWrapper<CircleEntry> filter);
    @Select("SELECT * FROM circle_entry WHERE id=#{id} FOR UPDATE")
    CircleEntry lock(@Param("id") long id);

    @Select("SELECT COUNT(*) FROM circle_moderator WHERE user_id=#{uid} AND school=#{school} AND campus=#{campus}")
    int isModerator(@Param("uid") long uid, @Param("school") String school, @Param("campus") String campus);

    @Delete("DELETE FROM circle_moderator WHERE user_id=#{uid}")
    void revoke(@Param("uid") long uid);

    @Insert("INSERT INTO circle_moderator(user_id,school,campus,granted_by) VALUES(#{uid},#{school},#{campus},#{admin})")
    void grant(@Param("uid") long uid, @Param("school") String school,
               @Param("campus") String campus, @Param("admin") long admin);

    @Select("""
            SELECT m.user_id AS userId,m.school,m.campus,u.nickname
            FROM circle_moderator m LEFT JOIN user u ON u.id=m.user_id ORDER BY m.create_time DESC
            """)
    List<Map<String,Object>> moderators();

    @Insert("""
            INSERT INTO circle_report(entry_id,reporter_id,reason) VALUES(#{id},#{uid},#{reason})
            ON DUPLICATE KEY UPDATE reason=#{reason},create_time=NOW(),handled_by=NULL,handled_time=NULL,decision=NULL
            """)
    void report(@Param("id") long id, @Param("uid") long uid, @Param("reason") String reason);

    @Update("""
            UPDATE circle_report SET handled_by=#{uid},handled_time=NOW(),decision=#{action}
            WHERE entry_id=#{id} AND handled_by IS NULL
            """)
    void closeReports(@Param("id") long id, @Param("uid") long uid, @Param("action") String action);

    @Insert("INSERT INTO circle_action(entry_id,operator_id,action_type) VALUES (#{id},#{uid},#{action})")
    void logAction(@Param("id") long id, @Param("uid") long uid, @Param("action") String action);
}

