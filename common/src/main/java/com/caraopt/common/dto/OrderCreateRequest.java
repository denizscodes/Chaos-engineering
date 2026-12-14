package com.caraopt.common.dto;

import com.caraopt.common.model.OrderItem;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.util.List;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class OrderCreateRequest {
    private String userId;
    private List<OrderItem> items;
    private String idempotencyKey;

    public OrderCreateRequest() {}

    public OrderCreateRequest(String userId, List<OrderItem> items, String idempotencyKey) {
        this.userId = userId;
        this.items = items;
        this.idempotencyKey = idempotencyKey;
    }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public List<OrderItem> getItems() { return items; }
    public void setItems(List<OrderItem> items) { this.items = items; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
}
