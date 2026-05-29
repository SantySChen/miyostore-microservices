package com.miyostore.productservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * Returned to the frontend after generating a presigned R2 upload URL.
 * <p>
 * The frontend should:
 * 1. PUT the image binary to {@code uploadUrl} (directly to R2, no auth header needed)
 * 2. Save {@code publicUrl} as the image URL in the product
 */
@Data
@AllArgsConstructor
public class PresignedUrlResponse {

    /** Temporary presigned URL — PUT the file here directly from the browser. */
    private String uploadUrl;

    /** Permanent public URL — store this in MongoDB as the image URL. */
    private String publicUrl;
}

