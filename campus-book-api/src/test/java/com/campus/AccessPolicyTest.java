package com.campus;

import com.campus.common.utils.JwtUtils;
import com.campus.common.utils.Passwords;
import com.campus.system.interceptor.AccessPolicy;
import com.campus.system.service.auth.CampusSites;
import com.campus.system.service.auth.SessionService.Login;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class AccessPolicyTest {
    @Test
    void sellerStaffHasOnlyExplicitModules() {
        var staff = new Login(11,1,22L,1,"book,order");
        assertTrue(AccessPolicy.permits(staff,"/seller/book/list"));
        assertTrue(AccessPolicy.permits(staff,"/order/deliver/{id}"));
        for (String path : new String[]{"/admin/book/list","/seller/chat/reply","/chat/send",
                "/user/updatePassword","/order/create","/team/member","/user/account/school/auth"}) {
            assertFalse(AccessPolicy.permits(staff,path),path);
        }
    }

    @Test
    void adminModeratorCannotGrantRightsOrUseSellerEndpoints() {
        var moderator = new Login(11,2,12L,1,"circles,chat");
        assertTrue(AccessPolicy.permits(moderator,"/admin/circles/queue"));
        assertFalse(AccessPolicy.permits(moderator,"/admin/user/type/{id}"));
        assertFalse(AccessPolicy.permits(moderator,"/seller/chat/list"));
        assertFalse(AccessPolicy.permits(moderator,"/chat/send"));
        assertFalse(AccessPolicy.permits(moderator,"/team"));
        assertFalse(AccessPolicy.guest("POST","/book/search"));
        assertTrue(AccessPolicy.guest("GET","/book/search"));
    }

    @Test
    void configuredSitesDoNotAcceptUnknownCampuses() {
        var sites = new CampusSites("示例大学/西校区,示例大学/东校区,示例学院");
        assertEquals("西校区",sites.validate("示例大学","西校区","A42").campus());
        assertEquals("",sites.validate("示例学院",null,"A42").campus());
        assertThrows(IllegalArgumentException.class,()-> sites.validate("示例大学","","A42"));
        assertThrows(IllegalArgumentException.class,()-> sites.validate("示例大学","其他校区","A42"));
    }

    @Test
    void tokensAndPasswordsRequireValidCredentials() {
        var key = UUID.randomUUID().toString();
        var jwt = new JwtUtils(key);
        var id = UUID.randomUUID().toString();
        assertEquals(id,jwt.sessionId(jwt.issue(id)));
        assertNull(new JwtUtils(UUID.randomUUID().toString()).sessionId(jwt.issue(id)));
        assertThrows(IllegalStateException.class,() -> new JwtUtils(""));
        String encoded = Passwords.hash(key);
        assertTrue(Passwords.matches(key,encoded));
        assertFalse(Passwords.matches(id,encoded));
        assertFalse(Passwords.matches(key,key));
    }

    @Test
    void separateCustomerSupportFromEvidenceReview() {
        var support = new Login(1, 2, 3L, 1, "chat");
        var reviewer = new Login(1, 2, 4L, 1, "feedback");
        var seller = new Login(5, 1, null, 0, "");
        String attachment = "/file/message/{id}";
        String evidence = "/file/feedback/{id}/{index}";
        assertTrue(AccessPolicy.permits(support, attachment));
        assertFalse(AccessPolicy.permits(support, evidence));
        assertTrue(AccessPolicy.permits(reviewer, evidence));
        assertFalse(AccessPolicy.permits(reviewer, attachment));
        assertFalse(AccessPolicy.permits(seller, evidence));
    }
}
