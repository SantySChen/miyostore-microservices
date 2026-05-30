package com.miyostore.userservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SearchHistoryRequest {

    @NotBlank(message = "keyword is required")
    @Size(max = 100, message = "keyword must be 100 characters or fewer")
    private String keyword;
}

