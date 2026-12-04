package io.github.lijinhong11.mittelrandomevents.data;

import io.github.lijinhong11.mittellib.utils.components.ComponentUtils;
import io.github.lijinhong11.mittelrandomevents.MittelRandomEvents;
import io.github.lijinhong11.mittelrandomevents.api.action.ActionType;
import io.github.lijinhong11.mittelrandomevents.api.action.EventAction;
import io.github.lijinhong11.mittelrandomevents.api.condition.EventCondition;
import io.github.lijinhong11.mittelrandomevents.api.event.ParameterContainer;
import io.github.lijinhong11.mittelrandomevents.api.event.RandomEvent;
import io.github.lijinhong11.mittelrandomevents.api.event.RandomEventManager;
import io.github.lijinhong11.mittelrandomevents.utils.RegistryUtils;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Reads and saves {@link RandomEvent} objects from {@code data/events.yml}.
 */
public final class RandomEventDataManager extends AbstractYamlDataManager<RandomEvent> {
    private final RandomEventManager eventManager;

    private final Map<String, ReservedEntries> reserved = new LinkedHashMap<>();

    public RandomEventDataManager(RandomEventManager eventManager) {
        super("data/events.yml");
        this.eventManager = eventManager;
        loadData();
    }

    private void loadData() {
        for (RandomEvent event : loadAll()) {
            eventManager.register(event);
        }
    }

    @Override
    protected RandomEvent read(ConfigurationSection section) {
        String eventId = section.getName();
        List<Map<?, ?>> rawActions = section.getMapList("start-actions");
        if (rawActions.isEmpty()) {
            rawActions = section.getMapList("actions");
        }
        List<ReservedEntry> unsupportedActions = new ArrayList<>();
        List<ReservedEntry> unsupportedEndActions = new ArrayList<>();
        List<EventAction> actions = readActions(eventId, rawActions, unsupportedActions);
        List<EventAction> endActions = readActions(eventId, section.getMapList("end-actions"), unsupportedEndActions);
        RandomEvent event = new RandomEvent(eventId, actions, endActions);
        String displayName = section.getString("display-name");
        if (displayName != null) {
            event.setDisplayName(ComponentUtils.deserialize(displayName));
        }
        event.setEnabled(section.getBoolean("enabled", true));
        event.setDurationSeconds(section.getInt("duration-seconds", 0));
        event.setIcon(material(section.getString("icon"), event.getIcon()));
        List<EventCondition> conditions = new ArrayList<>();
        List<ReservedEntry> unsupportedConditions = new ArrayList<>();
        List<Map<?, ?>> rawConditions = section.getMapList("conditions");
        for (int index = 0; index < rawConditions.size(); index++) {
            Map<?, ?> rawCondition = rawConditions.get(index);
            Optional<EventCondition> condition = ConditionSerialization.decode(rawCondition, eventManager);
            if (condition.isPresent()) {
                conditions.add(condition.get());
            } else {
                unsupportedConditions.add(new ReservedEntry(index, copy(rawCondition)));
            }
        }
        event.setConditions(conditions);
        if (!unsupportedConditions.isEmpty() || !unsupportedActions.isEmpty() || !unsupportedEndActions.isEmpty()) {
            reserved.put(
                    eventId, new ReservedEntries(unsupportedConditions, unsupportedActions, unsupportedEndActions));
        }
        return event;
    }

