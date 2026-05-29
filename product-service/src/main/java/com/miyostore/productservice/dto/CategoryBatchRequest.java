package com.miyostore.productservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * Batch request for saving all pending category changes at once.
 * The frontend accumulates CREATE / RENAME / DELETE operations locally,
 * then submits them all in one call when the user clicks "Save".
 */
@Data
public class CategoryBatchRequest {

    @NotEmpty(message = "Operations list must not be empty")
    @Valid
    private List<Operation> operations;

    @Data
    public static class Operation {

        @NotNull(message = "Operation type is required")
        private OperationType type;

        // Required for CREATE
        private String name;
        private String parentId;
        private Integer level;

        // Required for RENAME and DELETE
        private String id;

        // Optional: override auto-generated slug on CREATE/RENAME
        private String slug;

        /**
         * Frontend-assigned temporary ID for newly created categories.
         * Used to resolve parent-child relationships within the same batch
         * (e.g. create level-1 "服装" with tempId="tmp-1", then create level-2
         * "上衣" with parentId="tmp-1" — the backend replaces "tmp-1" with the
         * real MongoDB ID after saving the parent).
         */
        private String tempId;
    }

    public enum OperationType {
        CREATE,
        RENAME,
        DELETE
    }
}

