package io.github.lijinhong11.mittelrandomevents.api.line;

import io.github.lijinhong11.mittellib.message.MessageReplacement;
import io.github.lijinhong11.mittellib.utils.random.WeightedRandomMap;
import io.github.lijinhong11.mittelrandomevents.MittelRandomEvents;
import io.github.lijinhong11.mittelrandomevents.api.action.ActionResult;
import io.github.lijinhong11.mittelrandomevents.api.action.EventAction;
import io.github.lijinhong11.mittelrandomevents.api.event.EventContext;
import io.github.lijinhong11.mittelrandomevents.api.event.RandomEvent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.Getter;
import lombok.Setter;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A timed collection of random events.
 *
 * <p>Each execution selects at most one compatible event from this line. The line owns event
 * weights and resolves every selected {@code EventAction} through the manager in the supplied
 * context. Scheduling the line itself is the responsibility of {@code TaskMaker}.
 */
public class RandomEventLine {
    @Getter
    private final @NotNull String id;

    private String cron;
    private final List<RandomEvent> events;
    private final WeightedRandomMap<String> weights = new WeightedRandomMap<>();
    private final RandomEvent emptyEvent;
    private boolean emptyEnabled;
    private double emptyWeight = 1.0D;
    private Component emptyDisplayName;
    private RandomEvent currentEvent;
    private EventContext currentContext;
    private long currentEventEndsAtMillis;
    private int successfulActions;
    private int failedActions;
    private int skippedActions;

    @Getter
    @Setter
    private Material icon = Material.PAPER;

    /**
     * Creates an event line without automatic scheduling until a Cron expression is set.
     *
     * @param id the stable line identifier
     * @param events the events initially available to this line
     * @throws IllegalArgumentException if the ID is invalid
     * @throws NullPointerException if the event collection is null
     */
    public RandomEventLine(@NotNull String id, Collection<RandomEvent> events) {
        if (!id.matches("[a-z0-9_-]+")) {
            throw new IllegalArgumentException("Line id must match [a-z0-9_-]+");
        }

        this.id = id;
        this.emptyEvent = RandomEvent.empty(id + "-empty");
        this.events = new ArrayList<>(Objects.requireNonNull(events, "events"));
        for (RandomEvent event : this.events) {
            Objects.requireNonNull(event, "events must not contain null");
            if (weights.containsKey(event.id())) {
                throw new IllegalArgumentException("Duplicate event id in line: " + event.id());
            }
            weights.put(event.id(), 1.0D);
        }
    }

    /**
     * Creates a line triggered by a Unix five-field Cron expression.
     *
     * @param id the stable line identifier
     * @param cron the Unix Cron expression, or {@code null} to disable automatic scheduling
     * @param events the events initially available to this line
     */
    public RandomEventLine(@NotNull String id, @Nullable String cron, Collection<RandomEvent> events) {
        this(id, events);
        setCron(cron);
    }

    /** @return the configured Cron expression, or {@code null} when automatic scheduling is disabled */
    public String cron() {
        return cron;
    }

    /**
     * Sets the Unix five-field Cron expression. Setting {@code null} disables Cron scheduling.
     * The expression is validated when the task is scheduled by MittelLib.
     */
    public void setCron(String cron) {
        String expression = cron == null ? null : cron.trim();
        if (expression != null && expression.isBlank()) {
            throw new IllegalArgumentException("Cron expression must not be blank");
        }
        this.cron = expression;
    }

    /**
     * Returns the stable line identifier.
     *
     * @return the line identifier
     */
    public String id() {
        return id;
    }

    public Material icon() {
        return icon;
    }

    /**
     * Returns the events currently attached to this line.
     *
     * @return an unmodifiable event list
     */
    public List<RandomEvent> events() {
        return Collections.unmodifiableList(events);
    }

    /**
     * Adds an event with a default weight of {@code 1.0} when it has no existing line weight.
     *
     * @param event the event to add
     */
    public void addEvent(RandomEvent event) {
        Objects.requireNonNull(event, "event");
        if (events.stream().anyMatch(existing -> existing.id().equals(event.id()))) {
            throw new IllegalArgumentException("Event id is already registered in this line: " + event.id());
        }
        events.add(event);
        weights.put(event.id(), 1.0D);
    }

