package com.example.forcedmulticore;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.client.gui.components.debug.DebugScreenProfile;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.AppendDebugScreenProfilesEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@Mod(MultiCoreHelperNeoForge.MOD_ID)
public final class MultiCoreHelperNeoForge {
    public static final String MOD_ID = "forcedmulticore";
    public static final String VERSION = "1.0.1";

    private static final String FORK_JOIN_PARALLELISM = "java.util.concurrent.ForkJoinPool.common.parallelism";
    private static final String NETTY_EVENT_LOOP_THREADS = "io.netty.eventLoopThreads";
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final DeferredItem<Item> CPU_CORE = ITEMS.registerItem("cpu_core", Item::new);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB = CREATIVE_TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.forcedmulticore"))
                    .icon(() -> new ItemStack(CPU_CORE.get()))
                    .displayItems((parameters, output) -> output.accept(CPU_CORE.get()))
                    .build());

    private static final ModConfigSpec COMMON_SPEC;
    private static final CommonConfig CONFIG;

    private static volatile ExecutorService workerPool;
    private static volatile TuningReport lastReport = TuningReport.notApplied();
    private static volatile ParallelAnalysisResult lastAnalysisResult = ParallelAnalysisResult.empty();
    private static volatile EntityPressureReport lastEntityPressure = EntityPressureReport.empty();

    private static final AtomicBoolean analysisRunning = new AtomicBoolean(false);
    private static final AtomicLong jobsSubmitted = new AtomicLong();
    private static final AtomicLong jobsCompleted = new AtomicLong();
    private static final AtomicLong snapshotsProcessed = new AtomicLong();
    private static final AtomicLong entitiesCleaned = new AtomicLong();
    private static final AtomicLong lastAnalysisNanos = new AtomicLong();

    private static int serverTicks;
    private static volatile boolean serverActive;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        CONFIG = new CommonConfig(builder);
        COMMON_SPEC = builder.build();
    }

    public MultiCoreHelperNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        ITEMS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
        modContainer.registerConfig(ModConfig.Type.SYNCED, COMMON_SPEC);
        modEventBus.addListener(this::onCommonSetup);
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.register(new TntAdvancementTracker());
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            // SYNCED configuration is available when the server starts, not during common setup.
            LOGGER.info("[MultiCore Helper] Ready; worker tuning will initialize at server startup.");
        });
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        PlayClock.stop();
        serverActive = false;
        lastReport = applyTuning();
        rebuildWorkerPool(lastReport.workerThreads);
        serverTicks = 0;
        serverActive = true;
        LOGGER.info("[MultiCore Helper] Started server worker pool: {}", lastReport.toLogLine());
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        PlayClock.stop();
        serverActive = false;
        shutdownWorkerPool();
    }

    private static TuningReport applyTuning() {
        int detectedProcessors = Math.max(1, Runtime.getRuntime().availableProcessors());

        if (!CONFIG.enabled.get()) {
            return new TuningReport(false, detectedProcessors, 0, "disabled in config");
        }

        int automaticThreads = Math.max(1, Math.min(4, detectedProcessors / 2));
        int workerThreads = CONFIG.workerThreads.get() > 0 ? CONFIG.workerThreads.get() : automaticThreads;
        workerThreads = clamp(workerThreads, 1, Math.min(4, CONFIG.maxWorkerThreads.get()));

        return new TuningReport(true, detectedProcessors, workerThreads,
                "safe mode; adaptive workers 1-" + workerThreads + "; global ForkJoin/Netty tuning disabled");
    }

    private static synchronized void rebuildWorkerPool(int workerThreads) {
        ExecutorService oldPool = workerPool;
        workerPool = null;
        if (workerThreads > 0) {
            ThreadPoolExecutor newPool = new ThreadPoolExecutor(
                    1,
                    workerThreads,
                    30L,
                    TimeUnit.SECONDS,
                    new LinkedBlockingQueue<>(64),
                    new NamedThreadFactory());
            newPool.allowCoreThreadTimeOut(true);
            workerPool = newPool;
        }
        analysisRunning.set(false);

        if (oldPool != null) {
            oldPool.shutdownNow();
        }
    }

    private static synchronized void shutdownWorkerPool() {
        ExecutorService oldPool = workerPool;
        workerPool = null;
        analysisRunning.set(false);
        if (oldPool != null) {
            oldPool.shutdownNow();
        }
    }

    private static void setPropertyIfAllowed(String key, String value, boolean overrideExisting) {
        String currentValue = System.getProperty(key);
        if (overrideExisting || currentValue == null || currentValue.trim().isEmpty()) {
            System.setProperty(key, value);
            LOGGER.debug("[MultiCore Helper] Set {}={}", key, value);
        } else {
            LOGGER.debug("[MultiCore Helper] Kept existing {}={}", key, currentValue);
        }
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        // Advertise the client-local night check only after server-verified play time.
        dispatcher.register(Commands.literal("mch_night_check")
                .executes(context -> {
                    if (!(context.getSource().getEntity() instanceof net.minecraft.server.level.ServerPlayer player)
                            || !PlayClock.ready(player.getUUID())) return 0;
                    TntAdvancementTracker.grant(player, "no_surprises");
                    PlayClock.finish(player.getUUID());
                    context.getSource().getServer().getCommands().sendCommands(player);
                    return 1;
                }));
        dispatcher.register(Commands.literal("multicorecpu")
                .then(Commands.literal("status")
                        .executes(context -> sendStatus(context.getSource())))
                .then(Commands.literal("entities")
                        .executes(context -> sendEntityStatus(context.getSource())))
                .then(Commands.literal("cleanup")
                        .requires(Commands.hasPermission(net.minecraft.commands.CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .executes(context -> cleanupLooseEntities(context.getSource()))));
    }

    private static int sendStatus(CommandSourceStack source) {
        for (String line : statusLines()) {
            source.sendSuccess(() -> Component.literal(line), false);
        }
        return 1;
    }

    public static List<String> statusLines() {
        List<String> lines = new ArrayList<>();
        lines.add("[MultiCore Helper] " + lastReport.toHumanLine());
        lines.add("[MultiCore Helper] ForkJoin parallelism="
                + System.getProperty(FORK_JOIN_PARALLELISM, "default")
                + ", Netty eventLoopThreads="
                + System.getProperty(NETTY_EVENT_LOOP_THREADS, "default"));
        lines.add("[MultiCore Helper] workerPool="
                + describeWorkerPool()
                + ", jobsSubmitted=" + jobsSubmitted.get()
                + ", jobsCompleted=" + jobsCompleted.get()
                + ", snapshotsProcessed=" + snapshotsProcessed.get());
        lines.add("[MultiCore Helper] lastParallelResult="
                + lastAnalysisResult.toHumanLine()
                + ", lastTimeMs=" + String.format(Locale.ROOT, "%.3f", lastAnalysisNanos.get() / 1_000_000.0D));
        lines.add("[MultiCore Helper] entityPressure="
                + lastEntityPressure.toHumanLine()
                + ", cleaned=" + entitiesCleaned.get());
        return lines;
    }

    public static List<String> f3Lines() {
        List<String> lines = new ArrayList<>();
        lines.add("MultiCore Helper SAFE | logical CPU=" + Runtime.getRuntime().availableProcessors());
        lines.add(describeWorkerPool()
                + " | jobs=" + jobsCompleted.get() + "/" + jobsSubmitted.get()
                + " | last=" + String.format(Locale.ROOT, "%.2fms", lastAnalysisNanos.get() / 1_000_000.0D));
        return lines;
    }

    @EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
    public static final class ClientDebugEvents {
        private static final KeyMapping TOGGLE_KEY = new KeyMapping(
                "key.forcedmulticore.toggle_debug",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_F8,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "controls")));
        private static boolean showInfo;
        private static final ClientUpdateChecker UPDATE_CHECKER =
                new ClientUpdateChecker(VERSION, "26.4", "NeoForge");

        @SubscribeEvent
        public static void onKeyInput(InputEvent.Key event) {
            while (TOGGLE_KEY.consumeClick()) {
                showInfo = !showInfo;
            }
        }

        @SubscribeEvent
        public static void onClientTick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
            net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
            if (minecraft.player != null && PlayClock.checkLocalNight()
                    && minecraft.getConnection() != null
                    && minecraft.getConnection().commandSuggestions()
                            .parse("mch_night_check", minecraft.getConnection().getSuggestionsProvider())
                            .parseResults().getContext().getCommand() != null) {
                minecraft.getConnection().sendCommand("mch_night_check");
            }
            ClientUpdateChecker.Result update = minecraft.player == null ? null : UPDATE_CHECKER.poll();
            if (update != null) {
                minecraft.player.sendSystemMessage(
                        Component.translatable(
                                "message.forcedmulticore.update_available",
                                update.currentVersion,
                                update.latestVersion)
                                .append(" " + update.downloadUrl));
            }
        }
    }

    @EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
    public static final class ClientModEvents {
        private static final net.minecraft.resources.ResourceKey<net.minecraft.client.gui.components.debug.DebugScreenEntry> DEBUG_ENTRY =
                net.minecraft.resources.ResourceKey.create(net.minecraft.client.core.registries.ClientRegistries.DEBUG_SCREEN_ENTRY,
                        Identifier.fromNamespaceAndPath(MOD_ID, "multicore_status"));

        @SubscribeEvent
        public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
            event.register(ClientDebugEvents.TOGGLE_KEY);
            ClientDebugEvents.UPDATE_CHECKER.start();
        }

        @SubscribeEvent
        public static void onRegisterDebugEntries(RegisterEvent event) {
            event.register(net.minecraft.client.core.registries.ClientRegistries.DEBUG_SCREEN_ENTRY,
                    helper -> helper.register(DEBUG_ENTRY.identifier(), (displayer, serverOrClientLevel, clientChunk, serverChunk) -> {
                if (ClientDebugEvents.showInfo) {
                    f3Lines().forEach(displayer::addPriorityLine);
                }
            }));
        }

        @SubscribeEvent
        public static void onDebugProfiles(AppendDebugScreenProfilesEvent event) {
            event.includeInProfile(DEBUG_ENTRY, DebugScreenProfile.DEFAULT, DebugScreenEntryStatus.IN_OVERLAY);
            event.includeInProfile(DEBUG_ENTRY, DebugScreenProfile.PERFORMANCE, DebugScreenEntryStatus.IN_OVERLAY);
        }
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        if (!serverActive) {
            return;
        }
        serverTicks++;
        MinecraftServer server = event.getServer();

        if (serverTicks % 20 == 0) {
            java.util.Set<java.util.UUID> present = new java.util.HashSet<>();
            for (Object entry : server.getPlayerList().getPlayers()) {
                net.minecraft.server.level.ServerPlayer player = (net.minecraft.server.level.ServerPlayer) entry;
                java.util.UUID id = player.getUUID();
                if (!present.add(id)) continue;
                PlayClock clock = PlayClock.second(id);
                if (PlayClock.eligible(id) && !clock.notified) {
                    clock.notified = true;
                    server.getCommands().sendCommands(player);
                }
            }
            PlayClock.retain(present);
        }

        if (CONFIG.entityPressureGuard.get() && serverTicks % CONFIG.entityPressureIntervalTicks.get() == 0) {
            EntityPressureReport pressure = inspectEntityPressure(server);
            lastEntityPressure = pressure;
            if (pressure.totalEntities >= CONFIG.entityWarningThreshold.get()) {
                LOGGER.warn("[MultiCore Helper] Entity pressure: {}", pressure.toHumanLine());
            }
            if (CONFIG.autoCleanupLooseEntities.get() && pressure.totalEntities >= CONFIG.entityEmergencyThreshold.get()) {
                int cleaned = cleanupLooseEntities(server, CONFIG.maxAutoCleanupPerPass.get());
                if (cleaned > 0) {
                    entitiesCleaned.addAndGet(cleaned);
                    LOGGER.warn("[MultiCore Helper] Auto-cleaned {} loose item/xp entities because entity pressure reached {}", cleaned, pressure.totalEntities);
                }
            }
        }

        if (!CONFIG.parallelEntityAnalysis.get() || serverTicks % CONFIG.analysisIntervalTicks.get() != 0) {
            return;
        }

        ExecutorService pool = workerPool;
        if (pool == null || pool.isShutdown() || pool.isTerminated() || analysisRunning.get()) {
            return;
        }

        List<EntitySnapshot> snapshots = captureEntitySnapshots(server, CONFIG.maxEntitiesPerAnalysis.get());
        if (snapshots.isEmpty()) {
            return;
        }

        analysisRunning.set(true);
        long startNanos = System.nanoTime();
        List<List<EntitySnapshot>> batches = partition(snapshots, Math.max(1, CONFIG.entityBatchSize.get()));
        adaptWorkerCount(pool, batches.size());
        List<CompletableFuture<PartialAnalysisResult>> futures = new ArrayList<>();

        for (List<EntitySnapshot> batch : batches) {
            try {
                CompletableFuture<PartialAnalysisResult> future = CompletableFuture
                        .supplyAsync(() -> analyzeBatch(batch), pool)
                        .whenComplete((result, throwable) -> {
                            jobsCompleted.incrementAndGet();
                            if (throwable != null) {
                                LOGGER.warn("[MultiCore Helper] Worker task failed", throwable);
                            }
                        });
                futures.add(future);
                jobsSubmitted.incrementAndGet();
            } catch (RejectedExecutionException rejected) {
                LOGGER.debug("[MultiCore Helper] Skipped entity analysis while worker pool was stopping");
                break;
            }
        }

        if (futures.isEmpty()) {
            analysisRunning.set(false);
            return;
        }

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).whenComplete((ignored, throwable) -> {
            try {
                ParallelAnalysisResult merged = ParallelAnalysisResult.merge(futures);
                lastAnalysisResult = merged;
                snapshotsProcessed.addAndGet(merged.entityCount);
                lastAnalysisNanos.set(System.nanoTime() - startNanos);
            } finally {
                analysisRunning.set(false);
            }
        });
    }

    private static int sendEntityStatus(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        lastEntityPressure = inspectEntityPressure(server);
        source.sendSuccess(() -> Component.literal("[MultiCore Helper] " + lastEntityPressure.toHumanLine()), false);
        source.sendSuccess(() -> Component.literal("[MultiCore Helper] cleanedLooseEntities=" + entitiesCleaned.get()
                + ", autoCleanup=" + CONFIG.autoCleanupLooseEntities.get()), false);
        return 1;
    }

    private static int cleanupLooseEntities(CommandSourceStack source) {
        int cleaned = cleanupLooseEntities(source.getServer(), CONFIG.manualCleanupLimit.get());
        entitiesCleaned.addAndGet(cleaned);
        lastEntityPressure = inspectEntityPressure(source.getServer());
        source.sendSuccess(() -> Component.literal("[MultiCore Helper] Cleaned " + cleaned + " loose item/xp entities."), true);
        source.sendSuccess(() -> Component.literal("[MultiCore Helper] " + lastEntityPressure.toHumanLine()), false);
        return cleaned;
    }

    private static EntityPressureReport inspectEntityPressure(MinecraftServer server) {
        Map<String, Integer> countsByType = new HashMap<>();
        AtomicInteger totalEntities = new AtomicInteger();
        AtomicInteger looseEntities = new AtomicInteger();

        server.getAllLevels().forEach(level -> level.getAllEntities().forEach(entity -> {
            totalEntities.incrementAndGet();
            if (isLooseEntity(entity)) {
                looseEntities.incrementAndGet();
            }
            Identifier typeName = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
            countsByType.merge(typeName == null ? "unknown" : typeName.toString(), 1, Integer::sum);
        }));

        List<Map.Entry<String, Integer>> topTypes = new ArrayList<>(countsByType.entrySet());
        topTypes.sort(Map.Entry.comparingByValue(Comparator.reverseOrder()));
        if (topTypes.size() > 5) {
            topTypes = new ArrayList<>(topTypes.subList(0, 5));
        }

        return new EntityPressureReport(totalEntities.get(), looseEntities.get(), topTypes);
    }

    private static int cleanupLooseEntities(MinecraftServer server, int maxToRemove) {
        List<Entity> candidates = new ArrayList<>();
        collect:
        for (var level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (candidates.size() >= maxToRemove) {
                    break collect;
                }
                if (isLooseEntity(entity) && !entity.isRemoved()) {
                    candidates.add(entity);
                }
            }
        }
        // Discard mutates the live entity lookup; no lookup iterator is active here.
        int removed = 0;
        for (Entity entity : candidates) {
            if (!entity.isRemoved()) {
                entity.discard();
                removed++;
            }
        }
        return removed;
    }

    private static boolean isLooseEntity(Entity entity) {
        return entity instanceof ItemEntity || entity instanceof ExperienceOrb;
    }

    private static List<EntitySnapshot> captureEntitySnapshots(MinecraftServer server, int maxEntities) {
        List<EntitySnapshot> snapshots = new ArrayList<>();
        server.getAllLevels().forEach(level -> level.getAllEntities().forEach(entity -> {
            if (snapshots.size() >= maxEntities) {
                return;
            }
            Identifier typeName = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
            snapshots.add(new EntitySnapshot(
                    entity.getUUID(),
                    typeName == null ? "unknown" : typeName.toString(),
                    entity.getX(),
                    entity.getY(),
                    entity.getZ()));
        }));
        return snapshots;
    }

    private static List<List<EntitySnapshot>> partition(List<EntitySnapshot> snapshots, int batchSize) {
        List<List<EntitySnapshot>> batches = new ArrayList<>();
        for (int index = 0; index < snapshots.size(); index += batchSize) {
            batches.add(snapshots.subList(index, Math.min(snapshots.size(), index + batchSize)));
        }
        return batches;
    }

    private static PartialAnalysisResult analyzeBatch(List<EntitySnapshot> batch) {
        int count = 0;
        double distanceScore = 0.0D;
        long idScore = 0L;

        for (EntitySnapshot snapshot : batch) {
            count++;
            distanceScore += Math.sqrt(snapshot.x * snapshot.x + snapshot.y * snapshot.y + snapshot.z * snapshot.z);
            idScore ^= snapshot.uuid.getMostSignificantBits();
            idScore ^= snapshot.uuid.getLeastSignificantBits();
            idScore += snapshot.typeName.hashCode();
        }

        return new PartialAnalysisResult(count, distanceScore, idScore);
    }

    private static String describeWorkerPool() {
        ExecutorService pool = workerPool;
        if (pool instanceof ThreadPoolExecutor threadPool) {
            return "adaptive=" + threadPool.getPoolSize() + "/" + threadPool.getMaximumPoolSize()
                    + ", target=" + threadPool.getCorePoolSize()
                    + ", active=" + threadPool.getActiveCount()
                    + ", queued=" + threadPool.getQueue().size();
        }
        return pool == null ? "not started" : "running";
    }

    private static void adaptWorkerCount(ExecutorService pool, int batchCount) {
        if (pool instanceof ThreadPoolExecutor threadPool) {
            int desiredWorkers = clamp((batchCount + 1) / 2, 1, threadPool.getMaximumPoolSize());
            if (threadPool.getCorePoolSize() != desiredWorkers) {
                threadPool.setCorePoolSize(desiredWorkers);
            }
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private record EntitySnapshot(UUID uuid, String typeName, double x, double y, double z) {
    }

    private record PartialAnalysisResult(int entityCount, double distanceScore, long idScore) {
    }

    private static final class ParallelAnalysisResult {
        private final int entityCount;
        private final double distanceScore;
        private final long idScore;

        private ParallelAnalysisResult(int entityCount, double distanceScore, long idScore) {
            this.entityCount = entityCount;
            this.distanceScore = distanceScore;
            this.idScore = idScore;
        }

        private static ParallelAnalysisResult empty() {
            return new ParallelAnalysisResult(0, 0.0D, 0L);
        }

        private static ParallelAnalysisResult merge(List<CompletableFuture<PartialAnalysisResult>> futures) {
            int entityCount = 0;
            double distanceScore = 0.0D;
            long idScore = 0L;

            for (CompletableFuture<PartialAnalysisResult> future : futures) {
                if (future.isCompletedExceptionally() || future.isCancelled()) {
                    continue;
                }
                PartialAnalysisResult partial = future.join();
                entityCount += partial.entityCount();
                distanceScore += partial.distanceScore();
                idScore ^= partial.idScore();
            }

            return new ParallelAnalysisResult(entityCount, distanceScore, idScore);
        }

        private String toHumanLine() {
            return "entities=" + entityCount
                    + ", distanceScore=" + String.format(Locale.ROOT, "%.2f", distanceScore)
                    + ", checksum=" + Long.toUnsignedString(idScore);
        }
    }

    private static final class EntityPressureReport {
        private final int totalEntities;
        private final int looseEntities;
        private final List<Map.Entry<String, Integer>> topTypes;

        private EntityPressureReport(int totalEntities, int looseEntities, List<Map.Entry<String, Integer>> topTypes) {
            this.totalEntities = totalEntities;
            this.looseEntities = looseEntities;
            this.topTypes = topTypes;
        }

        private static EntityPressureReport empty() {
            return new EntityPressureReport(0, 0, new ArrayList<>());
        }

        private String toHumanLine() {
            return "total=" + totalEntities
                    + ", looseItemsOrXp=" + looseEntities
                    + ", topTypes=" + formatTopTypes();
        }

        private String formatTopTypes() {
            if (topTypes.isEmpty()) {
                return "none";
            }

            List<String> parts = new ArrayList<>();
            for (Map.Entry<String, Integer> entry : topTypes) {
                parts.add(entry.getKey() + "=" + entry.getValue());
            }
            return String.join(", ", parts);
        }
    }

    private static final class TuningReport {
        private final boolean enabled;
        private final int detectedProcessors;
        private final int workerThreads;
        private final String detail;

        private TuningReport(boolean enabled, int detectedProcessors, int workerThreads, String detail) {
            this.enabled = enabled;
            this.detectedProcessors = detectedProcessors;
            this.workerThreads = workerThreads;
            this.detail = detail;
        }

        private static TuningReport notApplied() {
            return new TuningReport(false, Math.max(1, Runtime.getRuntime().availableProcessors()), 0, "not applied yet");
        }

        private String toLogLine() {
            return String.format(Locale.ROOT, "enabled=%s, detectedProcessors=%d, workerThreads=%d, detail=%s",
                    enabled, detectedProcessors, workerThreads, detail);
        }

        private String toHumanLine() {
            if (!enabled) {
                return String.format(Locale.ROOT, "disabled, detected CPU threads: %d, detail: %s", detectedProcessors, detail);
            }
            return String.format(Locale.ROOT, "enabled, detected CPU threads: %d, requested worker threads: %d, detail: %s",
                    detectedProcessors, workerThreads, detail);
        }
    }

    private static final class CommonConfig {
        private final ModConfigSpec.BooleanValue enabled;
        private final ModConfigSpec.IntValue workerThreads;
        private final ModConfigSpec.IntValue reserveThreadsForSystem;
        private final ModConfigSpec.IntValue maxWorkerThreads;
        private final ModConfigSpec.BooleanValue tuneForkJoinPool;
        private final ModConfigSpec.BooleanValue tuneNettyThreads;
        private final ModConfigSpec.BooleanValue overrideExistingProperties;
        private final ModConfigSpec.BooleanValue preWarmCommonPool;
        private final ModConfigSpec.BooleanValue parallelEntityAnalysis;
        private final ModConfigSpec.IntValue analysisIntervalTicks;
        private final ModConfigSpec.IntValue maxEntitiesPerAnalysis;
        private final ModConfigSpec.IntValue entityBatchSize;
        private final ModConfigSpec.BooleanValue entityPressureGuard;
        private final ModConfigSpec.IntValue entityPressureIntervalTicks;
        private final ModConfigSpec.IntValue entityWarningThreshold;
        private final ModConfigSpec.IntValue entityEmergencyThreshold;
        private final ModConfigSpec.BooleanValue autoCleanupLooseEntities;
        private final ModConfigSpec.IntValue maxAutoCleanupPerPass;
        private final ModConfigSpec.IntValue manualCleanupLimit;

        private CommonConfig(ModConfigSpec.Builder builder) {
            builder.push("cpu");
            enabled = builder.comment("Enable safe multicore tuning hints.").define("enabled", true);
            workerThreads = builder.comment("Number of worker threads to request. Set to 0 to auto-detect CPU cores.").defineInRange("workerThreads", 0, 0, 256);
            reserveThreadsForSystem = builder.comment("Legacy setting. Safe automatic mode uses at most half the logical processors.").defineInRange("reserveThreadsForSystem", 2, 0, 64);
            maxWorkerThreads = builder.comment("Requested limit; safe mode always caps Helper workers at 4.").defineInRange("maxWorkerThreads", 4, 1, 256);
            tuneForkJoinPool = builder.comment("Legacy setting; global ForkJoin tuning is disabled in safe mode.").define("tuneForkJoinPool", false);
            tuneNettyThreads = builder.comment("Legacy setting; global Netty tuning is disabled in safe mode.").define("tuneNettyThreads", false);
            overrideExistingProperties = builder.comment("Override JVM -D properties if they already exist.").define("overrideExistingProperties", false);
            preWarmCommonPool = builder.comment("Legacy setting; common-pool prewarming is disabled in safe mode.").define("preWarmCommonPool", false);
            builder.pop();

            builder.push("experimentalMultithreading");
            parallelEntityAnalysis = builder.comment("Run a real multi-threaded entity snapshot analysis on worker threads. World data is captured on the server thread; workers only process immutable snapshots.").define("parallelEntityAnalysis", true);
            analysisIntervalTicks = builder.comment("How often to dispatch parallel entity analysis. Default: five seconds.").defineInRange("analysisIntervalTicks", 100, 20, 20 * 60);
            maxEntitiesPerAnalysis = builder.comment("Maximum entity snapshots to process per analysis pass.").defineInRange("maxEntitiesPerAnalysis", 2048, 1, 100000);
            entityBatchSize = builder.comment("How many entity snapshots each worker task receives.").defineInRange("entityBatchSize", 256, 1, 8192);
            builder.pop();

            builder.push("entityPressureGuard");
            entityPressureGuard = builder.comment("Track entity counts and warn when too many entities may cause lag, watchdog timeouts, or crashes.").define("entityPressureGuard", true);
            entityPressureIntervalTicks = builder.comment("How often to inspect entity pressure. 100 ticks is about every five seconds.").defineInRange("entityPressureIntervalTicks", 100, 20, 20 * 60);
            entityWarningThreshold = builder.comment("Log a warning when total loaded entities reaches this value.").defineInRange("entityWarningThreshold", 2500, 1, 1000000);
            entityEmergencyThreshold = builder.comment("If autoCleanupLooseEntities is enabled, cleanup starts when total loaded entities reaches this value.").defineInRange("entityEmergencyThreshold", 5000, 1, 1000000);
            autoCleanupLooseEntities = builder.comment("Automatically remove dropped items and XP orbs during emergency entity pressure. Disabled by default to avoid deleting wanted drops.").define("autoCleanupLooseEntities", false);
            maxAutoCleanupPerPass = builder.comment("Maximum dropped item / XP orb entities to remove during one automatic cleanup pass.").defineInRange("maxAutoCleanupPerPass", 512, 1, 100000);
            manualCleanupLimit = builder.comment("Maximum dropped item / XP orb entities removed by /multicorecpu cleanup.").defineInRange("manualCleanupLimit", 2048, 1, 100000);
            builder.pop();
        }
    }

    private static final class NamedThreadFactory implements ThreadFactory {
        private final AtomicInteger index = new AtomicInteger();

        @Override
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable, "MultiCoreHelper-Worker-" + index.incrementAndGet());
            thread.setDaemon(true);
            thread.setPriority(Math.max(Thread.MIN_PRIORITY, Thread.NORM_PRIORITY - 1));
            return thread;
        }
    }
}
