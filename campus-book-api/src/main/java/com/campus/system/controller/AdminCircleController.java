package com.campus.system.controller;

import com.campus.common.result.Result;
import com.campus.system.service.CircleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/system/admin/circles")
public class AdminCircleController {
    private final CircleService service;

    @GetMapping("/moderators")
    public Result<?> moderators(@RequestAttribute("currentUserId") long uid) {
        return Result.success(service.moderators(uid));
    }

    @PostMapping("/moderators/{target}")
    public Result<?> assign(@RequestAttribute("currentUserId") long uid, @PathVariable("target") long target,
                            @RequestParam("grant") boolean grant) {
        service.assign(uid, target, grant);
        return Result.success(null);
    }

    @GetMapping("/queue")
    public Result<?> queue(@RequestAttribute("currentUserId") long uid,
                           @RequestParam(value="filter", defaultValue="reported") String filter,
                           @RequestParam(value="keyword", defaultValue="") String keyword,
                           @RequestParam(value="page", defaultValue="1") int page) {
        return Result.success(service.queue(uid, true, filter, keyword.strip(), page));
    }

    @PostMapping("/{id}/moderate")
    public Result<?> moderate(@RequestAttribute("currentUserId") long uid, @PathVariable("id") long id,
                              @RequestParam("action") String action) {
        service.moderate(uid, true, id, action);
        return Result.success(null);
    }

    @ExceptionHandler({SecurityException.class, IllegalArgumentException.class})
    public Result<?> rejected(RuntimeException e) {
        return Result.error(e instanceof SecurityException ? 403 : 400, e.getMessage());
    }
}
