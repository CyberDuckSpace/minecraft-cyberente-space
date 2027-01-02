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
package de.datenente.cyberente.space.town.clicker;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.npc.NpcViewers;
import de.datenente.cyberente.space.sounds.SoundGroup;
import de.datenente.cyberente.space.town.TownFixtures;
import de.datenente.cyberente.space.town.TownPlace;
import de.datenente.cyberente.space.worlds.TickingPlace;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A large biscuit beside the first jetty. Who hits it has one more biscuit, and that is all: see {@link ClickerScore}. Everything of
 * it is only there while its chunk is loaded.
 */
public final class QuackClicker implements Listener {

    private static final long CHECK_TICKS = 5 * 20L;

    // Its middle, relative to the middle of the town: over the water between two posts of the jetty
    private static final double X = 4;
    private static final double Y = 2.1;
    private static final double Z = 7.5;

    private static final float SIZE = 1.6F;
    private static final float SIZE_WHEN_HIT = 1.25F;
    private static final int HIT_TICKS = 2;

    /** Of its lower edge, over the middle. */
    private static final double LABEL = 1;

    private static final String VOICE = "cyberente:duck.quack";
    private static final float VOLUME = 0.5F;
    private static final Display.Brightness BRIGHT = new Display.Brightness(15, 15);

    /**
     * What belongs to one of them.
     *
     * @param biscuit for Java
     * @param small for Bedrock, which shows no {@link ItemDisplay}
     */
    private record Parts(Interaction target, ItemDisplay biscuit, Item small, TextDisplay label) {

        boolean isComplete() {
            return all().stream().allMatch(Entity::isValid);
        }

        List<Entity> all() {
            return List.of(this.target, this.biscuit, this.small, this.label);
        }
    }

    private final Plugin plugin;
    private final TaskScheduler scheduler;
    private final Messages messages;
    private final TownFixtures fixtures;
    private final NpcViewers viewers;
    private final BooleanSupplier enabled;

    /** By the world. */
    private final Map<UUID, TownPlace> towns = new ConcurrentHashMap<>();

    /** By the world; each only on the region of its place. */
    private final Map<UUID, Parts> parts = new ConcurrentHashMap<>();

    /** @param enabled whether it is there at the moment; asked again and again */
    public QuackClicker(
            Plugin plugin,
            TaskScheduler scheduler,
            Messages messages,
            TownFixtures fixtures,
            NpcViewers viewers,
            BooleanSupplier enabled) {
        this.plugin = plugin;
        this.scheduler = scheduler;
        this.messages = messages;
        this.fixtures = fixtures;
        this.viewers = viewers;
        this.enabled = enabled;
    }

    /** Once. */
    public void start() {
        this.scheduler.runGlobalTimer(timer -> check(), CHECK_TICKS, CHECK_TICKS);
    }

    /** A town is finished. */
    public void putInto(TownPlace town) {
        this.towns.put(town.world(), town);
    }

    private static Location place(World world, TownPlace town) {
        return new Location(
                world,
                town.middle().x() + X,
                town.middle().y() + Y,
                town.middle().z() + Z);
    }

    // region Entities
    /** On the global region. */
    private void check() {
        boolean isOn = this.enabled.getAsBoolean();
        this.towns.forEach((id, town) -> {
            World world = Bukkit.getWorld(id);
            if (world == null) return;
            Location place = place(world, town);
            if (!world.isChunkLoaded(place.getBlockX() >> 4, place.getBlockZ() >> 4)) return;
            this.scheduler.runAt(place, () -> {
                if (isOn) keep(place);
                else clear(world);
            });
        });
    }

    private void keep(Location place) {
        if (!TickingPlace.isOpen(place)) return;
        World world = place.getWorld();
        Parts present = this.parts.get(world.getUID());
        if (present == null || !present.isComplete()) {
            clear(world);
            present = spawn(place);
            this.parts.put(world.getUID(), present);
        }
        for (Player player : world.getPlayers()) {
            if (this.viewers.bedrock().test(player)) player.showEntity(this.plugin, present.small());
        }
    }

