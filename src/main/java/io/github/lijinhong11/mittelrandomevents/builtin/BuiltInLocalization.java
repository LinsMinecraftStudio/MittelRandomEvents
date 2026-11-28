package io.github.lijinhong11.mittelrandomevents.builtin;

import io.github.lijinhong11.mittellib.utils.components.ComponentUtils;
import io.github.lijinhong11.mittelrandomevents.MittelRandomEvents;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.Nullable;

/**
 * Resolves the display text of a built-in definition from the language file.
 *
 * <p>Language entries are addressed by the definition's own identifier, for example
 * {@code mre.action.<id>.name} or {@code mre.condition.<type>.description}. When the key is
 * missing, the caller-provided identifier is shown instead of the raw key.
 */
final class BuiltInLocalization {
    private BuiltInLocalization() {}

    /**
     * Looks up a language entry.
     *
     * @param sender the audience, if relevant
     * @param key the language key
     * @param fallback the non-null identifier to show when the key is missing
     * @return the localized component, or the fallback identifier
     */
    static Component get(@Nullable CommandSender sender, String key, String fallback) {
        String localized = MittelRandomEvents.getInstance().getLanguageManager().getMsg(sender, key);
        return key.equals(localized) ? Component.text(fallback) : ComponentUtils.deserialize(localized);
    }
}
