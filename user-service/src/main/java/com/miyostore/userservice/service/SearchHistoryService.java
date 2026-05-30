package com.miyostore.userservice.service;

import com.miyostore.userservice.entity.SearchHistory;

import java.util.List;

public interface SearchHistoryService {

    List<SearchHistory> getHistory(String userId);

    void saveKeyword(String userId, String keyword);

    void mergeKeywords(String userId, List<String> keywords);

    void deleteKeyword(String userId, String keyword);

    void clearHistory(String userId);
}

