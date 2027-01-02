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
package de.datenente.cyberente.space.guards;

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.space.guards.GuardModel.Joint;
import de.datenente.cyberente.space.guards.GuardModel.Pose;
import de.datenente.cyberente.space.vehicles.bedrock.BedrockStand;
import io.papermc.paper.entity.TeleportFlag;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.jspecify.annotations.Nullable;

/**
 * The {@link GuardModel} of one mob. Who has the pack sees it instead of the mob, which does everything else: it walks, is hit and
 * shoots. Runs on the timer of the mob and is gone with it; nothing is saved.
 */
final class GuardBody implements Consumer<TaskHandle> {

    static final long PERIOD_TICKS = 2;

    /** As long as until the next step, and a little more: then nothing jerks. */
    private static final int GLIDE_TICKS = 3;

    /** The pack may be loaded long after the join. */
    private static final int LOOK_EVERY_RUNS = 5;

    /** The game has told what the mob wears by then. */
    private static final int DRESS_AT_RUN = 2;

    /** Further away nobody sees a mob (blocks). */
    private static final double SEEN = 128;

    private static final double EXACT = 0.01;

    /** Between the head and the name (blocks). */
    private static final double NAME_GAP = 0.35;

    /** Of the legs: degrees, and how much further a step is after a block. */
    private static final float STRIDE = 32;

    private static final double STEPS_PER_BLOCK = 2.6;

    /** It flinches for so long when it is hit (ticks), and so far (degrees). */
    private static final int FLINCH_TICKS = 6;

    private static final float FLINCH = -14;

    private final GuardBodies bodies;
    private final Mob mob;
    private final GuardModel model;

    /** The first carries all others. */
    private final Map<Joint, ItemDisplay> parts = new EnumMap<>(Joint.class);

    private final List<Entity> java = new ArrayList<>();
    private @Nullable Interaction box;

    /** A stand that wears all of it and the name: Bedrock knows no item displays. */
    private final List<Entity> bedrock = new ArrayList<>();

    private Location place;
    private Pose shown;
    private double walked;
    private int runs;

    GuardBody(GuardBodies bodies, Mob mob, GuardModel model) {
        this.bodies = bodies;
        this.mob = mob;
        this.model = model;
        this.place = feet();
        this.shown = pose(0);
    }

    @Override
    public void accept(TaskHandle task) {
        if (!this.mob.isValid()) {
            if (this.mob.isDead() && !this.java.isEmpty()) puff();
            clear();
            task.cancel();
            return;
        }
        if (this.runs % LOOK_EVERY_RUNS == 0) look();
        // Who was near when it came got to know it before it had a model
        if (this.runs == DRESS_AT_RUN) this.mob.getTrackedBy().forEach(this::dress);
        this.runs++;
        move();
    }

    private void puff() {
        double half = this.mob.getHeight() / 2;
        this.mob
                .getWorld()
                .spawnParticle(Particle.POOF, this.place.clone().add(0, half, 0), 20, 0.3, half / 2, 0.3, 0.02);
    }

    /** From any thread. */
    void clear() {
        this.java.forEach(this.bodies::remove);
        this.java.clear();
        this.parts.clear();
        this.bedrock.forEach(this.bodies::remove);
        this.bedrock.clear();
        this.box = null;
    }

    // region Viewers
    /** Everybody near gets what he can see. */
    private void look() {
        List<Player> players = this.mob.getWorld().getPlayers().stream()
                .filter(Bukkit::isOwnedByCurrentRegion)
                .filter(player -> player.getLocation().distanceSquared(this.place) < SEEN * SEEN)
                .toList();
        List<Player> withPack = players.stream().filter(this.bodies::seesModel).toList();
        if (withPack.isEmpty() && !this.java.isEmpty()) clear();
        // Somebody may have removed a part with a command
        if (!Stream.concat(this.java.stream(), this.bedrock.stream()).allMatch(Entity::isValid)) clear();
        if (!withPack.isEmpty() && this.java.isEmpty()) spawnParts();
        boolean wantsStand = !this.model.isWorn() && players.stream().anyMatch(this.bodies::seesBedrock);
        if (wantsStand && this.bedrock.isEmpty()) spawnStand();
        for (Player player : players) {
            boolean seesModel = withPack.contains(player);
            boolean seesStand = !this.bedrock.isEmpty() && this.bodies.seesBedrock(player);
            for (Entity part : this.java) this.bodies.set(player, part, seesModel);
            for (Entity part : this.bedrock) this.bodies.set(player, part, seesStand);
            this.bodies.set(player, this.mob, !seesModel && !seesStand);
        }
    }

