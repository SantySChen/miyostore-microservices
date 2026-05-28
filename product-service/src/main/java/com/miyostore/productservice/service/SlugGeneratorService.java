package com.miyostore.productservice.service;

/**
 * Generates URL-friendly English slugs from Chinese (or mixed) text.
 */
public interface SlugGeneratorService {

    /**
     * Translates the input text to English and converts it to a slug.
     *
     * @param name category name (may be Chinese)
     * @return lowercase hyphen-separated English slug, e.g. "mobile-phones"
     */
    String generateSlug(String name);
}

