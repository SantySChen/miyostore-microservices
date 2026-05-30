package com.miyostore.userservice.service.impl;

import com.miyostore.userservice.entity.SearchHistory;
import com.miyostore.userservice.repository.SearchHistoryRepository;
import com.miyostore.userservice.service.SearchHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SearchHistoryServiceImpl implements SearchHistoryService {

    private static final int MAX_HISTORY = 20;

    private final SearchHistoryRepository searchHistoryRepository;

    @Override
    public List<SearchHistory> getHistory(String userId) {
        List<SearchHistory> all = searchHistoryRepository.findByUserIdOrderBySearchedAtDesc(userId);
        return all.size() > MAX_HISTORY ? all.subList(0, MAX_HISTORY) : all;
    }

    @Override
    @Transactional
    public void saveKeyword(String userId, String keyword) {
        String trimmed = keyword.trim();
        if (trimmed.isBlank()) return;

        SearchHistory entry = searchHistoryRepository
                .findByUserIdAndKeyword(userId, trimmed)
                .orElse(SearchHistory.builder()
                        .userId(userId)
                        .keyword(trimmed)
                        .build());

        entry.setSearchedAt(LocalDateTime.now());
        searchHistoryRepository.save(entry);
        trimToLimit(userId);
    }

    @Override
    @Transactional
    public void mergeKeywords(String userId, List<String> keywords) {
        for (String keyword : keywords) {
            String trimmed = keyword.trim();
            if (trimmed.isBlank()) continue;

            SearchHistory entry = searchHistoryRepository
                    .findByUserIdAndKeyword(userId, trimmed)
                    .orElse(SearchHistory.builder()
                            .userId(userId)
                            .keyword(trimmed)
                            .build());

            entry.setSearchedAt(LocalDateTime.now());
            searchHistoryRepository.save(entry);
        }
        trimToLimit(userId);
    }

    @Override
    @Transactional
    public void deleteKeyword(String userId, String keyword) {
        searchHistoryRepository.deleteByUserIdAndKeyword(userId, keyword);
    }

    @Override
    @Transactional
    public void clearHistory(String userId) {
        searchHistoryRepository.deleteByUserId(userId);
    }

    private void trimToLimit(String userId) {
        long count = searchHistoryRepository.countByUserId(userId);
        if (count <= MAX_HISTORY) return;

        List<SearchHistory> oldest = searchHistoryRepository.findByUserIdOrderBySearchedAtAsc(userId);
        long toDelete = count - MAX_HISTORY;
        searchHistoryRepository.deleteAll(oldest.subList(0, (int) toDelete));
    }
}

