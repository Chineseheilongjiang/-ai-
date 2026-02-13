package com.example.sovereigncurrency;

public class CurrencyEntry {
    private final String currencyKey;
    private final String nationName;
    private final CurrencyData currency;

    public CurrencyEntry(String currencyKey, String nationName, CurrencyData currency) {
        this.currencyKey = currencyKey;
        this.nationName = nationName;
        this.currency = currency;
    }

    public String getCurrencyKey() {
        return currencyKey;
    }

    public String getNationName() {
        return nationName;
    }

    public CurrencyData getCurrency() {
        return currency;
    }
}