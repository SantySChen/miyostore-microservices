package com.miyostore.productservice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class BannerRequest {

    @NotBlank(message = "imageUrl is required")
    private String imageUrl;
}

