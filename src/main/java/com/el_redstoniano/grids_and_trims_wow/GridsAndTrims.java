package com.el_redstoniano.grids_and_trims_wow;

import com.el_redstoniano.grids_and_trims_wow.config.GridConfig;
import com.el_redstoniano.grids_and_trims_wow.managers.ChunkGeneratorManager;
import com.el_redstoniano.grids_and_trims_wow.model.ChunkProcessingContext;
import com.el_redstoniano.grids_and_trims_wow.model.DimensionContext;
import com.el_redstoniano.grids_and_trims_wow.rules.blocks.ProtectionRuleFactory;
import com.el_redstoniano.grids_and_trims_wow.rules.dimensions.DimensionRuleFactory;
import com.el_redstoniano.grids_and_trims_wow.rules.entity_types.AbstractEntityTypeRuleFactory;
import com.el_redstoniano.grids_and_trims_wow.saveddata.SupportBlockOnChunkBordersData;
import com.el_redstoniano.grids_and_trims_wow.utils.ChunkUtils;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.management.ManagementFactory;
import java.util.Set;

public class GridsAndTrims implements ModInitializer {

    public static final String MOD_ID = "grids_and_trims_wow";

    // This logger is used to write text to the console and the log file.
    // It is considered best practice to use your mod id as the logger's name.
    // That way, it's clear which mod wrote info, warnings, and errors.
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final ThreadLocal<ChunkProcessingContext> threadLocalChunkContext = new ThreadLocal<>();

    private final static boolean REMOVE_BLOCKS_BEHIND_DECO_ENTITIES = false;
    private final static Set<Block> blocksBlackList = Set.of(Blocks.END_PORTAL_FRAME/*, Blocks.CHEST*/);

    private final static Identifier OVERWORLD_DIMENSION_ID = /*BuiltinDimensionTypes*/Level.OVERWORLD.identifier();
    private final static Identifier END_DIMENSION_ID = Level.END.identifier();

    private final static Set<EntityType<? extends Entity>> entityTypesSet = Set.of(EntityTypes.ITEM_FRAME);

    private static final ChunkGeneratorManager CHUNK_MANAGER = new ChunkGeneratorManager(
            GridConfig.DEFAULT,
            ProtectionRuleFactory.buildRules(blocksBlackList, REMOVE_BLOCKS_BEHIND_DECO_ENTITIES),
            DimensionRuleFactory.buildRules(Set.of(OVERWORLD_DIMENSION_ID, END_DIMENSION_ID)),
            //EntityTypeRuleFactory.buildRules(entityTypesSet)//, // Unused for now
            AbstractEntityTypeRuleFactory.buildRules()
    );

    private static final DimensionContext DIMENSION_CONTEXT = new DimensionContext();

    @Override
    public void onInitialize() {
        // This code runs as soon as Minecraft is in a mod-load-ready state.
        // However, some things (like resources) may still be uninitialized.
        // Proceed with mild caution.

        LOGGER.info("Hello Fabric world!");

        //ServerChunkEvents.CHUNK_GENERATE.register((serverLevel, levelChunk) -> {
        ServerChunkEvents.CHUNK_LOAD.register((serverLevel, levelChunk, generated) -> {
            if (!generated) return; // If its not a new generated chunk, return
            try {
                //if (levelChunk.getInhabitedTime() != 0) {
                //    return; // Minecraft no longer distinguishes in a simple and synchronous way between "loading from disc"
                // and "finishing generation" within the same server thread, due to multithreaded chunk generation (async chunk generation).
                //}
                //ChunkSection[] chunkSections = worldChunk.getSectionArray();
                //int posXChunk = worldChunk.getPos().x + 1; // if ((x * posXChunk) % 5 != 0)
                //int posZChunk = worldChunk.getPos().z + 1;
                if (!ChunkUtils.isModCustomWorldType(serverLevel))
                    return;
                MinecraftServer server = serverLevel.getServer();
                ChunkProcessingContext context = threadLocalChunkContext.get();
                //long cpuStart = ManagementFactory.getThreadMXBean().getCurrentThreadCpuTime();
                //long start = System.nanoTime();
                CHUNK_MANAGER.startRemovingBlocks(levelChunk, server, context);
                //long elapsedMs = (System.nanoTime() - start) / 1_000_000; // ms
                //long cpuMs = (ManagementFactory.getThreadMXBean().getCurrentThreadCpuTime() - cpuStart) / 1_000_000;
                //LOGGER.info("Chunk {} limpio en {} ms, {} ms en CPU", levelChunk.getPos(), elapsedMs, cpuMs);

                serverLevel.getChunkSource().getLightEngine().lightChunk(levelChunk, false); // Update light for new spaces
                server.schedule(new TickTask(server.getTickCount(), () -> {
                    //serverLevel.getChunkManager().getLightingProvider().propagateLight(worldChunk.getPos());
                    //long lightStart = System.nanoTime();
                    serverLevel.getChunkSource().getLightEngine().lightChunk(levelChunk, false); // Update light for new spaces
                    //long lightMs = (System.nanoTime() - lightStart) / 1_000_000;
                    //LOGGER.info("Chunk {} luz en {} ms", levelChunk.getPos(), lightMs);
                    levelChunk.setLightCorrect(true);
                }));
            } finally {
                threadLocalChunkContext.remove();
            }
        });

        ServerLevelEvents.LOAD.register((server, serverLevel) -> {
            Identifier dimensionId = serverLevel.dimension().identifier();
            DIMENSION_CONTEXT.saveConcurrentData(dimensionId, serverLevel.getDataStorage().computeIfAbsent(SupportBlockOnChunkBordersData.TYPE));
            // Executes only one time on each loaded dimension and retrieves the saved Data from previous sessions (useful if some was left)
        });

        ServerLevelEvents.UNLOAD.register((server, serverLevel) -> {
            Identifier dimensionId = serverLevel.dimension().identifier();
            DIMENSION_CONTEXT.removeConcurrentData(dimensionId);
            // Executes only one time on each unloaded dimension and removes the data from them
        });
    }

    public static Identifier id (String name){
        return Identifier.fromNamespaceAndPath(MOD_ID, name);
    }

    public static ChunkGeneratorManager getChunkManager() {
        return CHUNK_MANAGER;
    }

    public static DimensionContext getDimensionContext() {
        return DIMENSION_CONTEXT;
    }
}
