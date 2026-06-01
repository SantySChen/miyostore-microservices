package com.miyostore.orderservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * Request body for placing a new order.
 * Cart items are fetched automatically from cart-service.
 */
@Data
public class CreateOrderRequest {

    @NotBlank(message = "Shipping address is required")
    private String shippingAddress;

    /** 收件联系人姓名 */
    @NotBlank(message = "Contact name is required")
    private String contactName;

    /**
     * 国家/地区电话区号，例如 +1（美国）、+86（中国大陆）。
     * 格式：以 + 开头，后跟 1~4 位数字。
     */
    @NotBlank(message = "Phone country code is required")
    @Pattern(regexp = "^\\+[0-9]{1,4}$", message = "Invalid phone country code, e.g. +1 or +86")
    private String phoneCountryCode;

    /** 联系电话（不含区号），例如 4155552671 */
    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[0-9\\-\\s]{5,20}$", message = "Invalid phone number")
    private String phoneNumber;
}