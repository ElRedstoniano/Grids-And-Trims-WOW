package com.el_redstoniano.grids_and_trims_wow.model;

import com.el_redstoniano.grids_and_trims_wow.saveddata.SupportBlockOnChunkBordersData;
import net.minecraft.resources.Identifier;

import java.util.concurrent.ConcurrentHashMap;

public class DimensionContext {

    // Uses the dimensions' Identifier as an id/key of the map, so it avoids to share a common data between all dimensions
    private final ConcurrentHashMap<Identifier, SupportBlockOnChunkBordersData> concurrentData = new ConcurrentHashMap<>();

    public DimensionContext() {
    }

    public void removeConcurrentData(Identifier id) {
        this.concurrentData.remove(id);
    }

    public void saveConcurrentData(Identifier id, SupportBlockOnChunkBordersData data) {
        this.concurrentData.put(id, data);
    }

    public SupportBlockOnChunkBordersData obtainConcurrentData(Identifier id) {
        return concurrentData.get(id);
    }
}
