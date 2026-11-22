package com.el_redstoniano.grids_and_trims_wow.saveddata;

import com.el_redstoniano.grids_and_trims_wow.GridsAndTrims;
import com.el_redstoniano.grids_and_trims_wow.model.SupportBlockOnChunkHolder;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class SupportBlockOnChunkBordersData extends SavedData {
    public static final Codec<SupportBlockOnChunkBordersData> CODEC = SupportBlockOnChunkHolder.CODEC.listOf()
            .xmap(
                    SupportBlockOnChunkBordersData::toData,
                    SupportBlockOnChunkBordersData::toHolders
            );

    private final ConcurrentHashMap<ChunkPos, Set<BlockPos>> positionsHolder;
    //  Set<BlockPos> Avoids duplicates and can be modified in hot

    public SupportBlockOnChunkBordersData(final ConcurrentHashMap<ChunkPos, Set<BlockPos>> positionsHolder) {
        this.positionsHolder = positionsHolder;
    }

    public SupportBlockOnChunkBordersData() {
        this.positionsHolder = new ConcurrentHashMap<>();
    }

    public void registerChunkPositions(ChunkPos pos, Set<BlockPos> blockPosList) {
        if (!blockPosList.isEmpty()) {
            // Since the collection inside ('existing') is already concurrent, mutating existing elements within `compute` is safe.
            positionsHolder.compute(pos, (chunkPos, existing) -> {
                Set<BlockPos> set = existing == null ? ConcurrentHashMap.newKeySet() // Wraps the lists into a ConcurrentHashMap.newKeySet() so its safe to edit by multiple threads (if needed)
                        : existing;
                set.addAll(blockPosList);
                return set;
            });
            setDirty();
        }
    }

    public Set<BlockPos> consumeChunkPositions(ChunkPos pos){
        Set<BlockPos> blockPosSet = positionsHolder.remove(pos);
        if (blockPosSet == null) {
            return Set.of();
        }
        setDirty();
        return blockPosSet;
    }

    public static final SavedDataType<SupportBlockOnChunkBordersData> TYPE = new SavedDataType<>(
            GridsAndTrims.id("support_block_on_chunk_borders_data"),
            SupportBlockOnChunkBordersData::new,
            CODEC,
            null // A data fixer, which is not needed here.
    );

    private static SupportBlockOnChunkBordersData toData(List<SupportBlockOnChunkHolder> list){
        ConcurrentHashMap<ChunkPos, Set<BlockPos>> positionsHolder = new ConcurrentHashMap<>();
        for (SupportBlockOnChunkHolder holder : list) {         // Why using newKeySet() and not new HashSet<>():
            Set<BlockPos> set = ConcurrentHashMap.newKeySet(); // newKeySet() is safe for being edited by multiple threads simultaneously, which is needed here.
            set.addAll(holder.supportBlocks());             // addAll returns boolean, so its ignored and later the set is introduced into positionsHolder
            positionsHolder.put(holder.chunkPos(), set);
        }
        return new SupportBlockOnChunkBordersData(positionsHolder);
    }

    private List<SupportBlockOnChunkHolder> toHolders() {
        List<SupportBlockOnChunkHolder> list = new ArrayList<>();
        this.positionsHolder.forEach(
                (key, value) -> list.add(new SupportBlockOnChunkHolder(key, value.stream().toList()))
        );
        return list;
    }
}
