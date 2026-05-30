package com.miyostore.userservice.repository;

import com.miyostore.userservice.entity.SearchHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface SearchHistoryRepository extends JpaRepository<SearchHistory, String> {

    List<SearchHistory> findByUserIdOrderBySearchedAtDesc(String userId);

    Optional<SearchHistory> findByUserIdAndKeyword(String userId, String keyword);

    long countByUserId(String userId);

    // Oldest entry first (for trimming to 20)
    List<SearchHistory> findByUserIdOrderBySearchedAtAsc(String userId);

    @Modifying
    @Query("DELETE FROM SearchHistory s WHERE s.userId = :userId AND s.keyword = :keyword")
    void deleteByUserIdAndKeyword(String userId, String keyword);

    @Modifying
    @Query("DELETE FROM SearchHistory s WHERE s.userId = :userId")
    void deleteByUserId(String userId);
}

