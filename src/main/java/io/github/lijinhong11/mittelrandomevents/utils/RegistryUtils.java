package io.github.lijinhong11.mittelrandomevents.utils;

import java.util.Locale;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.jetbrains.annotations.Nullable;

/**
 * Helpers for resolving Bukkit registry-backed values from configuration strings.
 */
public final class RegistryUtils {
    private RegistryUtils() {}

    public static <T extends Keyed> @Nullable T get(Registry<T> registry, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.contains(":") ? value : "minecraft:" + value.toLowerCase(Locale.ROOT);
        NamespacedKey key = NamespacedKey.fromString(normalized);
        return key == null ? null : registry.get(key);
    }
}
