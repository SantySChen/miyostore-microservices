package com.miyostore.orderservice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * OrderItem entity stored in PostgreSQL.
 * Contains price and product info snapshots at the time of order.
 */
@Entity
@Table(name = "order_items")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(nullable = false)
    private String productId;

    // Snapshot at time of order
    @Column(nullable = false)
    private String productName;

    @Column(nullable = false)
    private String skuId;

    // Snapshot of SKU attributes e.g. {"颜色":"红色","尺寸":"S"}
    @ElementCollection
    @CollectionTable(name = "order_item_attributes",
            joinColumns = @JoinColumn(name = "order_item_id"))
    @MapKeyColumn(name = "attr_key")
    @Column(name = "attr_value")
    private Map<String, String> skuAttributes;

    // Price snapshot at time of order
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @ElementCollection
    @CollectionTable(name = "order_item_external_urls",
            joinColumns = @JoinColumn(name = "order_item_id"))
    @Column(name = "external_url", columnDefinition = "TEXT")
    private List<String> externalUrls;
}
