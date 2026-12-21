package dev.pewienkot.powerDrills.drill;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Everything that is saved on a drill item: its kind, fuel, creator, installed upgrades and mined blocks.
 * Read and written by {@link DrillManager}.
 */
public class DrillData {

    // ====================================== FIELDS

    private final String id;
    private int fuel;
    private final @Nullable UUID owner;
    private final String ownerName;
    private long blocks;

    /** Ids of the upgrades in the slots, <code>null</code> = an empty slot **/
    private final String[] slots = new String[DrillType.MAX_SLOTS];

    public DrillData(String id, int fuel, @Nullable UUID owner, String ownerName, long blocks) {
        this.id = id;
        this.fuel = fuel;
        this.owner = owner;
        this.ownerName = ownerName;
        this.blocks = blocks;
    }

    // ====================================== ACCESS

    /** @return Id of the {@link DrillType} **/
    public String id() {
        return id;
    }

    public int fuel() {
        return fuel;
    }

    public void setFuel(int fuel) {
        this.fuel = Math.max(0, fuel);
    }

    /** @return UUID of the creator, <code>null</code> if unknown **/
    public @Nullable UUID owner() {
        return owner;
    }

    /** @return Name of the creator **/
    public String ownerName() {
        return ownerName;
    }

    /** @return Blocks counted by the StatTrak upgrade **/
    public long blocks() {
        return blocks;
    }

    public void addBlocks(long amount) {
        blocks += amount;
    }

    // ====================================== SLOTS

    /** @return Id of the upgrade in the slot, <code>null</code> if it is empty **/
    public @Nullable String slot(int index) {
        return index >= 0 && index < slots.length ? slots[index] : null;
    }

    public void setSlot(int index, @Nullable String upgradeId) {
        if (index >= 0 && index < slots.length) slots[index] = upgradeId;
    }

    /** @return Ids of all installed upgrades **/
    public List<String> installed() {
        List<String> ids = new ArrayList<>();
        for (String slot : slots) if (slot != null) ids.add(slot);
        return ids;
    }

    /** @return How many slots are taken **/
    public int slotsUsed() {
        return installed().size();
    }

}
