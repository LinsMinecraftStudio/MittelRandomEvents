package io.github.lijinhong11.mittelrandomevents.api.event;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A predicate that determines whether an event may be selected in a runtime context.
 *
 * <p>Conditions are evaluated by {@code RandomEventLine} before weight selection. A condition
 * should not execute the event or mutate unrelated server state.
 *
 * <p>Like {@link io.github.lijinhong11.mittelrandomevents.api.action.ActionType}, display
 * components are resolved for a specific audience and may be overridden by implementations.
 */
public interface EventCondition {
    /**
     * Returns the serialized condition type, which also identifies this condition in
     * {@code mre.condition.<type>.*} language entries.
     *
     * <p>Every condition must provide its own non-null type so display text and serialization
     * never fall back to a missing identifier.
     *
     * @return the non-null condition type
     */
    @NotNull String type();

    /**
     * Returns the display name of this condition.
     *
     * <p>Text provided by an implementation is used as-is. The default implementation falls back
     * to {@link #type()}.
     *
     * @param sender the audience, if relevant
     * @return the non-null display name component
     */
    @NotNull default Component displayName(@Nullable CommandSender sender) {
        return Component.text(type());
    }

    /**
     * @param sender the audience, if relevant
     * @return the direct description component
     */
    default Component description(@Nullable CommandSender sender) {
        return Component.empty();
    }

    /**
     * @return the material used as this condition's GUI icon
     */
    default Material icon() {
        return Material.COMPARATOR;
    }

    /**
     * Returns the parameter names supported by this condition.
     *
     * @return supported parameter names
     */
    default Collection<String> parameterNames() {
        return List.of();
    }

    /**
     * Returns the serialized condition parameters.
     *
     * @return immutable condition parameters
     */
    default Map<String, Object> parameters() {
        return Map.of();
    }
    /**
     * Tests this condition against the current event context.
     *
     * @param context the context used for the condition check
     * @return {@code true} when the event is eligible for selection
     */
    boolean test(EventContext context);
}
