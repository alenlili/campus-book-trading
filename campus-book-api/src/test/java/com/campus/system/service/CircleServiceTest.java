package com.campus.system.service;

import com.campus.system.entity.CircleEntry;
import com.campus.system.entity.User;
import com.campus.system.mapper.CircleMapper;
import com.campus.system.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CircleServiceTest {
    final UserMapper users = mock(UserMapper.class);
    final CircleMapper entries = mock(CircleMapper.class);
    final IUserRelationService relations = mock(IUserRelationService.class);
    final CircleService service = new CircleService(entries, users, relations);
    final User user = new User();
    final CircleEntry topic = new CircleEntry();

    @BeforeEach
    void setup() {
        user.setId(7L);
        user.setUserType((byte) 0);
        user.setStatus(0);
        user.setStudentAuthStatus(2);
        user.setSchool("示例大学");
        user.setCampus("东校区");
        when(users.selectById(7L)).thenReturn(user);
        topic.setId(23L);
        topic.setUserId(12L);
        topic.setParentId(0L);
        topic.setSchool(user.getSchool());
        topic.setCampus(user.getCampus());
        topic.setHidden(0);
        when(entries.lock(23L)).thenReturn(topic);
        when(entries.selectById(23L)).thenReturn(topic);
    }

    @Test
    void unverifiedMemberCanOnlyPostInPublic() {
        user.setStudentAuthStatus(1);
        assertThrows(SecurityException.class, () -> service.publish(7, 0,
                new CircleService.Draft(true, "读书笔记", "新书", "内容")));
        service.publish(7, 0, new CircleService.Draft(false, "读书笔记", "新书", "内容"));
        var saved = ArgumentCaptor.forClass(CircleEntry.class);
        verify(entries).insert(saved.capture());
        assertEquals("", saved.getValue().getSchool());
        assertEquals("", saved.getValue().getCampus());
    }

    @Test
    void replyInheritsTopicScope() {
        service.publish(7, 23, new CircleService.Draft(false, null, null, "我也读过"));
        var saved = ArgumentCaptor.forClass(CircleEntry.class);
        verify(entries).insert(saved.capture());
        assertEquals("东校区", saved.getValue().getCampus());
        assertEquals("示例大学", saved.getValue().getSchool());
        assertEquals(23L, saved.getValue().getParentId());
    }

    @Test
    void crossCampusDetailReplyAndReportAreDenied() {
        user.setCampus("西校区");
        assertThrows(SecurityException.class, () -> service.thread(7, 23, 1));
        assertThrows(SecurityException.class, () -> service.publish(7, 23, new CircleService.Draft(false, null, null, "你好")));
        assertThrows(SecurityException.class, () -> service.report(7, 23, "广告"));
        user.setCampus("东校区");
        user.setSchool("其他大学");
        assertThrows(SecurityException.class, () -> service.thread(7, 23, 1));
    }

    @Test
    void inaccessibleTopicAlsoProtectsReplies() {
        CircleEntry reply = new CircleEntry();
        reply.setParentId(23L);
        reply.setSchool(user.getSchool());
        reply.setCampus(user.getCampus());
        reply.setUserId(8L);
        reply.setHidden(0);
        when(entries.lock(24L)).thenReturn(reply);
        topic.setHidden(1);
        assertThrows(SecurityException.class, () -> service.report(7, 24, "广告"));
        topic.setHidden(0);
        when(relations.getMutualBlacklistIds(7L)).thenReturn(List.of(12L));
        assertThrows(SecurityException.class, () -> service.report(7, 24, "广告"));
    }

    @Test
    void moderatorCannotOverridePlatformOrAnotherCampus() {
        when(entries.isModerator(7L, "示例大学", "东校区")).thenReturn(1);
        service.moderate(7, false, 23, "hide");
        assertEquals(1, topic.getHidden());
        verify(entries).closeReports(23, 7, "hide");
        topic.setHidden(2);
        assertThrows(SecurityException.class, () -> service.moderate(7, false, 23, "restore"));
        assertThrows(SecurityException.class, () -> service.moderate(7, true, 23, "restore"));
        topic.setHidden(0);
        topic.setCampus("西校区");
        assertThrows(SecurityException.class, () -> service.moderate(7, false, 23, "pin"));
        user.setUserType((byte) 2);
        service.moderate(7, true, 23, "hide");
        assertEquals(2, topic.getHidden());
    }
}
