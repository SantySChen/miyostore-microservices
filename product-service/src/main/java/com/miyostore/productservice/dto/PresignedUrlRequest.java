package com.miyostore.productservice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Request body for generating a presigned R2 upload URL.
 */
@Data
public class PresignedUrlRequest {

    @NotBlank(message = "fileName is required")
    private String fileName;

    @NotBlank(message = "contentType is required")
    private String contentType;
}

