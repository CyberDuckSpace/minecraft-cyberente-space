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
package de.datenente.cyberente.space.vehicles.ship.animals;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.space.SpaceKeys;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.entity.EntitySerializationFlag;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Tameable;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * Creatures that are not in the world, but in a ship or in an item: a complete picture of each with its name, colour, age,
 * owner and health. Whoever makes a creature of it must throw the picture away.
 */
public final class AnimalItems {

    /** No recipe takes a disc, and without its music it does nothing. It looks like the spawn egg of the animal. */
    static final Material MATERIAL = Material.MUSIC_DISC_5;

    private static final NamespacedKey ANIMAL = SpaceKeys.of("animal");

    /** More than this is too much for one item (bytes), such as a donkey with full shulker boxes. */
    static final int MAX_SIZE = 32 * 1024;

    private final Messages messages;
    private final Logger logger;

    public AnimalItems(Messages messages, Logger logger) {
        this.messages = messages;
        this.logger = logger;
    }

    // region Creature
    /** Also of those that would not be saved with the world. The creature is still there. */
    static byte[] picture(LivingEntity animal) {
        return Bukkit.getUnsafe().serializeEntity(animal, EntitySerializationFlag.FORCE);
    }

    /** On the region of the place; null if that is not possible, then the picture is still needed. */
    @Nullable Entity spawn(byte[] picture, Location place) {
        try {
            Entity fresh = Bukkit.getUnsafe().deserializeEntity(picture, place.getWorld(), false);
            fresh.setFallDistance(0f);
            return fresh.spawnAt(place, SpawnReason.CUSTOM) ? fresh : null;
        } catch (RuntimeException problem) {
            this.logger.log(Level.SEVERE, "Cannot let an animal out at " + place, problem);
            return null;
        }
    }
    // endregion

    // region Item
    /** The creature of a picture, only to look at: it does not appear in the world. Null if it cannot be read. */
    @Nullable Entity look(byte[] picture, World world) {
        try {
            return Bukkit.getUnsafe().deserializeEntity(picture, world, false);
        } catch (RuntimeException problem) {
            this.logger.log(Level.SEVERE, "Cannot read an animal", problem);
            return null;
        }
    }

    /** Its own name, or what it is. */
    static Component name(Entity animal) {
        Component name = animal.customName();
        return name == null ? kind(animal) : name;
    }

    static Component kind(Entity animal) {
        return Component.translatable(animal.getType().translationKey());
    }

    /** @param animal what the picture shows */
    ItemStack create(byte[] picture, Entity animal) {
        ItemStack item = ItemStack.of(MATERIAL);
        item.unsetData(DataComponentTypes.JUKEBOX_PLAYABLE);
        item.editMeta(meta -> {
            meta.getPersistentDataContainer().set(ANIMAL, PersistentDataType.BYTE_ARRAY, picture);
            meta.setMaxStackSize(1);
            meta.setItemModel(NamespacedKey.minecraft(animal.getType().getKey().getKey() + "_spawn_egg"));
            meta.displayName(name(animal).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
            meta.lore(describe(animal).stream()
                    .map(line -> line.decoration(TextDecoration.ITALIC, false))
                    .toList());
        });
        return item;
    }

    private List<Component> describe(Entity animal) {
        List<Component> lines = new ArrayList<>();
        if (animal.customName() != null) lines.add(this.messages.text("animal.item.kind", kind(animal)));
        if (animal instanceof Ageable ageable && !ageable.isAdult()) lines.add(this.messages.text("animal.item.baby"));
        if (animal instanceof Tameable pet && pet.getOwnerUniqueId() != null) {
            OfflinePlayer owner = Bukkit.getOfflinePlayer(pet.getOwnerUniqueId());
            if (owner.getName() != null) lines.add(this.messages.text("animal.item.owner", owner.getName()));
        }
        if (animal instanceof LivingEntity living) {
            lines.add(this.messages.text("animal.item.health", Math.ceil(living.getHealth()) / 2));
        }
        lines.add(this.messages.text("animal.item.hint"));
        return lines;
    }

    static Optional<byte[]> read(@Nullable ItemStack item) {
        if (item == null || item.getType() != MATERIAL) return Optional.empty();
        return Optional.ofNullable(item.getPersistentDataContainer().get(ANIMAL, PersistentDataType.BYTE_ARRAY));
    }
    // endregion
}