    /**
     * Returns the single no-op event owned by this line.
     *
     * <p>The empty is created together with the line and never registered in the event registry,
     * so it cannot be selected by another line. When it is selected, its empty action list makes
     * the line perform no action.
     *
     * @return the line-owned empty event
     */
    public RandomEvent emptyEvent() {
        return emptyEvent;
    }

    /**
     * Checks whether the empty event takes part in this line's selection.
     *
     * @return {@code true} when the empty event is part of the line's event pool
     */
    public boolean isEmptyEnabled() {
        return emptyEnabled;
    }

    /**
     * Adds or removes the empty event from this line's event pool.
     *
     * @param emptyEnabled {@code true} to let the empty event compete with the other events
     */
    public void setEmptyEnabled(boolean emptyEnabled) {
        this.emptyEnabled = emptyEnabled;
    }

    /**
     * Returns the selection weight of the empty event in this line.
     *
     * @return the empty weight
     */
    public double emptyWeight() {
        return emptyWeight;
    }

    /**
     * Sets the selection weight of the empty event in this line.
     *
     * @param weight a finite, non-negative selection weight; zero disables the empty
     * @throws IllegalArgumentException if the weight is invalid
     */
    public void setEmptyWeight(double weight) {
        if (weight < 0.0D || !Double.isFinite(weight)) {
            throw new IllegalArgumentException("Weight must be finite and non-negative");
        }
        this.emptyWeight = weight;
    }

    /**
     * Returns the display name configured for this line's empty event.
     *
     * @return the configured display name, or {@code null} when the line uses the fallback text
     */
    public @Nullable Component emptyDisplayName() {
        return emptyDisplayName;
    }

    /**
     * Sets the display name used for this line's empty event.
     *
     * @param displayName the display name, or {@code null} to show the "nothing happens" text
     */
    public void setEmptyDisplayName(@Nullable Component displayName) {
        this.emptyDisplayName = displayName;
    }

    /**
     * Resolves the empty display name, falling back to the localized "nothing happens" text.
     *
     * @param sender the audience used to localize the fallback text, or {@code null} for console
     * @return the display name shown to the audience
     */
    public Component emptyDisplayName(@Nullable CommandSender sender) {
        if (emptyDisplayName != null) {
            return emptyDisplayName;
        }
        return MittelRandomEvents.getInstance()
                .getLanguageManager()
                .getMsgComponent(sender == null ? Bukkit.getConsoleSender() : sender, "mre.line.empty");
    }

    /**
     * Removes an event and its line-specific weight.
     *
     * @param event the event to remove
     */
    public void removeEvent(RandomEvent event) {
        events.remove(event);
        weights.remove(event.id());
    }

    /**
     * Sets the event weight for this line only.
     *
     * @param event an event already attached to this line
     * @param weight a finite, non-negative selection weight; zero disables selection in this line
     * @throws IllegalArgumentException if the event is not attached or the weight is invalid
     */
    public void setWeight(RandomEvent event, double weight) {
        if (!events.contains(event)) {
            throw new IllegalArgumentException("Event is not registered in this line: " + event.id());
        }
        if (weight < 0.0D || !Double.isFinite(weight)) {
            throw new IllegalArgumentException("Weight must be finite and non-negative");
        }
        if (weight == 0.0D) {
            weights.remove(event.id());
        } else {
            weights.put(event.id(), weight);
        }
    }

    /**
     * Returns the weight assigned to an event in this line.
     *
     * @param event the event to inspect
     * @return the configured weight, or zero when the event is not attached
     */
    public double weightOf(RandomEvent event) {
        return weights.getWeight(event.id());
    }

    /**
     * Selects one compatible event using the weights stored by this line.
     *
     * @param context the runtime context used for conditions and randomness
     * @return the selected event, or empty when no eligible event has a positive weight
     */
    public Optional<RandomEvent> select(EventContext context) {
        Objects.requireNonNull(context, "context");
        WeightedRandomMap<String> candidates = new WeightedRandomMap<>();
        for (RandomEvent event : events) {
            double weight = weightOf(event);
            if (weight > 0.0D && event.isCompatible(context)) {
                candidates.put(event.id(), weight);
            }
        }
        if (emptyEnabled && emptyWeight > 0.0D) {
            candidates.put(emptyEvent.id(), emptyWeight);
        }
        if (candidates.isEmpty()) {
            return Optional.empty();
        }

        String selectedId = candidates.randomOne();
        if (selectedId.equals(emptyEvent.id())) {
            return Optional.of(emptyEvent);
        }
        return events.stream().filter(event -> event.id().equals(selectedId)).findFirst();
    }

