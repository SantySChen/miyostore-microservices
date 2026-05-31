package com.miyostore.productservice.dto;

import com.miyostore.productservice.entity.Promotion;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class PromotionResponse {

    private String id;
    private String name;
    private Promotion.PromotionType type;
    /** Campaign-level default discount; individual items may override this. */
    private BigDecimal defaultValue;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Promotion.Scope scope;
    /** Each item = one targetId + its effective discount value (null = uses defaultValue). */
    private List<PromotionItemResponse> items;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
