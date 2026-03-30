package com.kosk.fujitsu.delivery;

/**
 * Simple DTO returned by the delivery fee API.
 *
 * Contains a detailed breakdown of fees: base fee, per-weather surcharges and the final total. 
 */
public class DeliveryFeeResponse {
    private double baseFee;
    private double atef;
    private double wsef;
    private double wpef;
    private double totalFee;
    private String currency;
    private String message;

    public DeliveryFeeResponse() {}

    public DeliveryFeeResponse(double baseFee, double atef, double wsef, double wpef, double totalFee, String currency, String message) {
        this.baseFee = baseFee;
        this.atef = atef;
        this.wsef = wsef;
        this.wpef = wpef;
        this.totalFee = totalFee;
        this.currency = currency;
        this.message = message;
    }

    public double getBaseFee() { return baseFee; }
    public void setBaseFee(double baseFee) { this.baseFee = baseFee; }

    public double getAtef() { return atef; }
    public void setAtef(double atef) { this.atef = atef; }

    public double getWsef() { return wsef; }
    public void setWsef(double wsef) { this.wsef = wsef; }

    public double getWpef() { return wpef; }
    public void setWpef(double wpef) { this.wpef = wpef; }

    public double getTotalFee() { return totalFee; }
    public void setTotalFee(double totalFee) { this.totalFee = totalFee; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
