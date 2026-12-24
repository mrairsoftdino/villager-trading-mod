package de.handel;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** Markierungen: Server -> Villager-UUID -> Trades. */
public final class Store {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("villagerhandel.json");
    private static Map<String, Map<String, Set<String>>> data = new HashMap<>();

    public static void load() {
        if (!Files.exists(FILE)) return;
        try {
            Map<String, Map<String, Set<String>>> read = new Gson().fromJson(Files.readString(FILE),
                    new TypeToken<Map<String, Map<String, Set<String>>>>() {}.getType());
            if (read != null) data = read;
        } catch (Exception e) {
            System.err.println("[villagerhandel] Konnte Markierungen nicht laden: " + e);
        }
    }

    public static Map<String, Set<String>> villagers() {
        var server = Minecraft.getInstance().getCurrentServer();
        return data.computeIfAbsent(server == null ? "local" : server.ip, k -> new HashMap<>());
    }

    /** @return true, wenn jetzt markiert */
    public static boolean toggle(String villager, String trade) {
        Set<String> set = villagers().computeIfAbsent(villager, k -> new HashSet<>());
        boolean added = set.add(trade);
        if (!added) set.remove(trade);
        if (set.isEmpty()) villagers().remove(villager);
        try {
            Files.writeString(FILE, new Gson().toJson(data));
        } catch (IOException e) {
            System.err.println("[villagerhandel] Konnte nicht speichern: " + e);
        }
        return added;
    }

    public static boolean marked(String villager, String trade) {
        return villagers().getOrDefault(villager, Set.of()).contains(trade);
    }

    /** Alle markierten Trades mit Anzahl Villager. */
    public static Map<String, Integer> summary() {
        Map<String, Integer> out = new TreeMap<>();
        villagers().values().forEach(set -> set.forEach(t -> out.merge(t, 1, Integer::sum)));
        return out;
    }
}
