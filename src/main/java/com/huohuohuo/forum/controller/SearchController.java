package com.huohuohuo.forum.controller;

import com.huohuohuo.forum.common.Result;
import com.huohuohuo.forum.service.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    @GetMapping
    public Result<Map<String, Object>> search(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "all") String type,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            return Result.success(searchService.search(keyword, type, page, size));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
