package com.uipa.DataMonitoring.mqtt;

import java.time.ZonedDateTime;

public class ShipStatus {
    private String strCallSign;
    private boolean bConnected;
    private ZonedDateTime lastReceivedTime;
    private long lTimeAgoMinutes;

    // Constructor
    public ShipStatus(String strCallSign, boolean bConnected, ZonedDateTime lastReceivedTime, long lTimeAgoMinutes) {
        this.strCallSign = strCallSign;
        this.bConnected = bConnected;
        this.lastReceivedTime = lastReceivedTime;
        this.lTimeAgoMinutes = lTimeAgoMinutes;
    }

    // Getter
    public String getCallSign() {
        return strCallSign;
    }

    public boolean isConnected() {
        return bConnected;
    }

    public ZonedDateTime getLastReceivedTime() {
        return lastReceivedTime;
    }

    public long gettimeAgoMinutes() {
        return lTimeAgoMinutes;
    }

    // Setter
    public void setCallSign(String strCallSign) {
        this.strCallSign = strCallSign;
    }

    public void setConnected(boolean bConnected) {
        this.bConnected = bConnected;
    }

    public void setLastReceivedTime(ZonedDateTime lastReceivedTime) {
        this.lastReceivedTime = lastReceivedTime;
    }

    public void settimeAgoMinutes(long lTimeAgoMinutes) {
        this.lTimeAgoMinutes = lTimeAgoMinutes;
    }
}
