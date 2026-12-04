package io.github.lijinhong11.mittelrandomevents.api.action;

import io.github.lijinhong11.mittelrandomevents.api.Localized;
import io.github.lijinhong11.mittelrandomevents.api.event.EventContext;
import java.util.Collection;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Describes one executable action type.
 *
 * <p>An action type is the extension point used by other plugins to add their own event
 * behavior. The type does not belong to one specific {@code RandomEvent}; it is registered once
 * and can then be referenced by many {@link EventAction} instances.
 *
 * <p>Implementations should keep {@link #id()} stable. Configuration files refer to this value,
 * so changing it is a breaking configuration change.
 *
 * <p>Actions belonging to one event are executed in their configured order. Every action receives
 * the same {@link EventContext} instance, so an action may update the context for later actions.
 * For example, a {@code select_players} action may call
 * {@link EventContext#setSelectedPlayers(Collection)}, after which a following action
 * can use {@link EventContext#getSelectedPlayers()}.
 */
public interface ActionType extends Localized {
    /**
     * Returns the unique identifier used to find this action type in the action type registry.
     *
     * @return the non-blank action type identifier
     */
    @NotNull String id();

    /**
     * Executes one configured action.
     *
     * <p>The {@code action} contains the type identifier and arbitrary configuration parameters.
     * The {@code context} provides the runtime environment of the event, including selected
     * players, selected worlds, shared data and the event manager.
     *
     * @param action the configured action instance to execute
     * @param context the runtime context in which the action is executed
     * @return the execution result, including an optional failure message for the trial executor or console;
     *         a failed result does not stop later actions unless the context is explicitly stopped
     * @throws RuntimeException if the action cannot be executed
     */
    @NotNull ActionResult execute(@NotNull EventAction action, @NotNull EventContext context);

    /**
     * Returns the display name of this action type.
     *
     * <p>Text provided by an implementation is used as-is. The default implementation falls back
     * to {@link #id()}.
     *
     * @param sender the audience, if relevant
     * @return the non-null display name component
     */
    @NotNull default Component displayName(@Nullable CommandSender sender) {
        return Component.text(id());
    }

    /**
     * Returns the description of this action type.
     *
     * @param sender the audience, if relevant
     * @return the description component
     */
    default Component description(@Nullable CommandSender sender) {
        return Component.empty();
    }

    /**
     * @return the material used as this action type's GUI icon
     */
    default Material icon() {
        return Material.COMMAND_BLOCK;
    }

    /**
     * Returns the parameter names supported by this action type.
     *
     * <p>This metadata is intended for configuration UIs and validation. It does not replace
     * runtime validation inside {@link #execute(EventAction, EventContext)}.
     *
     * @return supported parameter names
     */
    default Collection<String> parameterNames() {
        return List.of();
    }
}
