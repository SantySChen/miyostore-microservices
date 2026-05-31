package com.miyostore.productservice.service.impl;

import com.miyostore.common.exception.ResourceNotFoundException;
import com.miyostore.productservice.dto.BannerRequest;
import com.miyostore.productservice.dto.BannerResponse;
import com.miyostore.productservice.dto.PresignedUrlResponse;
import com.miyostore.productservice.entity.Banner;
import com.miyostore.productservice.repository.BannerRepository;
import com.miyostore.productservice.service.BannerService;
import com.miyostore.productservice.service.R2Service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BannerServiceImpl implements BannerService {

    private final BannerRepository bannerRepository;
    private final R2Service r2Service;

    @Override
    public List<BannerResponse> getBanners() {
        return bannerRepository.findAllByOrderByCreatedAtDesc()
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    public BannerResponse getBannerById(String id) {
        return toResponse(getEntity(id));
    }

    @Override
    public PresignedUrlResponse getUploadUrl(String fileName, String contentType) {
        return r2Service.generateUploadUrl(fileName, contentType);
    }

    @Override
    public BannerResponse createBanner(BannerRequest request) {
        Banner banner = Banner.builder()
                .imageUrl(request.getImageUrl())
                .build();
        return toResponse(bannerRepository.save(banner));
    }

    @Override
    public BannerResponse updateBanner(String id, BannerRequest request) {
        Banner banner = getEntity(id);
        if (request.getImageUrl() != null) banner.setImageUrl(request.getImageUrl());
        return toResponse(bannerRepository.save(banner));
    }

    @Override
    public void deleteBanner(String id) {
        Banner banner = getEntity(id);
        r2Service.deleteByPublicUrl(banner.getImageUrl());
        bannerRepository.delete(banner);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Banner getEntity(String id) {
        return bannerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Banner", id));
    }

    private BannerResponse toResponse(Banner b) {
        BannerResponse r = new BannerResponse();
        r.setId(b.getId());
        r.setImageUrl(b.getImageUrl());
        r.setCreatedAt(b.getCreatedAt());
        r.setUpdatedAt(b.getUpdatedAt());
        return r;
    }
}



