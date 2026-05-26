package com.miyostore.productservice.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Represents a product category with support for multi-level hierarchy.
 * e.g. 服装(level 1) → 上衣(level 2) → T恤(level 3)
 */
@Document(collection = "categories")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Category {

    @Id
    private String id;

    @Indexed
    private String name;

    // URL-friendly name e.g. "tshirts"
    @Indexed(unique = true)
    private String slug;

    // null means top-level category
    private String parentId;

    // 1 = top level, 2 = second level, 3 = third level
    private Integer level;

    @Builder.Default
    private Boolean active = true;
}
