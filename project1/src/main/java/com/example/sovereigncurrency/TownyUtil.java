package com.example.sovereigncurrency;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import org.bukkit.entity.Player;

public final class TownyUtil {
    private TownyUtil() {
    }

    public static Nation getNation(Player player) {
        return TownyAPI.getInstance().getNation(player);
    }

    public static Resident getResident(Player player) {
        return TownyAPI.getInstance().getResident(player);
    }

    public static boolean isLeaderOrAssistant(Player player) {
        Resident resident = getResident(player);
        if (resident == null) {
            return false;
        }
        Nation nation = resident.getNationOrNull();
        if (nation == null) {
            return false;
        }
        return nation.getKing().equals(resident) || nation.hasAssistant(resident);
    }
}
