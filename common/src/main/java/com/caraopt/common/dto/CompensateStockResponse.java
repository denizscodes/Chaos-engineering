package com.caraopt.common.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.util.List;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class CompensateStockResponse {
    private String orderId;
    private boolean success;
    private List<ReserveStockRequest.Item> releasedItems;

    public CompensateStockResponse() {}

    public CompensateStockResponse(String orderId, boolean success, List<ReserveStockRequest.Item> releasedItems) {
        this.orderId = orderId;
        this.success = success;
        this.releasedItems = releasedItems;
    }

    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }
    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }
    public List<ReserveStockRequest.Item> getReleasedItems() { return releasedItems; }
    public void setReleasedItems(List<ReserveStockRequest.Item> releasedItems) { this.releasedItems = releasedItems; }
}
