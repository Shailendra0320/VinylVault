package com.musicinsights.controller;

import com.musicinsights.dto.SearchDtos;
import com.musicinsights.service.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    @GetMapping
    public SearchDtos.SearchResponse search(
            @RequestParam String query,
            @RequestParam(defaultValue = "album") String type,
            @RequestParam(required = false) Integer limit
    ) {
        return searchService.search(query, type, limit);
    }
}
