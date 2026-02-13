package com.example.sovereigncurrency;

import com.palmergames.bukkit.towny.objects.Town;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;

public class CurrencyManager {
    private final Map<Town, Currency> townCurrencies = new HashMap<>();

    public Currency getCurrency(Town town) {
        return townCurrencies.get(town);
    }

    public void setCurrency(Town town, Currency currency) {
        townCurrencies.put(town, currency);
    }

    public void setExchangeRate(Town town, double rate) {
        Currency currency = townCurrencies.get(town);
        if (currency != null) {
            currency.setExchangeRate(rate);
        }
    }
}
