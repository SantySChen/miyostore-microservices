package com.miyostore.userservice.controller;

import com.miyostore.common.response.ApiResponse;
import com.miyostore.userservice.dto.SearchHistoryBatchRequest;
import com.miyostore.userservice.dto.SearchHistoryRequest;
import com.miyostore.userservice.entity.SearchHistory;
import com.miyostore.userservice.service.SearchHistoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Search history endpoints.
 * userId is injected by the API gateway via X-User-Id header (no JWT parsing needed here).
 */
@RestController
@RequestMapping("/api/search/history")
@RequiredArgsConstructor
public class SearchHistoryController {

    private final SearchHistoryService searchHistoryService;

    @GetMapping
    public ApiResponse<List<SearchHistory>> getHistory(
            @RequestHeader("X-User-Id") String userId) {
        return ApiResponse.ok(searchHistoryService.getHistory(userId));
    }

    @PostMapping
    public ApiResponse<Void> saveKeyword(
            @RequestHeader("X-User-Id") String userId,
            @Valid @RequestBody SearchHistoryRequest request) {
        searchHistoryService.saveKeyword(userId, request.getKeyword());
        return ApiResponse.ok(null);
    }

    @PostMapping("/merge")
    public ApiResponse<Void> mergeKeywords(
            @RequestHeader("X-User-Id") String userId,
            @Valid @RequestBody SearchHistoryBatchRequest request) {
        searchHistoryService.mergeKeywords(userId, request.getKeywords());
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/{keyword}")
    public ApiResponse<Void> deleteKeyword(
            @RequestHeader("X-User-Id") String userId,
            @PathVariable String keyword) {
        searchHistoryService.deleteKeyword(userId, keyword);
        return ApiResponse.ok(null);
    }

    @DeleteMapping
    public ApiResponse<Void> clearHistory(
            @RequestHeader("X-User-Id") String userId) {
        searchHistoryService.clearHistory(userId);
        return ApiResponse.ok(null);
    }
}

