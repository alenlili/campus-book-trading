package com.campus.system.controller;

import com.campus.common.result.Result;
import com.campus.system.service.auth.SessionService;
import com.campus.system.service.auth.TeamService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/system/team")
@RequiredArgsConstructor
public class TeamController {
    private final TeamService teams;
    private final SessionService sessions;

    @PostMapping("/login")
    public Result<?> login(@RequestBody Map<String, String> form) {
        var member = teams.verify(form.get("username"), form.get("password"));
        String token = sessions.open(member.ownerId(), member.memberId(), member.revision());
        return Result.success(Map.of("token", token, "userId", member.ownerId(), "memberId", member.memberId(),
                "userType", member.type(), "nickname", member.username(),
                "permissions", List.of(member.permissions().split(","))));
    }

    @GetMapping
    public Result<?> list(@RequestAttribute SessionService.Login login) {
        return Result.success(teams.list(login.userId(), login.type()));
    }

    @PostMapping("/role")
    public Result<?> saveRole(@RequestAttribute SessionService.Login login, @RequestBody TeamService.Role role) {
        teams.saveRole(login.userId(), login.type(), role);
        return Result.success("角色已保存");
    }

    @DeleteMapping("/role/{id}")
    public Result<?> deleteRole(@RequestAttribute SessionService.Login login, @PathVariable long id) {
        teams.deleteRole(login.userId(), login.type(), id);
        return Result.success("已删除角色");
    }

    @PostMapping("/member")
    public Result<?> saveMember(@RequestAttribute SessionService.Login login, @RequestBody TeamService.Member member) {
        teams.saveMember(login.userId(), login.type(), member);
        return Result.success("账号已保存");
    }
}
