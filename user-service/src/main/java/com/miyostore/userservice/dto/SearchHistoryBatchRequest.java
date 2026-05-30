package com.miyostore.userservice.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * Used when the user logs in and merges localStorage history into the backend.
 */
@Data
public class SearchHistoryBatchRequest {

    @NotEmpty(message = "keywords must not be empty")
    private List<String> keywords;
}

