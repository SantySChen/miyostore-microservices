package com.miyostore.productservice.service;

import com.miyostore.productservice.dto.PresignedUrlResponse;

public interface R2Service {

    /**
     * Generates a presigned PUT URL for uploading an image to Cloudflare R2.
     *
     * @param fileName    original file name, e.g. "banner.jpg"
     * @param contentType MIME type, e.g. "image/jpeg"
     * @return uploadUrl (temporary) and publicUrl (permanent) pair
     */
    PresignedUrlResponse generateUploadUrl(String fileName, String contentType);
}

