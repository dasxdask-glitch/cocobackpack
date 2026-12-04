package com.example.coconutbackpack;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public final class BeeOwnershipData extends SavedData {
    private static final String NAME = "coconutbackpack_bee_ownership";
    private final Map<UUID, Set<UUID>> bees = new HashMap<>();

    public static BeeOwnershipData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                BeeOwnershipData::load, BeeOwnershipData::new, NAME);
    }

    public static BeeOwnershipData load(CompoundTag tag) {
        BeeOwnershipData result = new BeeOwnershipData();
        ListTag entries = tag.getList("Bees", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompound(i);
            if (entry.hasUUID("Owner") && entry.hasUUID("Bee")) {
                result.bees.computeIfAbsent(entry.getUUID("Owner"), ignored -> new HashSet<>()).add(entry.getUUID("Bee"));
            }
        }
        return result;
    }

    @Override public CompoundTag save(CompoundTag tag) {
        ListTag entries = new ListTag();
        bees.forEach((owner, ids) -> ids.forEach(id -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Owner", owner);
            entry.putUUID("Bee", id);
            entries.add(entry);
        }));
        tag.put("Bees", entries);
        return tag;
    }

    public int count(UUID owner) {
        Set<UUID> ids = bees.get(owner);
        return ids == null ? 0 : ids.size();
    }

    public void add(UUID owner, UUID bee) {
        if (bees.computeIfAbsent(owner, ignored -> new HashSet<>()).add(bee)) setDirty();
    }

    public void remove(UUID owner, UUID bee) {
        Set<UUID> ids = bees.get(owner);
        if (ids != null && ids.remove(bee)) {
            if (ids.isEmpty()) bees.remove(owner);
            setDirty();
        }
    }
}
