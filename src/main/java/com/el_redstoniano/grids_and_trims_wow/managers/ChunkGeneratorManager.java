package com.el_redstoniano.grids_and_trims_wow.managers;

import com.el_redstoniano.grids_and_trims_wow.config.GridConfig;
import com.el_redstoniano.grids_and_trims_wow.mixin.accessor.ChunkAccessAccessor;
import com.el_redstoniano.grids_and_trims_wow.model.ChunkProcessingContext;
import com.el_redstoniano.grids_and_trims_wow.rules.blocks.BlockProtectionRule;
import com.el_redstoniano.grids_and_trims_wow.rules.dimensions.DimensionRule;
import com.el_redstoniano.grids_and_trims_wow.rules.entity_types.EntityTypeRule;
import com.el_redstoniano.grids_and_trims_wow.utils.ChunkUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class ChunkGeneratorManager {
    private final GridConfig gridConfig;
    private final BlockProtectionRule rules;
    private final DimensionRule dimensionRules;
    private final EntityTypeRule entityTypeRules;

    public ChunkGeneratorManager(GridConfig gridConfig, BlockProtectionRule blockRules, DimensionRule dimensionRules, EntityTypeRule entityTypeRules) {
        this.gridConfig = gridConfig;
        this.rules = blockRules;
        this.dimensionRules = dimensionRules;
        this.entityTypeRules = entityTypeRules;
    }

    public Set<BlockPos> searchForBlocksBehindAttachedEntity(Entity loadedEntity, Identifier dimensionId) {
        if (!dimensionRules.matches(dimensionId))
            return Set.of();
        Predicate<Entity> predicate = entityTypeRules::matches;

        return predicate.test(loadedEntity)
                ? ChunkUtils.findBlocksBehindAttachedBlockEntity(loadedEntity).collect(Collectors.toSet())
                : Set.of();
    }

    /*public Set<BlockPos> searchForBlockAttachedEntities(Stream<Entity> loadedEntities, ChunkProcessingContext ctx) {
        if (!dimensionRules.matches(ctx.getDimensionId()))
            return Set.of();

        // Filter by which attached entities can be processed
        //Predicate<Entity> filterPredicate = entity -> entity instanceof AbstractDecorationEntity;

        return loadedEntities.filter(entityTypeRules::matches)
                .flatMap(ChunkUtils::findBlocksBehindAttachedBlockEntities)
                .collect(Collectors.toSet());
    }*/

    public void startRemovingBlocks(LevelChunk levelChunk, MinecraftServer server, ChunkProcessingContext chunkContext) {
        // Avoid null checks if the chunk for some reason didn't go through the CustomChunkGeneratingMixin
        ChunkProcessingContext validatedChunkContext = chunkContext != null ? chunkContext : new ChunkProcessingContext();

        // Block pos needs to be mutable here to avoid creating new blockPos objects each iteration and lowering performance
        BlockPos.MutableBlockPos globalBlockPos = new BlockPos.MutableBlockPos();
        ChunkPos chunkPos = levelChunk.getPos();
        //Starting iterating over local x y z coordinates
        for (int x = 0; x <= 15; x++) {
            for (int y = levelChunk.getMinY(); y <= levelChunk.getMaxY(); y++) {
                for (int z = 0; z <= 15; z++) {
                    //BlockPos globalBlockPos = levelChunk.getPos().getBlockAt(x, y, z);
                    globalBlockPos.set(chunkPos.getBlockX(x), y, chunkPos.getBlockZ(z));
                    processPosition(globalBlockPos, levelChunk, server, validatedChunkContext);
                }
            }
        }
        // Remove all pending block entities that no longer exists inside blocks, this avoids spamming warnings on the console
        ((ChunkAccessAccessor) levelChunk).gatWOW$getPendingBlockEntities().keySet()
                .removeIf(blockPos -> !levelChunk.getBlockState(blockPos).hasBlockEntity());
    }

    private void processPosition(BlockPos globalBlockPos, LevelChunk levelChunk,
                                 MinecraftServer server, ChunkProcessingContext chunkContext) {

        if (!gridConfig.keeps(globalBlockPos)) { // If block will get removed
            BlockState blockState = levelChunk.getBlockState(globalBlockPos);
            if (!rules.protects(globalBlockPos, blockState, chunkContext)) {
                // Don't remove blocks that meets rules built from the ProtectionRuleFactory
                ChunkUtils.removeBlock(globalBlockPos, globalBlockPos, levelChunk);
            }
        } else { // Checking non-replaced block areas
            BlockState blockState = levelChunk.getBlockState(globalBlockPos);
            scheduleLeavesPersistent(blockState, globalBlockPos, server, levelChunk);
        }
    }

    private void scheduleLeavesPersistent(BlockState blockState, BlockPos localBlockPos, MinecraftServer server, LevelChunk levelChunk) {
        if (blockState.getBlock() instanceof LeavesBlock leavesBlock) { // Check if block is leaves
            BlockPos leavesPos = localBlockPos.immutable(); // Copia inmutable (evita cambiar la posición en localBlockPos en caso de que)
            server.schedule(new TickTask(server.getTickCount(), () -> {     // se haya cambiado algo de la posición
                ChunkUtils.setLeavesPersistent(levelChunk, leavesPos , leavesBlock);
                //worldChunk.setBlockState(blockPos, blockState.withIfExists(Properties.PERSISTENT, true));
            }));  // Changing leaves persistent state to true 1 tick after the chunk is loaded.
            // If this is done earlier, the game/world loading process will suffer a deadlock
        }
    }
}
