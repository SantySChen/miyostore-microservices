package com.miyostore.productservice.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class BannerResponse {

    private String id;
    private String imageUrl;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

