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

    /**
     * Deletes an object from R2 by its public URL.
     * Extracts the key from the URL automatically.
     *
     * @param publicUrl the permanent public URL returned by generateUploadUrl
     */
    void deleteByPublicUrl(String publicUrl);
}