    /** For a Bedrock player who sees the mob itself from now on. */
    void dress(Player player) {
        if (!this.model.isWorn() || !this.mob.isValid() || !this.bodies.seesBedrock(player)) return;
        player.sendEquipmentChange(
                this.mob, Map.of(EquipmentSlot.HEAD, this.model.bedrockItem(), EquipmentSlot.CHEST, ItemStack.empty()));
    }
    // endregion

    // region Parts
    private void spawnParts() {
        for (Joint joint : GuardModel.joints()) {
            ItemDisplay part = this.mob.getWorld().spawn(this.place, ItemDisplay.class, display -> {
                prepare(display);
                display.setItemStack(this.model.item(joint));
                display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                display.setTransformation(this.model.place(joint, this.shown));
            });
            this.parts.put(joint, part);
            this.java.add(part);
        }
        Component name = this.mob.customName();
        if (name != null) this.java.add(spawnName(name, this.place, nameHeight()));
        this.box = spawnBox();
        this.java.add(this.box);
        Entity carrier = this.java.getFirst();
        this.java.stream().skip(1).forEach(carrier::addPassenger);
    }

    private void prepare(Display display) {
        this.bodies.mark(display);
        display.setVisibleByDefault(false);
        display.setInterpolationDuration(GLIDE_TICKS);
        display.setTeleportDuration(GLIDE_TICKS);
    }

    private double nameHeight() {
        return this.mob.getHeight() + NAME_GAP;
    }

    private TextDisplay spawnName(Component name, Location place, double height) {
        return this.mob.getWorld().spawn(place, TextDisplay.class, display -> {
            prepare(display);
            display.text(name);
            display.setBillboard(Display.Billboard.CENTER);
            Transformation usual = display.getTransformation();
            usual.getTranslation().set(0, (float) height, 0);
            display.setTransformation(usual);
        });
    }

    /** What is hidden cannot be clicked: this takes it for the mob, see {@link GuardHits}. */
    private Interaction spawnBox() {
        return this.mob.getWorld().spawn(this.place, Interaction.class, made -> {
            this.bodies.mark(made);
            made.setVisibleByDefault(false);
            made.setInteractionWidth((float) this.mob.getWidth());
            made.setInteractionHeight((float) this.mob.getHeight());
        });
    }

    private void spawnStand() {
        this.bedrock.add(BedrockStand.spawn(this.mob.getWorld(), standing(), this.model.bedrockItem(), made -> {
            this.bodies.mark(made);
            made.setVisibleByDefault(false);
        }));
        Component name = this.mob.customName();
        if (name != null) this.bedrock.add(spawnName(name, aboveHead(), 0));
    }

    boolean isBox(Entity entity) {
        return entity.equals(this.box);
    }

    Mob mob() {
        return this.mob;
    }
    // endregion

    // region Movement
    private Location feet() {
        Location feet = this.mob.getLocation();
        feet.setRotation(0, 0);
        return feet;
    }

    private Location standing() {
        Location standing = this.place.clone();
        standing.setYaw(this.shown.look());
        return standing;
    }

    private Location aboveHead() {
        return this.place.clone().add(0, nameHeight(), 0);
    }

    private Pose pose(float step) {
        Location look = this.mob.getLocation();
        // One that only turns on the spot has no steps to follow with its body
        float body = this.model.isWorn() ? this.mob.getBodyYaw() : look.getYaw();
        boolean flinches = this.mob.getNoDamageTicks() > this.mob.getMaximumNoDamageTicks() - FLINCH_TICKS;
        return new Pose(body, look.getYaw(), look.getPitch() + (flinches ? FLINCH : 0), step);
    }

    private void move() {
        Location now = feet();
        double way = Math.hypot(now.getX() - this.place.getX(), now.getZ() - this.place.getZ());
        boolean isMoved = now.distanceSquared(this.place) > EXACT * EXACT;
        this.walked = way > EXACT ? this.walked + way : 0;
        Pose pose = pose((float) (STRIDE * Math.sin(this.walked * STEPS_PER_BLOCK)));
        boolean isTurned = !pose.isLike(this.shown);
        if (isMoved) this.place = now;
        if (isTurned) this.shown = pose;
        if (isMoved && !this.java.isEmpty()) {
            this.java.getFirst().teleportAsync(now, TeleportCause.PLUGIN, TeleportFlag.EntityState.RETAIN_PASSENGERS);
        }
        if (isTurned) {
            this.parts.forEach((joint, part) -> {
                part.setInterpolationDelay(0);
                part.setTransformation(this.model.place(joint, pose));
            });
        }
        if (!isMoved && !isTurned) return;
        for (Entity part : this.bedrock) {
            part.teleportAsync(part instanceof TextDisplay ? aboveHead() : standing());
        }
    }
    // endregion
}
