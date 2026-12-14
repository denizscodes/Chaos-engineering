package com.caraopt.common.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class FaultConfig {
    private Boolean forceTimeout;
    private Boolean forceFailure;
    private Double delaySeconds;
    private Boolean serviceUnavailable;

    public FaultConfig() {}

    public Boolean getForceTimeout() { return forceTimeout; }
    public void setForceTimeout(Boolean forceTimeout) { this.forceTimeout = forceTimeout; }
    public Boolean getForceFailure() { return forceFailure; }
    public void setForceFailure(Boolean forceFailure) { this.forceFailure = forceFailure; }
    public Double getDelaySeconds() { return delaySeconds; }
    public void setDelaySeconds(Double delaySeconds) { this.delaySeconds = delaySeconds; }
    public Boolean getServiceUnavailable() { return serviceUnavailable; }
    public void setServiceUnavailable(Boolean serviceUnavailable) { this.serviceUnavailable = serviceUnavailable; }
}
