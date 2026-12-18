package com.huohuohuo.forum.controller;

import com.huohuohuo.forum.common.Result;
import com.huohuohuo.forum.service.HomeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/forum/home")
@RequiredArgsConstructor
public class HomeController {

    private final HomeService homeService;

    /**
     * 首页侧栏数据（统计、荣誉榜、动态），由数据库实时聚合。
     */
    @GetMapping("/mockData")
    public Result<Map<String, Object>> getMockData() {
        return Result.success(homeService.buildHomeSidebar());
    }
}