    private List<EventAction> readActions(String eventId, List<Map<?, ?>> rawActions, List<ReservedEntry> unsupported) {
        List<EventAction> actions = new ArrayList<>();
        for (int index = 0; index < rawActions.size(); index++) {
            Map<?, ?> rawAction = rawActions.get(index);
            Object rawType = rawAction.get("type");
            String type = rawType == null ? "" : String.valueOf(rawType).trim();
            if (type.isEmpty()) {
                warn("Skipping action without a type in event " + eventId);
                unsupported.add(new ReservedEntry(index, copy(rawAction)));
                continue;
            }
            ActionType actionType = eventManager.getActionType(type).orElse(null);
            if (actionType == null) {
                warn("Skipping action with unknown type '" + type + "' in event " + eventId);
                unsupported.add(new ReservedEntry(index, copy(rawAction)));
                continue;
            }
            Map<String, Object> parameters = new LinkedHashMap<>();
            if (rawAction.get("parameters") instanceof Map<?, ?> map) {
                map.forEach((key, value) -> parameters.put(String.valueOf(key), value));
            }
            List<EventCondition> actionConditions = new ArrayList<>();
            boolean conditionsLoaded = true;
            if (rawAction.get("conditions") instanceof Iterable<?> rawConditions) {
                for (Object rawCondition : rawConditions) {
                    if (rawCondition instanceof Map<?, ?> map) {
                        Optional<EventCondition> condition = ConditionSerialization.decode(map, eventManager);
                        if (condition.isEmpty()) {
                            conditionsLoaded = false;
                            break;
                        }
                        actionConditions.add(condition.get());
                    }
                }
            }
            if (!conditionsLoaded) {
                warn("Skipping action '" + type + "' in event " + eventId
                        + " because one of its conditions could not be loaded");
                unsupported.add(new ReservedEntry(index, copy(rawAction)));
                continue;
            }
            actions.add(new EventAction(actionType, new ParameterContainer(parameters), actionConditions));
        }
        return actions;
    }

    private static void warn(String message) {
        MittelRandomEvents.getInstance().getLogger().warning(message);
    }

    @Override
    protected void write(ConfigurationSection section, RandomEvent event) {
        section.set("enabled", event.isEnabled());
        section.set("duration-seconds", event.durationSeconds());
        section.set("display-name", ComponentUtils.serialize(event.getDisplayName()));
        section.set("icon", event.getIcon().name());
        ReservedEntries extra = reserved.get(event.id());
        section.set(
                "conditions",
                merge(
                        event.conditions().stream()
                                .map(ConditionSerialization::encode)
                                .toList(),
                        extra == null ? List.of() : extra.conditions()));
        section.set(
                "start-actions",
                merge(encodeActions(event.actions()), extra == null ? List.of() : extra.startActions()));
        section.set(
                "end-actions",
                merge(encodeActions(event.endActions()), extra == null ? List.of() : extra.endActions()));
    }

    private static List<Map<String, Object>> encodeActions(List<EventAction> actions) {
        return actions.stream()
                .map(action -> {
                    Map<String, Object> values = new LinkedHashMap<>();
                    values.put("type", action.type().id());
                    values.put("parameters", action.parameters().asMap());
                    values.put(
                            "conditions",
                            action.conditions().stream()
                                    .map(ConditionSerialization::encode)
                                    .toList());
                    return values;
                })
                .toList();
    }

    @Override
    public void reloadData() {
        reserved.clear();
        eventManager.eventsRegistry().clear();
        reloadConfiguration();
        loadData();
    }

    @Override
    public void saveAndClose() {
        saveData();
    }

    public void saveData() {
        clearConfiguration();
        for (RandomEvent event : eventManager.events()) write(event.id(), event);
        saveConfiguration();
        reserved.keySet()
                .retainAll(eventManager.events().stream().map(RandomEvent::id).toList());
    }

    private static Map<String, Object> copy(Map<?, ?> raw) {
        Map<String, Object> values = new LinkedHashMap<>();
        raw.forEach((key, value) -> values.put(String.valueOf(key), value));
        return values;
    }

    private static List<Map<String, Object>> merge(
            List<Map<String, Object>> encoded, List<ReservedEntry> reservedEntries) {
        List<Map<String, Object>> result = new ArrayList<>(encoded);
        for (ReservedEntry entry : reservedEntries) {
            result.add(Math.min(entry.index(), result.size()), entry.value());
        }
        return result;
    }

    private record ReservedEntry(int index, Map<String, Object> value) {}

    private record ReservedEntries(
            List<ReservedEntry> conditions, List<ReservedEntry> startActions, List<ReservedEntry> endActions) {}

    private static Material material(String value, Material fallback) {
        if (value == null) {
            return fallback;
        }
        Material material = RegistryUtils.get(Registry.MATERIAL, value);
        return material == null ? fallback : material;
    }
}
