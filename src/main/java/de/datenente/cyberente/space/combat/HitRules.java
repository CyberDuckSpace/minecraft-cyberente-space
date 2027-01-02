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
package de.datenente.cyberente.space.combat;

import de.datenente.cyberente.party.Party;
import de.datenente.cyberente.party.PartySetting;
import de.datenente.cyberente.space.SpaceKeys;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.jspecify.annotations.Nullable;

/**
 * Who may be hit where, the same for every weapon of the plugin: everybody, players too, except in protected zones
 * (User, 2026-12-28). Everybody can shoot there, but it hurts nobody inside, and outside only monsters. The party of the attacker is safe as long as it does not allow damage, their pets as well.
 *
 * <p>The damage itself is a normal hit of the attacker: the world decides about PvP, other plugins can cancel it, and loot,
 * experience and the kill belong to the attacker.
 */
public final class HitRules {
    /** Of the datapack in the jar: like a hit, but normal shields do not stop it. */
    static final NamespacedKey LASER = SpaceKeys.of("laser");

    private final Predicate<Location> isProtected;
    private final Function<UUID, Optional<Party>> partyOf;
    private final BooleanSupplier piercesShields;
    private final ToDoubleFunction<LivingEntity> laserShare;

    /**
     * @param isProtected the zones where nobody is hit; from any thread
     * @param partyOf the party of a player
     */
    public HitRules(Predicate<Location> isProtected, Function<UUID, Optional<Party>> partyOf) {
        this(isProtected, partyOf, () -> false, target -> 1);
    }

    /**
     * @param piercesShields whether lasers go through normal shields; those made for it stop them in any case
     * @param laserShare what armor against lasers leaves of their damage, from 0 to 1
     */
    public HitRules(
            Predicate<Location> isProtected,
            Function<UUID, Optional<Party>> partyOf,
            BooleanSupplier piercesShields,
            ToDoubleFunction<LivingEntity> laserShare) {
        this.isProtected = isProtected;
        this.partyOf = partyOf;
        this.piercesShields = piercesShields;
        this.laserShare = laserShare;
    }

    /** Whether nobody is hit here. From any thread. */
    public boolean isProtected(Location place) {
        return this.isProtected.test(place);
    }

    /** On the region of the attacker; what belongs to another region cannot be hit. */
    public boolean canHit(LivingEntity attacker, Entity target) {
        return canHit(attacker, attacker.getLocation(), target);
    }

    /**
     * The same for what is on its way for a while.
     *
     * @param start where the attacker was when it began: leaving a protected zone afterwards changes nothing
     */
    public boolean canHit(LivingEntity attacker, Location start, Entity target) {
        return Bukkit.isOwnedByCurrentRegion(target) && isAllowed(attacker, start, target);
    }

    boolean isAllowed(LivingEntity attacker, Location start, Entity target) {
        return target instanceof LivingEntity living
                && !living.equals(attacker)
                && isVulnerable(living)
                && !(living instanceof Player player && !isFairGame(attacker, player))
                && !isFriend(attacker, living)
                && !isProtected(living.getLocation())
                && (living instanceof Enemy || !isProtected(start) && !isProtected(attacker.getLocation()));
    }

    /** Seats, figures and everything else the plugins need themselves are invulnerable. */
    private static boolean isVulnerable(LivingEntity target) {
        return !target.isDead() && !target.isInvulnerable() && !(target instanceof ArmorStand);
    }

    /** Nobody finds hidden ones by shooting. */
    private static boolean isFairGame(LivingEntity attacker, Player target) {
        return !target.getGameMode().isInvulnerable()
                && (!(attacker instanceof Player player) || player.canSee(target));
    }

    private boolean isFriend(LivingEntity attacker, LivingEntity target) {
        if (target instanceof Player player) return isSpared(attacker, player.getUniqueId());
        if (!(target instanceof Tameable pet) || !pet.isTamed()) return false;
        UUID owner = pet.getOwnerUniqueId();
        return owner != null && (owner.equals(attacker.getUniqueId()) || isSpared(attacker, owner));
    }

    private boolean isSpared(LivingEntity attacker, UUID other) {
        return this.partyOf
                .apply(attacker.getUniqueId())
                .filter(party -> party.contains(other) && !party.has(PartySetting.DAMAGE))
                .isPresent();
    }

    /** On the region of both. Who is no player, for example a guard, hits like a mob. */
    public static void hurt(LivingEntity attacker, LivingEntity target, double damage) {
        hurt(attacker, target, damage, usual(attacker));
    }

    /**
     * The same for a laser. Everything that shoots lasers comes here, hand weapons, vehicles and creatures: this is the one
     * place where shields and armor against lasers count.
     */
    public void hurtByLaser(LivingEntity attacker, LivingEntity target, double damage) {
        DamageType laser = this.piercesShields.getAsBoolean() ? laser() : null;
        hurt(attacker, target, laserDamage(target, damage), laser == null ? usual(attacker) : laser);
    }

    /** What armor against lasers leaves of it. */
    double laserDamage(LivingEntity target, double damage) {
        return damage * this.laserShare.applyAsDouble(target);
    }

    private static DamageType usual(LivingEntity attacker) {
        return attacker instanceof Player ? DamageType.PLAYER_ATTACK : DamageType.MOB_ATTACK;
    }

    /** Null if the datapack could not be loaded. */
    private static @Nullable DamageType laser() {
        return RegistryAccess.registryAccess()
                .getRegistry(RegistryKey.DAMAGE_TYPE)
                .get(LASER);
    }

    private static void hurt(LivingEntity attacker, LivingEntity target, double damage, DamageType type) {
        target.damage(
                damage,
                DamageSource.builder(type)
                        .withCausingEntity(attacker)
                        .withDirectEntity(attacker)
                        .build());
    }
}
