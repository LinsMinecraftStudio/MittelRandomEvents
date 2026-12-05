package io.github.lijinhong11.mittelrandomevents;

import dev.faststats.ErrorTracker;
import dev.faststats.FastStatsContext;
import dev.faststats.bukkit.FastStatsBukkit;
import io.github.lijinhong11.mittellib.MittelLib;
import io.github.lijinhong11.mittellib.configuration.MittelConfig;
import io.github.lijinhong11.mittellib.message.SyncLanguageManager;
import io.github.lijinhong11.mittellib.utils.updates.SmartUpdateChecker;
import io.github.lijinhong11.mittelrandomevents.api.event.DefaultRandomEventManager;
import io.github.lijinhong11.mittelrandomevents.api.event.RandomEventManager;
import io.github.lijinhong11.mittelrandomevents.api.line.DefaultRandomEventLineManager;
import io.github.lijinhong11.mittelrandomevents.api.line.RandomEventLineManager;
import io.github.lijinhong11.mittelrandomevents.builtin.BuiltInActionType;
import io.github.lijinhong11.mittelrandomevents.builtin.BuiltInConditionType;
import io.github.lijinhong11.mittelrandomevents.builtin.DefaultEventContext;
import io.github.lijinhong11.mittelrandomevents.command.MRECommands;
import io.github.lijinhong11.mittelrandomevents.data.RandomEventDataManager;
import io.github.lijinhong11.mittelrandomevents.data.RandomEventLineDataManager;
import io.github.lijinhong11.mittelrandomevents.hook.MREPlaceholderExpansion;
import io.github.lijinhong11.mittelrandomevents.task.TaskMaker;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.util.List;
import lombok.Getter;
import org.bstats.bukkit.Metrics;
import org.bukkit.plugin.java.JavaPlugin;

public class MittelRandomEvents extends JavaPlugin {
    private final FastStatsContext context = FastStatsBukkit.builder(this)
            .token("c19185b2b36f9b3d06094615d4902726")
            .errorTrackerService(ErrorTracker.contextAware())
            .metrics(dev.faststats.Metrics.Factory::create)
            .build();

    @Getter
    private static MittelRandomEvents instance;

    @Getter
    private SyncLanguageManager languageManager;

    @Getter
    private TaskMaker taskMaker;

    @Getter
    private RandomEventManager eventManager;

    @Getter
    private RandomEventLineManager lineManager;

    @Getter
    private RandomEventDataManager eventDataManager;

    @Getter
    private RandomEventLineDataManager lineDataManager;

    @Getter
    private MittelConfig pluginConfig;

    @Getter
    private boolean autoStartLines = true;

    @Getter
    private boolean logCronExecutions = true;

    @Getter
    private boolean updateChecker = true;

    @Override
    public void onLoad() {
        instance = this;
    }

    @Override
    public void onEnable() {
        pluginConfig = MittelConfig.load(this, "config.yml");
        loadSettings();
        languageManager = MittelLib.getInstance().getLanguageManager(this);
        taskMaker = new TaskMaker();
        eventManager = new DefaultRandomEventManager();
        lineManager = new DefaultRandomEventLineManager();

        for (BuiltInActionType actionType : BuiltInActionType.values()) {
            eventManager.registerActionType(actionType);
        }
        for (BuiltInConditionType conditionType : BuiltInConditionType.values()) {
            eventManager.registerCondition(conditionType);
        }

        new MREPlaceholderExpansion(this).register();

        eventDataManager = new RandomEventDataManager(eventManager);
        lineDataManager = new RandomEventLineDataManager(eventManager, lineManager);
        taskMaker.startup();
        startLoadedLines();

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, c -> c.registrar()
                .register(MRECommands.get(), List.of("mre", "randomevents")));

        getLogger().info("MittelRandomEvents is enabled!");

        context.ready();
        new Metrics(this, 34430);

        if (updateChecker) {
            new SmartUpdateChecker(
                    this,
                    "82e9eaef-4663-46eb-b88c-74bf9315a522",
                    "TpFjOki0",
                    p -> languageManager.getMsgComponent(p, "update.notice"));
        }
    }

    @Override
    public void onDisable() {
        context.shutdown();

        if (taskMaker != null) {
            taskMaker.close();
        }
        if (lineDataManager != null) {
            lineDataManager.saveAndClose();
        }
        if (eventDataManager != null) {
            eventDataManager.saveAndClose();
        }

        getLogger().info("MittelRandomEvents is disabled!");
    }

    /**
     * Reloads events first and lines second so line references always resolve against current
     * event objects.
     */
    public void reloadData() {
        pluginConfig.reload();
        loadSettings();
        taskMaker.close();
        eventDataManager.reloadData();
        lineDataManager.reloadData();
        taskMaker.startup();
        startLoadedLines();
    }

    public void saveData() {
        if (eventDataManager != null) {
            eventDataManager.saveData();
        }
        if (lineDataManager != null) {
            lineDataManager.saveData();
        }
    }

    private void startLoadedLines() {
        if (!autoStartLines) {
            return;
        }
        taskMaker.startLines(lineManager.lines(), () -> new DefaultEventContext(eventManager));
    }

    private void loadSettings() {
        autoStartLines = pluginConfig.getBoolean("auto-start-lines", true);
        logCronExecutions = pluginConfig.getBoolean("log-cron-executions", true);
        updateChecker = pluginConfig.getBoolean("update-checker", true);
    }
}
