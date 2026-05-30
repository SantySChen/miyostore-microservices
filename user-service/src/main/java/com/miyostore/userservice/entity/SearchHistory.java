package com.miyostore.userservice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Stores per-user search keyword history in PostgreSQL.
 * The unique constraint on (user_id, keyword) ensures no duplicate keywords per user.
 */
@Entity
@Table(
    name = "search_history",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_search_history_user_keyword",
        columnNames = {"user_id", "keyword"}
    )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SearchHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(nullable = false, length = 100)
    private String keyword;

    @Column(name = "searched_at", nullable = false)
    private LocalDateTime searchedAt;
}

