package com.musicinsights.controller;

import com.musicinsights.dto.AnalyticsDtos;
import com.musicinsights.service.AiInsightService;
import com.musicinsights.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final AiInsightService aiInsightService;

    @GetMapping("/analytics")
    public AnalyticsDtos.AnalyticsResponse analytics() {
        return analyticsService.getAnalytics();
    }

    @GetMapping("/insights")
    public AnalyticsDtos.InsightResponse insights() {
        return aiInsightService.generateInsights();
    }
}
