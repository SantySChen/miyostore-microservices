package com.miyostore.productservice.service;

import com.miyostore.productservice.dto.BannerRequest;
import com.miyostore.productservice.dto.BannerResponse;
import com.miyostore.productservice.dto.PresignedUrlResponse;

import java.util.List;

public interface BannerService {

    /** All banners ordered by newest first. */
    List<BannerResponse> getBanners();

    BannerResponse getBannerById(String id);

    /** Step 1: Get a presigned R2 upload URL for the banner image. */
    PresignedUrlResponse getUploadUrl(String fileName, String contentType);

    /** Step 2: Save the banner record (imageUrl = R2 public URL from step 1). */
    BannerResponse createBanner(BannerRequest request);

    BannerResponse updateBanner(String id, BannerRequest request);

    void deleteBanner(String id);
}
