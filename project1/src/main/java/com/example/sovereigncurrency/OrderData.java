package com.example.sovereigncurrency;

import java.util.UUID;

public class OrderData {
    private final long id;
    private final String currencyKey;
    private final UUID seller;
    private final double amount;
    private final double price;
    private final long createdAt;

    public OrderData(long id, String currencyKey, UUID seller, double amount, double price, long createdAt) {
        this.id = id;
        this.currencyKey = currencyKey;
        this.seller = seller;
        this.amount = amount;
        this.price = price;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public String getCurrencyKey() {
        return currencyKey;
    }

    public UUID getSeller() {
        return seller;
    }

    public double getAmount() {
        return amount;
    }

    public double getPrice() {
        return price;
    }

    public long getCreatedAt() {
        return createdAt;
    }
}