    /**
     * Selects and executes one event.
     *
     * @param context the runtime context passed to action types
     * @return the event that was selected and executed, or empty when no event was eligible
     * @throws IllegalArgumentException if a selected action references an unknown action type
     * @throws RuntimeException if an action type fails during execution
     */
    public synchronized Optional<RandomEvent> execute(EventContext context) {
        Objects.requireNonNull(context, "context");
        long now = System.currentTimeMillis();
        if (currentEvent != null) {
            if (now < currentEventEndsAtMillis) {
                if (context.isTrialRun()) {
                    sendExecutionMessage(context, "mre.event.execution.running");
                }
                return Optional.of(currentEvent);
            }
            finish(currentContext);
            return Optional.empty();
        }
        Optional<RandomEvent> selected = select(context);
        if (selected.isEmpty() && context.isTrialRun()) {
            sendExecutionMessage(context, "mre.event.execution.no_event");
        }
        selected.ifPresent(event -> {
            currentEvent = event;
            currentContext = context;
            successfulActions = 0;
            failedActions = 0;
            skippedActions = 0;
            context.resetExecutionControl();
            currentEventEndsAtMillis = now + event.durationSeconds() * 1000L;
            executeActions(event.actions(), context);
            if (event.durationSeconds() <= 0) {
                finish(context);
            }
        });
        return selected;
    }

    /**
     * Finishes an elapsed event started with this exact context and sends its execution summary.
     * Calls for an older execution have no effect.
     */
    public synchronized void finish(EventContext context) {
        if (currentEvent == null
                || currentContext != context
                || System.currentTimeMillis() < currentEventEndsAtMillis) {
            return;
        }
        try {
            context.resetExecutionControl();
            executeActions(currentEvent.endActions(), context);
            CommandSender executor = context.trialExecutor();
            if (executor != null || MittelRandomEvents.getInstance().isLogCronExecutions()) {
                MittelRandomEvents.getInstance()
                        .getLanguageManager()
                        .sendMessages(
                                executor == null ? Bukkit.getConsoleSender() : executor,
                                "mre.event.execution.summary",
                                MessageReplacement.replace("%line%", id),
                                MessageReplacement.replace("%event%", currentEvent.id()),
                                MessageReplacement.replace("%success%", String.valueOf(successfulActions)),
                                MessageReplacement.replace("%failed%", String.valueOf(failedActions)),
                                MessageReplacement.replace("%skipped%", String.valueOf(skippedActions)));
            }
        } finally {
            currentEvent = null;
            currentContext = null;
            currentEventEndsAtMillis = 0L;
        }
    }

    public synchronized RandomEvent currentEvent() {
        return currentEvent;
    }

    private void executeActions(List<EventAction> actions, EventContext context) {
        for (int index = 0; index < actions.size(); index++) {
            if (context.isStopped()) {
                skippedActions += actions.size() - index;
                break;
            }
            EventAction action = actions.get(index);
            if (context.consumeSkipNext()) {
                skippedActions++;
                continue;
            }
            if (!action.conditions().stream().allMatch(condition -> condition.test(context))) {
                skippedActions++;
                continue;
            }
            execute(action, context);
        }
    }

    private void execute(EventAction action, EventContext context) {
        // All actions receive this same context, allowing earlier actions to prepare later ones.
        ActionResult result = Objects.requireNonNull(action.type().execute(action, context), "action result");
        if (result.isSuccessful()) {
            successfulActions++;
        } else {
            failedActions++;
        }
        CommandSender executor = context.trialExecutor();
        result.sendMessage(executor == null ? Bukkit.getConsoleSender() : executor);
    }

    private void sendExecutionMessage(EventContext context, String key) {
        CommandSender executor = context.trialExecutor();
        MittelRandomEvents.getInstance()
                .getLanguageManager()
                .sendMessage(
                        executor == null ? Bukkit.getConsoleSender() : executor,
                        key,
                        MessageReplacement.replace("%line%", id));
    }
}
