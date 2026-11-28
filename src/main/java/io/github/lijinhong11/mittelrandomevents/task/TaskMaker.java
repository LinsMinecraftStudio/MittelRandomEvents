package io.github.lijinhong11.mittelrandomevents.task;

import io.github.lijinhong11.mittellib.utils.task.CronTaskManager;
import io.github.lijinhong11.mittelrandomevents.MittelRandomEvents;
import io.github.lijinhong11.mittelrandomevents.api.event.EventContext;
import io.github.lijinhong11.mittelrandomevents.api.line.RandomEventLine;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import org.bukkit.Bukkit;

/**
 * Owns all Cron-scheduled {@code RandomEventLine} tasks.
 *
 * <p>Delegates scheduling and task handles to MittelLib, replaces tasks when a line is restarted
 * and cancels every task on plugin shutdown.
 */
public class TaskMaker {
    private final CronTaskManager cronTaskManager = new CronTaskManager(MittelRandomEvents.getInstance());
    private final Set<ScheduledTask> eventEndTasks = ConcurrentHashMap.newKeySet();
    private volatile boolean closing;
    private volatile long lifecycleVersion;

    /**
     * Enables task creation after construction or a reload.
     */
    public void startup() {
        closing = false;
    }

    /**
     * Starts every line using the supplied context factory.
     *
     * @param lines lines to schedule
     * @param contextSupplier factory for one fresh context per execution
     */
    public void startLines(Iterable<RandomEventLine> lines, Supplier<? extends EventContext> contextSupplier) {
        for (RandomEventLine line : lines) {
            startLine(line, contextSupplier);
        }
    }

    /**
     * Starts a Cron task for a line. Lines without a Cron expression are not scheduled.
     *
     * @param line the line to execute
     * @param contextSupplier supplier used to create a fresh runtime context for each execution
     * @throws IllegalArgumentException if the Cron expression is invalid
     * @throws RuntimeException if Paper rejects task scheduling
     */
    public void startLine(RandomEventLine line, Supplier<? extends EventContext> contextSupplier) {
        if (closing) {
            return;
        }
        cronTaskManager.cancel(line.id());
        if (line.cron() == null) {
            return;
        }

        cronTaskManager.schedule(line.id(), line.cron(), () -> executeLine(line, contextSupplier));
    }

    /**
     * Cancels and removes a line task.
     *
     * @param lineId the ID of the line task to cancel
     */
    public void cancelLine(String lineId) {
        cronTaskManager.cancel(lineId);
    }

    /**
     * Replaces the existing task for a line with a newly scheduled task.
     *
     * @param line the line to restart
     * @param contextSupplier supplier for each execution context
     */
    public void restartLine(RandomEventLine line, Supplier<? extends EventContext> contextSupplier) {
        cancelLine(line.id());
        startLine(line, contextSupplier);
    }

    /** Executes a line once on Paper's global region scheduler. */
    public void runOnce(RandomEventLine line, Supplier<? extends EventContext> contextSupplier) {
        if (closing) {
            return;
        }
        long version = lifecycleVersion;
        Bukkit.getGlobalRegionScheduler().run(MittelRandomEvents.getInstance(), task -> {
            if (version != lifecycleVersion) {
                return;
            }
            executeLine(line, contextSupplier);
        });
    }

    /**
     * Executes a line once and schedules its end actions when a timed event starts.
     *
     * <p>A line that is still running its previous event only reports that event, so scheduling
     * another end task for it would be redundant.
     */
    private void executeLine(RandomEventLine line, Supplier<? extends EventContext> contextSupplier) {
        boolean idle = line.currentEvent() == null;
        EventContext context = contextSupplier.get();
        line.execute(context);
        if (idle) {
            scheduleEventEnd(line, context);
        }
    }

    /** Schedules the end actions of a started event that has a duration. */
    private void scheduleEventEnd(RandomEventLine line, EventContext context) {
        var event = line.currentEvent();
        if (event == null || event.durationSeconds() <= 0) {
            return;
        }
        long version = lifecycleVersion;
        // A scheduled tick delay can elapse as little as (delay - 1) full ticks, while finish()
        // ignores a call before the line's wall-clock deadline. The extra tick makes the delay
        // outlast that deadline instead of silently skipping the end actions.
        long delayTicks = event.durationSeconds() * 20L + 1L;
        ScheduledTask endTask = Bukkit.getGlobalRegionScheduler()
                .runDelayed(
                        MittelRandomEvents.getInstance(),
                        end -> {
                            eventEndTasks.remove(end);
                            if (version == lifecycleVersion) {
                                line.finish(context);
                            }
                        },
                        delayTicks);
        eventEndTasks.add(endTask);
    }

    /**
     * Checks whether a line currently has an active task.
     *
     * @param lineId the line ID to inspect
     * @return {@code true} when the line task exists and has not been cancelled
     */
    public boolean isRunning(String lineId) {
        CronTaskManager.CronTask task = cronTaskManager.get(lineId);
        return task != null && !task.isCancelled();
    }

    /** Returns the seconds until the next Cron execution, or zero when the line is not scheduled. */
    public long remainingNextEventSeconds(String lineId) {
        CronTaskManager.CronTask task = cronTaskManager.get(lineId);
        if (task == null || task.isCancelled()) return 0L;
        return (Math.max(0L, task.getRemainingMillis()) + 999L) / 1000L;
    }

    /**
     * Prevents new tasks and cancels all currently managed tasks.
     */
    public void close() {
        closing = true;
        lifecycleVersion++;
        cronTaskManager.shutdown();
        eventEndTasks.forEach(ScheduledTask::cancel);
        eventEndTasks.clear();
    }
}
