package com.miyostore.productservice.controller;

import com.miyostore.common.response.ApiResponse;
import com.miyostore.productservice.dto.PresignedUrlRequest;
import com.miyostore.productservice.dto.PresignedUrlResponse;
import com.miyostore.productservice.service.R2Service;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Provides presigned R2 upload URLs for product images.
 *
 * Flow:
 *   1. Admin calls POST /api/images/presigned-url  →  gets { uploadUrl, publicUrl }
 *   2. Frontend PUTs the image binary directly to uploadUrl (no auth header)
 *   3. Frontend saves publicUrl in ProductRequest.images / sku.imageUrls
 */
@RestController
@RequestMapping("/api/images")
@RequiredArgsConstructor
public class ImageController {

    private final R2Service r2Service;

    @PostMapping("/presigned-url")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PresignedUrlResponse> getPresignedUrl(
            @Valid @RequestBody PresignedUrlRequest request) {
        PresignedUrlResponse response = r2Service.generateUploadUrl(
                request.getFileName(), request.getContentType());
        return ApiResponse.ok(response);
    }
}

