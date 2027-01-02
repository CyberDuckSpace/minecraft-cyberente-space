/*
 * MIT License
 *
 * Copyright (c) 2025 - 2026 KeksGauner, CyberEnte
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package de.datenente.cyberente.space.vehicles.owners;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.party.Party;
import de.datenente.cyberente.space.vehicles.Vehicle;
import java.time.Duration;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.LongSupplier;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.jspecify.annotations.Nullable;

/**
 * Who may do what with a vehicle, the same for all kinds: it belongs to whoever placed it, and only they and their party drive, dye,
 * pack and open it, until it is free ({@link OwnerRules}). Then it belongs to the next one who drives it. Admins always may. Nobody may with one
 * that is lent ({@link Loan}). On the region of the vehicle.
 */
public final class Owners {

    /** Whoever has it may use the vehicles of others. */
    static final String ADMIN_PERMISSION = "cyberente.vehicle.admin";

    /** So often it is saved that the owner still sits in it (ticks): a crash costs them no more than that. */
    static final int SAVE_INTERVAL_TICKS = 20 * 60;

    /** What the server knows about the owners. */
    public interface People {

        /** When they left (ms), empty as long as they are here. */
        OptionalLong leftAt(UUID player);

        @Nullable String name(UUID player);
    }

    /** Reads the saved data of players who are not here: only ask when somebody clicks. */
    public static final People SERVER = new People() {
        @Override
        public OptionalLong leftAt(UUID player) {
            OfflinePlayer owner = Bukkit.getOfflinePlayer(player);
            return owner.isConnected() ? OptionalLong.empty() : OptionalLong.of(owner.getLastSeen());
        }

        @Override
        public @Nullable String name(UUID player) {
            return Bukkit.getOfflinePlayer(player).getName();
        }
    };

    private final OwnerRules rules;
    private final People people;
    private final Function<UUID, Optional<Party>> partyOf;
    private final LongSupplier clock;
    private final Messages messages;

    /**
     * @param partyOf the party of a player
     * @param clock the time (ms)
     */
    public Owners(
            OwnerRules rules,
            People people,
            Function<UUID, Optional<Party>> partyOf,
            LongSupplier clock,
            Messages messages) {
        this.rules = rules;
        this.people = people;
        this.partyOf = partyOf;
        this.clock = clock;
        this.messages = messages;
    }

    // region Who may
    /** Whether they may drive, dye and pack it and reach into its hold. */
    public boolean mayUse(Player player, Vehicle vehicle) {
        if (Loan.isLent(vehicle)) return false;
        return isOwner(player, vehicle)
                || mayDriveInParty(player, vehicle)
                || player.hasPermission(ADMIN_PERMISSION)
                || isFree(vehicle);
    }

    /** Whether somebody who may not {@link #mayUse use} it may take a passenger seat: with somebody who drives it or with its owner. */
    public boolean mayRide(Player player, Vehicle vehicle) {
        if (Loan.isLent(vehicle)) return false;
        return vehicle.driver() != null || isOwnerAboard(vehicle) || mayUse(player, vehicle);
    }

    /** Vehicles from before the owner was saved have none and are free. */
    boolean isFree(Vehicle vehicle) {
        if (Loan.isLent(vehicle)) return false;
        UUID owner = vehicle.owner();
        return owner == null || !isOwnerAboard(vehicle) && freeAt(owner, vehicle) <= this.clock.getAsLong();
    }

    private long freeAt(UUID owner, Vehicle vehicle) {
        long usedAt = OwnerTag.usedAt(data(vehicle)).orElseGet(this.clock);
        return this.rules.freeAt(usedAt, this.people.leftAt(owner));
    }

    private static boolean isOwner(Player player, Vehicle vehicle) {
        return player.getUniqueId().equals(vehicle.owner());
    }

    private static boolean isOwnerAboard(Vehicle vehicle) {
        return vehicle.riders().stream().anyMatch(rider -> isOwner(rider, vehicle));
    }

    /** The party can have the setting that the others only ride. */
    private boolean mayDriveInParty(Player player, Vehicle vehicle) {
        UUID owner = vehicle.owner();
        return owner != null
                && partyWith(player, owner)
                        .filter(party -> party.mayDrive(player.getUniqueId(), owner))
                        .isPresent();
    }

    private Optional<Party> partyWith(Player player, UUID owner) {
        return this.partyOf.apply(player.getUniqueId()).filter(party -> party.contains(owner));
    }

    /** Tells whose it is and when it will be free, or that the party only rides. */
    public void refuse(Player player, Vehicle vehicle) {
        if (Loan.isLent(vehicle)) {
            this.messages.send(player, "vehicle.lent");
            return;
        }
        UUID owner = vehicle.owner();
        if (owner == null) return;
        if (partyWith(player, owner).isPresent()) {
            this.messages.send(player, "vehicle.owner.passenger");
            return;
        }
        String name = this.people.name(owner);
        String shown = name == null ? this.messages.raw("vehicle.owner.unknown") : name;
        if (isOwnerAboard(vehicle)) {
            this.messages.send(player, "vehicle.owner.aboard", shown);
            return;
        }
        Duration left = Duration.ofMillis(freeAt(owner, vehicle) - this.clock.getAsLong());
        this.messages.send(
                player,
                "vehicle.owner.taken",
                shown,
                Math.max(1, left.plusSeconds(59).toMinutes()));
    }
    // endregion

    // region Whose it is
    /** From now on it is theirs. */
    public void give(UUID owner, Vehicle vehicle) {
        vehicle.setOwner(owner);
        save(vehicle);
    }

    /**
     * Somebody who may use it sits down to drive.
     *
     * @return whether it was free and is theirs now
     */
    public boolean claim(Player driver, Vehicle vehicle) {
        if (isOwner(driver, vehicle) || !isFree(vehicle)) return false;
        give(driver.getUniqueId(), vehicle);
        return true;
    }

    /** The vehicle has just been built. If nobody knows when it was last used, the time starts now. */
    public void loaded(Vehicle vehicle) {
        if (vehicle.owner() != null && OwnerTag.usedAt(data(vehicle)).isEmpty()) save(vehicle);
    }

    /** Every tick. */
    public void tick(Vehicle vehicle) {
        if (vehicle.ticks() % SAVE_INTERVAL_TICKS == 0 && isOwnerAboard(vehicle)) save(vehicle);
    }

    /** Somebody got out, no matter from which seat. */
    public void left(Player player, Vehicle vehicle) {
        if (isOwner(player, vehicle)) save(vehicle);
    }

    private void save(Vehicle vehicle) {
        OwnerTag.writeUsedAt(data(vehicle), this.clock.getAsLong());
    }

    private static PersistentDataContainer data(Vehicle vehicle) {
        return vehicle.root().getPersistentDataContainer();
    }
    // endregion
}
