package com.el_redstoniano.grids_and_trims_wow.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;

import java.util.List;

public record SupportBlockOnChunkHolder(ChunkPos chunkPos, List<BlockPos> supportBlocks) {
    public static final Codec<SupportBlockOnChunkHolder> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    //ChunkPos.CODEC.fieldOf("chunkCoords").forGetter(data -> new ChunkPos(data.x, data.z)),
                    ChunkPos.CODEC.fieldOf("chunkCoords").forGetter(SupportBlockOnChunkHolder::chunkPos),
                    BlockPos.CODEC.listOf().fieldOf("positions").forGetter(SupportBlockOnChunkHolder::supportBlocks)
            ).apply(instance, SupportBlockOnChunkHolder::new)
    );
}
