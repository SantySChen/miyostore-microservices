package com.miyostore.productservice.controller;

import com.miyostore.common.response.ApiResponse;
import com.miyostore.productservice.dto.BannerRequest;
import com.miyostore.productservice.dto.BannerResponse;
import com.miyostore.productservice.dto.PresignedUrlRequest;
import com.miyostore.productservice.dto.PresignedUrlResponse;
import com.miyostore.productservice.service.BannerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Banner (home carousel) API.
 *
 * Upload flow:
 *   1. POST /api/banners/presigned-url  →  { uploadUrl, publicUrl }
 *   2. Frontend PUTs image binary to uploadUrl (direct to R2, no auth)
 *   3. POST /api/banners               →  { imageUrl: publicUrl }
 */
@RestController
@RequestMapping("/api/banners")
@RequiredArgsConstructor
public class BannerController {

    private final BannerService bannerService;

    // ── Public ────────────────────────────────────────────────────────────────

    @GetMapping
    public ApiResponse<List<BannerResponse>> getBanners() {
        return ApiResponse.ok(bannerService.getBanners());
    }

    @GetMapping("/{id}")
    public ApiResponse<BannerResponse> getBannerById(@PathVariable String id) {
        return ApiResponse.ok(bannerService.getBannerById(id));
    }

    // ── Admin ─────────────────────────────────────────────────────────────────

    /** Step 1: Get presigned R2 upload URL */
    @PostMapping("/presigned-url")
    public ApiResponse<PresignedUrlResponse> getPresignedUrl(
            @Valid @RequestBody PresignedUrlRequest request) {
        return ApiResponse.ok(bannerService.getUploadUrl(
                request.getFileName(), request.getContentType()));
    }

    /** Step 2: Save banner record after image is uploaded */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<BannerResponse> createBanner(@Valid @RequestBody BannerRequest request) {
        return ApiResponse.ok("Banner created", bannerService.createBanner(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<BannerResponse> updateBanner(
            @PathVariable String id, @RequestBody BannerRequest request) {
        return ApiResponse.ok("Banner updated", bannerService.updateBanner(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteBanner(@PathVariable String id) {
        bannerService.deleteBanner(id);
        return ApiResponse.ok("Banner deleted", null);
    }
}