    private void clear(World world) {
        Parts old = this.parts.remove(world.getUID());
        if (old != null) old.all().forEach(Entity::remove);
    }

    private Parts spawn(Location place) {
        World world = place.getWorld();
        Interaction target = world.spawn(place.clone().subtract(0, SIZE / 2, 0), Interaction.class, made -> {
            this.fixtures.mark(made);
            made.setInteractionWidth(SIZE);
            made.setInteractionHeight(SIZE);
            made.setResponsive(true);
        });
        ItemDisplay biscuit = world.spawn(place, ItemDisplay.class, made -> {
            this.fixtures.mark(made);
            made.setItemStack(ItemStack.of(Material.COOKIE));
            made.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            made.setBillboard(Display.Billboard.VERTICAL);
            made.setBrightness(BRIGHT);
            made.setTransformation(scaled(SIZE));
        });
        Item small = world.spawn(place, Item.class, made -> {
            this.fixtures.mark(made);
            made.setVisibleByDefault(false);
            made.setItemStack(ItemStack.of(Material.COOKIE));
            made.setGravity(false);
            made.setCanPlayerPickup(false);
            made.setCanMobPickup(false);
            made.setUnlimitedLifetime(true);
            made.setInvulnerable(true);
        });
        TextDisplay label = world.spawn(place.clone().add(0, LABEL, 0), TextDisplay.class, made -> {
            this.fixtures.mark(made);
            made.setBillboard(Display.Billboard.VERTICAL);
            made.setBrightness(BRIGHT);
            made.text(Component.join(JoinConfiguration.newlines(), this.messages.lines("town.clicker.label")));
        });
        return new Parts(target, biscuit, small, label);
    }

    private static Transformation scaled(float size) {
        return new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(size), new Quaternionf());
    }
    // endregion

    // region Hits
    /** Tapping on a phone is an attack, too. */
    @EventHandler(priority = EventPriority.LOW)
    public void onAttack(PrePlayerAttackEntityEvent event) {
        Entity hit = event.getAttacked();
        Parts clicked = this.parts.get(hit.getWorld().getUID());
        if (clicked == null || !clicked.target().equals(hit)) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (player.getGameMode() != GameMode.SPECTATOR && this.enabled.getAsBoolean()) hit(player, clicked);
    }

    private void hit(Player player, Parts clicked) {
        long biscuits = ClickerScore.add(player);
        player.sendActionBar(
                biscuits == 1
                        ? this.messages.text("town.clicker.first")
                        : this.messages.text(
                                "town.clicker.count",
                                NumberFormat.getIntegerInstance(Locale.GERMAN).format(biscuits)));
        Location place = clicked.biscuit().getLocation();
        float pitch = ThreadLocalRandom.current().nextFloat(0.8F, 1.4F);
        if (this.viewers.pack().test(player))
            SoundGroup.DUCKS.play(player, place, VOICE, SoundCategory.BLOCKS, VOLUME, pitch);
        else SoundGroup.DUCKS.play(player, place, Sound.ENTITY_CHICKEN_AMBIENT, SoundCategory.BLOCKS, VOLUME, pitch);
        if (ClickerScore.isParty(biscuits)) {
            SoundGroup.DUCKS.play(player, place, Sound.ENTITY_PLAYER_LEVELUP, SoundCategory.BLOCKS, VOLUME, 1);
        }
        // For everybody: it would give an invisible player away
        if (!this.viewers.hidden().test(player)) shake(clicked.biscuit(), place);
    }

    private void shake(ItemDisplay biscuit, Location place) {
        biscuit.getWorld().spawnParticle(Particle.ITEM, place, 4, 0.3, 0.3, 0.3, 0.05, ItemStack.of(Material.COOKIE));
        resize(biscuit, SIZE_WHEN_HIT);
        this.scheduler.runOnLater(biscuit, () -> resize(biscuit, SIZE), null, HIT_TICKS);
    }

    private static void resize(ItemDisplay biscuit, float size) {
        biscuit.setInterpolationDelay(0);
        biscuit.setInterpolationDuration(HIT_TICKS);
        biscuit.setTransformation(scaled(size));
    }
    // endregion
}
