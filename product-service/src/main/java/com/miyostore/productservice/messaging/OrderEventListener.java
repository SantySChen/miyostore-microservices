package com.miyostore.productservice.messaging;

import com.miyostore.common.event.OrderCompletedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

/**
 * Listens for order.completed events from RabbitMQ.
 * Increments skus[].sold by the ordered quantity for each matching SKU.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventListener {

    private final MongoTemplate mongoTemplate;

    @RabbitListener(queues = RabbitMQConfig.QUEUE_ORDER_COMPLETED)
    public void handleOrderCompleted(OrderCompletedEvent event) {
        log.info("Received OrderCompletedEvent for orderId={}, items={}",
                event.getOrderId(), event.getItems() == null ? 0 : event.getItems().size());

        if (event.getItems() == null || event.getItems().isEmpty()) {
            return;
        }

        for (OrderCompletedEvent.OrderItemDetail item : event.getItems()) {
            try {
                // Atomically increment skus.$.sold where skuId matches
                Query query = new Query(
                        Criteria.where("_id").is(item.getProductId())
                                .and("skus.skuId").is(item.getSkuId())
                );
                Update update = new Update().inc("skus.$.sold", item.getQuantity());
                mongoTemplate.updateFirst(query, update, "products");

                log.debug("Updated sold count for productId={}, skuId={}, qty={}",
                        item.getProductId(), item.getSkuId(), item.getQuantity());
            } catch (Exception e) {
                log.error("Failed to update sold count for productId={}, skuId={}: {}",
                        item.getProductId(), item.getSkuId(), e.getMessage());
            }
        }

        log.info("Finished updating sold counts for orderId={}", event.getOrderId());
    }
}

