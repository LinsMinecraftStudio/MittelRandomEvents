package io.github.lijinhong11.mittelrandomevents.data;

import io.github.lijinhong11.mittellib.utils.components.ComponentUtils;
import io.github.lijinhong11.mittelrandomevents.MittelRandomEvents;
import io.github.lijinhong11.mittelrandomevents.api.event.RandomEvent;
import io.github.lijinhong11.mittelrandomevents.api.event.RandomEventManager;
import io.github.lijinhong11.mittelrandomevents.api.line.RandomEventLine;
import io.github.lijinhong11.mittelrandomevents.api.line.RandomEventLineManager;
import io.github.lijinhong11.mittelrandomevents.utils.RegistryUtils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Reads and saves {@link RandomEventLine} objects from {@code data/lines.yml}.
 */
public final class RandomEventLineDataManager extends AbstractYamlDataManager<RandomEventLine> {
    private final RandomEventManager eventManager;
    private final RandomEventLineManager lineManager;

    private final Map<String, Map<String, Object>> reservedEvents = new LinkedHashMap<>();

    public RandomEventLineDataManager(RandomEventManager eventManager, RandomEventLineManager lineManager) {
        super("data/lines.yml");
        this.eventManager = eventManager;
        this.lineManager = lineManager;
        loadData();
    }

    private void loadData() {
        for (RandomEventLine line : loadAll()) lineManager.register(line);
    }

    @Override
    protected RandomEventLine read(ConfigurationSection section) {
        if (section.contains("interval-seconds")) {
            section.set("interval-seconds", null);
        }
        List<RandomEvent> events = new ArrayList<>();
        Map<String, Double> configuredWeights = new LinkedHashMap<>();
        Double legacyEmptyWeight = null;
        ConfigurationSection eventSection = section.getConfigurationSection("events");
        if (eventSection != null) {
            for (String eventId : eventSection.getKeys(false)) {
                Object rawEntry = rawEntry(eventSection, eventId);
                double weight = eventSection.getDouble(eventId, 1.0D);
                if (eventSection.isConfigurationSection(eventId)) {
                    ConfigurationSection eventEntry = eventSection.getConfigurationSection(eventId);
                    if (eventEntry != null && isLegacyEmpty(eventEntry)) {
                        if (legacyEmptyWeight == null) {
                            legacyEmptyWeight = eventEntry.getDouble("weight", 1.0D);
                        }
                        continue;
                    }
                    if (eventEntry != null) {
                        weight = eventEntry.getDouble("weight", 1.0D);
                    }
                }
                RandomEvent event = eventManager.get(eventId).orElse(null);
                if (event == null) {
                    MittelRandomEvents.getInstance()
                            .getLogger()
                            .warning("Skipping unknown event '" + eventId + "' in line " + section.getName());
                    reservedEvents
                            .computeIfAbsent(section.getName(), key -> new LinkedHashMap<>())
                            .put(eventId, rawEntry);
                    continue;
                }
                events.add(event);
                configuredWeights.put(eventId, weight);
            }
        }
        RandomEventLine line = new RandomEventLine(section.getName(), events);
        String cron = section.getString("cron");
        if (cron != null && !cron.isBlank()) {
            line.setCron(cron);
        }
        line.setIcon(material(section.getString("icon"), line.getIcon()));
        ConfigurationSection emptySection = section.getConfigurationSection("empty");
        if (emptySection != null) {
            line.setEmptyWeight(emptySection.getDouble("weight", 1.0D));
            line.setEmptyEnabled(emptySection.getBoolean("enabled", true));
            String displayName = emptySection.getString("display-name");
            if (displayName != null && !displayName.isBlank()) {
                line.setEmptyDisplayName(ComponentUtils.deserialize(displayName));
            }
        } else if (legacyEmptyWeight != null) {
            line.setEmptyWeight(legacyEmptyWeight);
            line.setEmptyEnabled(true);
        }
        if (eventSection != null) {
            for (RandomEvent event : events) {
                line.setWeight(event, configuredWeights.getOrDefault(event.id(), 1.0D));
            }
        }
        return line;
    }

    @Override
    protected void write(ConfigurationSection section, RandomEventLine line) {
        section.set("cron", line.cron());
        section.set("icon", line.getIcon().name());
        ConfigurationSection empty = section.createSection("empty");
        empty.set("enabled", line.isEmptyEnabled());
        empty.set("weight", line.emptyWeight());
        if (line.emptyDisplayName() != null) {
            empty.set("display-name", ComponentUtils.serialize(line.emptyDisplayName()));
        }
        ConfigurationSection events = section.createSection("events");
        for (RandomEvent event : line.events()) {
            ConfigurationSection entry = events.createSection(event.id());
            entry.set("kind", "reference");
            entry.set("weight", line.weightOf(event));
        }
        reservedEvents.getOrDefault(line.id(), Map.of()).forEach(events::set);
    }

    private static Object rawEntry(ConfigurationSection events, String eventId) {
        if (events.isConfigurationSection(eventId)) {
            ConfigurationSection entry = events.getConfigurationSection(eventId);
            Map<String, Object> values = new LinkedHashMap<>();
            if (entry != null) {
                values.putAll(entry.getValues(false));
            }
            return values;
        }
        return events.get(eventId);
    }

    private static boolean isLegacyEmpty(ConfigurationSection entry) {
        return entry.getBoolean("empty", false) || "empty".equals(entry.getString("kind"));
    }

    public Collection<RandomEventLine> lines() {
        return lineManager.lines();
    }

    public RandomEventLine get(String id) {
        return lineManager.get(id).orElse(null);
    }

    @Override
    public void reloadData() {
        reservedEvents.clear();
        lineManager.clear();
        reloadConfiguration();
        loadData();
    }

    @Override
    public void saveAndClose() {
        saveData();
    }

    public void saveData() {
        clearConfiguration();
        for (RandomEventLine line : lineManager.lines()) write(line.id(), line);
        saveConfiguration();
        reservedEvents
                .keySet()
                .retainAll(lineManager.lines().stream().map(RandomEventLine::id).toList());
    }

    private static Material material(String value, Material fallback) {
        if (value == null) {
            return fallback;
        }

        return RegistryUtils.get(Registry.MATERIAL, value);
    }
}
