package com.miyostore.orderservice.messaging;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.math.BigDecimal;
import java.util.List;

/**
 * Internal Spring ApplicationEvent published when an order is saved.
 * Handled by OrderPostCommitHandler AFTER the DB transaction commits.
 * This ensures side effects (clear cart, send email) never cause a DB rollback.
 */
@Getter
public class OrderCreatedApplicationEvent extends ApplicationEvent {

    private final Long orderId;
    private final Long userId;
    private final String userEmail;
    private final BigDecimal totalAmount;
    private final String shippingAddress;
    private final String contactName;
    private final String phoneCountryCode;
    private final String phoneNumber;
    private final List<ItemSnapshot> items;

    public OrderCreatedApplicationEvent(Object source,
                                        Long orderId,
                                        Long userId,
                                        String userEmail,
                                        BigDecimal totalAmount,
                                        String shippingAddress,
                                        String contactName,
                                        String phoneCountryCode,
                                        String phoneNumber,
                                        List<ItemSnapshot> items) {
        super(source);
        this.orderId = orderId;
        this.userId = userId;
        this.userEmail = userEmail;
        this.totalAmount = totalAmount;
        this.shippingAddress = shippingAddress;
        this.contactName = contactName;
        this.phoneCountryCode = phoneCountryCode;
        this.phoneNumber = phoneNumber;
        this.items = items;
    }

    /** Plain-value snapshot of an order item — no JPA entity references. */
    public record ItemSnapshot(String productName, Integer quantity, BigDecimal subtotal) {}
}

