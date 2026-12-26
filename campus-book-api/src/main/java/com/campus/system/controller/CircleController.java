package com.campus.system.controller;

import com.campus.common.result.Result;
import com.campus.system.service.CircleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/system/circles")
public class CircleController {
    private final CircleService service;

    public record Report(String reason) {}

    @GetMapping("/profile")
    public Result<?> profile(@RequestAttribute("currentUserId") long uid) {
        return Result.success(service.profile(uid));
    }

    @GetMapping("/topics")
    public Result<?> topics(@RequestAttribute("currentUserId") long uid,
                            @RequestParam(value="local", defaultValue="false") boolean local,
                            @RequestParam(value="category", defaultValue="") String category,
                            @RequestParam(value="keyword", defaultValue="") String keyword,
                            @RequestParam(value="mine", defaultValue="false") boolean mine,
                            @RequestParam(value="page", defaultValue="1") int page) {
        return Result.success(service.topics(uid, local, category, keyword.strip(), mine, page));
    }

    @GetMapping("/topics/{id}")
    public Result<?> thread(@RequestAttribute("currentUserId") long uid, @PathVariable("id") long id,
                            @RequestParam(value="page", defaultValue="1") int page) {
        return Result.success(service.thread(uid, id, page));
    }

    @PostMapping("/topics")
    public Result<?> publish(@RequestAttribute("currentUserId") long uid, @RequestBody CircleService.Draft draft) {
        return Result.success(service.publish(uid, 0, draft));
    }

    @PostMapping("/topics/{id}/replies")
    public Result<?> reply(@RequestAttribute("currentUserId") long uid, @PathVariable("id") long id,
                           @RequestBody CircleService.Draft draft) {
        if (id <= 0) throw new IllegalArgumentException("主题无效");
        return Result.success(service.publish(uid, id, draft));
    }

    @PostMapping("/{id}/report")
    public Result<?> report(@RequestAttribute("currentUserId") long uid, @PathVariable("id") long id,
                            @RequestBody Report report) {
        service.report(uid, id, report.reason());
        return Result.success(null);
    }

    @DeleteMapping("/{id}")
    public Result<?> withdraw(@RequestAttribute("currentUserId") long uid, @PathVariable("id") long id) {
        service.withdraw(uid, id);
        return Result.success(null);
    }

    @GetMapping("/queue")
    public Result<?> queue(@RequestAttribute("currentUserId") long uid,
                           @RequestParam(value="filter", defaultValue="reported") String filter,
                           @RequestParam(value="keyword", defaultValue="") String keyword,
                           @RequestParam(value="page", defaultValue="1") int page) {
        return Result.success(service.queue(uid, false, filter, keyword.strip(), page));
    }

    @PostMapping("/{id}/moderate")
    public Result<?> moderate(@RequestAttribute("currentUserId") long uid, @PathVariable("id") long id,
                              @RequestParam("action") String action) {
        service.moderate(uid, false, id, action);
        return Result.success(null);
    }

    @ExceptionHandler({SecurityException.class, IllegalArgumentException.class})
    public Result<?> rejected(RuntimeException e) {
        return Result.error(e instanceof SecurityException ? 403 : 400, e.getMessage());
    }
}
