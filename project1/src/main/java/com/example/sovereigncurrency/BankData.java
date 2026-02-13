package com.example.sovereigncurrency;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BankData {
    private final String nationName;
    private int points;
    private final Map<String, CurrencyData> currencies = new HashMap<>();
    private final Map<String, Double> bankBalances = new HashMap<>();
    private final Map<String, List<OrderData>> orders = new HashMap<>();

    public BankData(String nationName) {
        this.nationName = nationName;
    }

    public String getNationName() {
        return nationName;
    }

    public int getPoints() {
        return points;
    }

    public void setPoints(int points) {
        this.points = points;
    }

    public void addPoints(int points) {
        this.points += points;
    }

    public Map<String, CurrencyData> getCurrencies() {
        return currencies;
    }

    public CurrencyData getCurrency(String currencyKey) {
        return currencies.get(currencyKey);
    }

    public void addCurrency(String currencyKey, CurrencyData currency) {
        currencies.put(currencyKey, currency);
    }

    public double getBankBalance(String currencyKey) {
        return bankBalances.getOrDefault(currencyKey, 0.0);
    }

    public void setBankBalance(String currencyKey, double amount) {
        bankBalances.put(currencyKey, amount);
    }

    public Map<String, Double> getBankBalances() {
        return bankBalances;
    }

    public List<OrderData> getOrders(String currencyKey) {
        return orders.computeIfAbsent(currencyKey, key -> new ArrayList<>());
    }

    public Map<String, List<OrderData>> getOrdersByCurrency() {
        return orders;
    }
}
