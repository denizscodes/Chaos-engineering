package com.caraopt.common.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.util.List;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class CompensateStockRequest {
    private String orderId;
    private List<ReserveStockRequest.Item> items;

    public CompensateStockRequest() {}

    public CompensateStockRequest(String orderId, List<ReserveStockRequest.Item> items) {
        this.orderId = orderId;
        this.items = items;
    }

    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }
    public List<ReserveStockRequest.Item> getItems() { return items; }
    public void setItems(List<ReserveStockRequest.Item> items) { this.items = items; }
}
