package com.el_redstoniano.grids_and_trims_wow.mixin.chunk;

import com.el_redstoniano.grids_and_trims_wow.GridsAndTrims;
import com.el_redstoniano.grids_and_trims_wow.saveddata.SupportBlockOnChunkBordersData;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ProtoChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Mixin(ProtoChunk.class)
public class ProtoChunkMixin {

    @Inject(method = "addEntity(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"))
    private void onAddEntity(Entity entity, CallbackInfo ci) {
        if (!(entity.level() instanceof ServerLevel serverLevel))
            return;
        Identifier dimensionId = serverLevel.dimension().identifier();

        Map<ChunkPos, Set<BlockPos>> map = new HashMap<>();
        Set<BlockPos> blockPosBehind = GridsAndTrims.getChunkManager()
                .searchForBlocksBehindAttachedEntity( entity, dimensionId);

        if (blockPosBehind.isEmpty()) return;

        blockPosBehind.forEach(pos -> {
            // Each block behind deco entities will compare from which chunk comes and it will store/add all of them in the map
            // Also, the set (HashSet) needs to be mutable for later adding things*/
            map.computeIfAbsent(ChunkPos.containing(pos), (chunkPos) -> new HashSet<>())
                    .add(pos);
        });

        //SupportBlockOnChunkBordersData data = serverLevel.getDataStorage().computeIfAbsent(SupportBlockOnChunkBordersData.TYPE);
        SupportBlockOnChunkBordersData data = GridsAndTrims.getDimensionContext().obtainConcurrentData(dimensionId);
        GridsAndTrims.LOGGER.info(Thread.currentThread().getName() + " - Dimension: " + dimensionId + " ChunkPos: " +
                entity.chunkPosition() + " Nº de posiciones: " + blockPosBehind.size());
        if (data != null) map.forEach(data::registerChunkPositions);
        // May be null on excluded dimensions
    }
}
