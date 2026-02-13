package com.example.sovereigncurrency;

public class PendingAction {
    private final PendingActionType type;
    private final String currencyKey;

    public PendingAction(PendingActionType type, String currencyKey) {
        this.type = type;
        this.currencyKey = currencyKey;
    }

    public PendingActionType getType() {
        return type;
    }

    public String getCurrencyKey() {
        return currencyKey;
    }
}
