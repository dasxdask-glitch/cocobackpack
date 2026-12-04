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
    private final Map<UUID, Map<UUID, CompoundTag>> stored = new HashMap<>();
    private final Set<UUID> recalled = new HashSet<>();
    private final Map<UUID, Integer> mythicMisses = new HashMap<>();
    private final Map<UUID, Integer> giftedMisses = new HashMap<>();

    public int giftedMisses(UUID owner) { return giftedMisses.getOrDefault(owner, 0); }

    // First 20 attempts at 1%; increase one percentage point per miss thereafter.
    public int giftedChance(UUID owner) {
        int misses = giftedMisses(owner);
        if (misses >= 99) return 100;
        return Math.min(100, 1 + Math.max(0, misses - 19));
    }

    public void recordDiamond(UUID owner, boolean success) {
        if (success) giftedMisses.remove(owner);
        else giftedMisses.put(owner, Math.min(99, giftedMisses(owner) + 1));
        setDirty();
    }

    public int mythicMisses(UUID owner) { return mythicMisses.getOrDefault(owner, 0); }

    // 0.1% for the first 50 rolls; after 50 misses add 0.5 percentage points per miss.
    // The 250th roll is guaranteed if no Mythic appeared earlier.
    public int mythicChance(UUID owner) {
        int misses = mythicMisses(owner);
        if (misses >= 249) return 10000;
        return Math.min(10000, 10 + Math.max(0, misses - 49) * 50);
    }

    public void recordJelly(UUID owner, boolean mythic) {
        if (mythic) mythicMisses.remove(owner);
        else mythicMisses.put(owner, Math.min(249, mythicMisses(owner) + 1));
        setDirty();
    }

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
        ListTag storage = tag.getList("Stored", Tag.TAG_COMPOUND);
        for (int i=0; i<storage.size(); i++) {
            CompoundTag e = storage.getCompound(i);
            if (e.hasUUID("Owner") && e.hasUUID("Bee")) {
                result.stored.computeIfAbsent(e.getUUID("Owner"), k -> new HashMap<>()).put(e.getUUID("Bee"), e.getCompound("Entity"));
            }
        }
        ListTag modes = tag.getList("Recalled", Tag.TAG_COMPOUND);
        for (int i=0; i<modes.size(); i++) {
            CompoundTag e = modes.getCompound(i);
            if (e.hasUUID("Owner")) result.recalled.add(e.getUUID("Owner"));
        }
        ListTag pity = tag.getList("MythicPity", Tag.TAG_COMPOUND);
        for (int i=0; i<pity.size(); i++) {
            CompoundTag e = pity.getCompound(i);
            if (e.hasUUID("Owner")) result.mythicMisses.put(e.getUUID("Owner"), Math.max(0, Math.min(249, e.getInt("Misses"))));
        }
        ListTag gifting = tag.getList("GiftedPity", Tag.TAG_COMPOUND);
        for (int i=0; i<gifting.size(); i++) {
            CompoundTag e = gifting.getCompound(i);
            if (e.hasUUID("Owner")) result.giftedMisses.put(e.getUUID("Owner"), Math.max(0, Math.min(99, e.getInt("Misses"))));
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
        ListTag storage = new ListTag();
        stored.forEach((owner, map) -> map.forEach((id, snapshot) -> {
            CompoundTag e = new CompoundTag();
            e.putUUID("Owner", owner);
            e.putUUID("Bee", id);
            e.put("Entity", snapshot.copy());
            storage.add(e);
        }));
        tag.put("Stored", storage);
        ListTag modes = new ListTag();
        recalled.forEach(owner -> {
            CompoundTag e = new CompoundTag();
            e.putUUID("Owner", owner);
            modes.add(e);
        });
        tag.put("Recalled", modes);
        ListTag pity = new ListTag();
        mythicMisses.forEach((owner, misses) -> {
            CompoundTag e = new CompoundTag();
            e.putUUID("Owner", owner);
            e.putInt("Misses", misses);
            pity.add(e);
        });
        tag.put("MythicPity", pity);
        ListTag gifting = new ListTag();
        giftedMisses.forEach((owner, misses) -> {
            CompoundTag e = new CompoundTag();
            e.putUUID("Owner", owner);
            e.putInt("Misses", misses);
            gifting.add(e);
        });
        tag.put("GiftedPity", gifting);
        return tag;
    }

    public Set<UUID> ids(UUID owner) { return new HashSet<>(bees.getOrDefault(owner, Set.of())); }
    public boolean recalled(UUID owner) { return recalled.contains(owner); }
    public void setRecalled(UUID owner, boolean value) {
        if (value) recalled.add(owner); else recalled.remove(owner);
        setDirty();
    }
    public Map<UUID, CompoundTag> stored(UUID owner) {
        return new HashMap<>(stored.getOrDefault(owner, Map.of()));
    }
    public boolean isStored(UUID owner, UUID id) { return stored.getOrDefault(owner, Map.of()).containsKey(id); }
    public void store(CompanionBee bee) {
        UUID owner = bee.ownerId();
        if (owner == null) return;
        CompoundTag tag = bee.saveWithoutId(new CompoundTag());
        stored.computeIfAbsent(owner, k -> new HashMap<>()).putIfAbsent(bee.getUUID(), tag);
        add(owner, bee.getUUID());
        setDirty();
    }
    public boolean replaceStored(UUID owner,UUID id,CompoundTag snapshot){
        Map<UUID,CompoundTag> map=stored.get(owner);
        if(map==null||!map.containsKey(id)||!snapshot.hasUUID("CompanionOwner")||!owner.equals(snapshot.getUUID("CompanionOwner")))return false;
        map.put(id,snapshot.copy());setDirty();return true;
    }
    public void unstore(UUID owner, UUID id) {
        Map<UUID, CompoundTag> map = stored.get(owner);
        if (map != null && map.remove(id) != null) {
            if (map.isEmpty()) stored.remove(owner);
            setDirty();
        }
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
