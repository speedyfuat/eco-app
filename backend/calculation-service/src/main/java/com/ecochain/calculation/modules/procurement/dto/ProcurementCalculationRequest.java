package com.ecochain.calculation.modules.procurement.dto;

import java.math.BigDecimal;

public class ProcurementCalculationRequest {

    private BigDecimal spend_amount;
    private String currency;
    private String category;

    public ProcurementCalculationRequest() {
    }

    public ProcurementCalculationRequest(BigDecimal spend_amount, String currency, String category) {
        this.spend_amount = spend_amount;
        this.currency = currency;
        this.category = category;
    }

    public BigDecimal getSpend_amount() {
        return spend_amount;
    }

    public void setSpend_amount(BigDecimal spend_amount) {
        this.spend_amount = spend_amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }
}
