package com.caraopt.common.model;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class StockItem {
    private String productId;
    private int availableQty;
    private int reservedQty;

    public StockItem() {}

    public StockItem(String productId, int availableQty, int reservedQty) {
        this.productId = productId;
        this.availableQty = availableQty;
        this.reservedQty = reservedQty;
    }

    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }

    public int getAvailableQty() { return availableQty; }
    public void setAvailableQty(int availableQty) { this.availableQty = availableQty; }

    public int getReservedQty() { return reservedQty; }
    public void setReservedQty(int reservedQty) { this.reservedQty = reservedQty; }
}
