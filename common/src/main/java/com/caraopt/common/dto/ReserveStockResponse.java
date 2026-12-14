package com.caraopt.common.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.util.List;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ReserveStockResponse {
    private String orderId;
    private boolean success;
    private String message;
    private List<ReserveStockRequest.Item> reservedItems;

    public ReserveStockResponse() {}

    public ReserveStockResponse(String orderId, boolean success, String message, List<ReserveStockRequest.Item> reservedItems) {
        this.orderId = orderId;
        this.success = success;
        this.message = message;
        this.reservedItems = reservedItems;
    }

    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }
    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public List<ReserveStockRequest.Item> getReservedItems() { return reservedItems; }
    public void setReservedItems(List<ReserveStockRequest.Item> reservedItems) { this.reservedItems = reservedItems; }
}
