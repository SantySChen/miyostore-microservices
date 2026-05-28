package com.miyostore.productservice.service.impl;

import com.miyostore.productservice.service.SlugGeneratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

/**
 * Translates Chinese text to English via the MyMemory free API,
 * then normalises the result into a URL-friendly slug.
 *
 * MyMemory API: https://mymemory.translated.net/doc/spec.php
 * No API key required for up to 1 000 words/day.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SlugGeneratorServiceImpl implements SlugGeneratorService {

    private static final String MYMEMORY_URL = "https://api.mymemory.translated.net/get";

    private final RestTemplate restTemplate;

    @Override
    public String generateSlug(String name) {
        if (name == null || name.isBlank()) {
            return "";
        }

        String translated = translate(name);
        return toSlug(translated);
    }

    // ------------------------------------------------------------------ //
    //  Translation                                                         //
    // ------------------------------------------------------------------ //

    @SuppressWarnings("unchecked")
    private String translate(String text) {
        try {
            String url = UriComponentsBuilder.fromHttpUrl(MYMEMORY_URL)
                    .queryParam("q", text)
                    .queryParam("langpair", "zh-CN|en-US")
                    .build()
                    .toUriString();

            Map<String, Object> response = restTemplate.getForObject(url, Map.class);

            if (response != null && response.containsKey("responseData")) {
                Map<String, Object> data = (Map<String, Object>) response.get("responseData");
                String translated = (String) data.get("translatedText");
                if (translated != null && !translated.isBlank()) {
                    return translated;
                }
            }
        } catch (Exception e) {
            log.warn("Translation failed for '{}', falling back to original text. Error: {}", text, e.getMessage());
        }

        // Fallback: use the original text as-is (will produce a non-English but valid slug)
        return text;
    }

    // ------------------------------------------------------------------ //
    //  Slug formatting                                                     //
    // ------------------------------------------------------------------ //

    /**
     * Converts an English string to a URL slug.
     * "Mobile Phones & Tablets" -> "mobile-phones-tablets"
     */
    private String toSlug(String text) {
        return text.toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
    }
}

