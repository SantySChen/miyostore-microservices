package com.miyostore.cartservice.client;

import com.miyostore.common.exception.BusinessException;
import com.miyostore.common.response.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class ProductServiceClientFallbackFactory implements FallbackFactory<ProductServiceClient> {

    @Override
    public ProductServiceClient create(Throwable cause) {
        log.error("Product service unavailable: {}", cause.getMessage());
        return new ProductServiceClient() {

            @Override
            public ApiResponse<ProductServiceClient.ProductResponse> getProductById(String id) {
                throw new BusinessException("Product service is currently unavailable");
            }

            @Override
            public ApiResponse<List<ProductServiceClient.ProductResponse>> getProductsByIds(List<String> ids) {
                // Return empty list — caller marks items as inStock: false
                return ApiResponse.ok(List.of());
            }
        };
    }
}
