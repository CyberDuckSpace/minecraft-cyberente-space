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
package de.datenente.cyberente.space.life;

import de.datenente.cyberente.platform.BedrockPlayers;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.life.VerdaniaAnimal.Look;
import de.datenente.cyberente.space.life.VerdaniaAnimal.Neck;
import de.datenente.cyberente.space.life.VerdaniaAnimal.Part;
import de.datenente.cyberente.utils.CustomItem;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Animals;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * What glows on a {@link VerdaniaAnimal}, made like the helmet of the moon cows: displays ride along and turn with body and head,
 * and for Bedrock players, who see no displays, an invisible stand wears everything as one item. Also its voice and the sparks
 * around it.
 *
 * <p>Runs on the scheduler of the first display and removes itself when the animal is gone. Not saved: {@link AnimalLooks} puts it
 * on again.
 */
final class AnimalLook implements Consumer<TaskHandle> {

    /** What all of them need. */
    record Services(Plugin plugin, TaskScheduler scheduler, BedrockPlayers bedrockPlayers, Predicate<Player> hasPack) {}

    private static final long PERIOD_TICKS = 2;
    private static final int INTERPOLATION_TICKS = 3;

    /** Runs between two looks for Bedrock players who do not see the stand yet (5 s). */
    private static final int SHOW_EVERY_RUNS = 50;

    private static final int GLOW_EVERY_RUNS = 12;

    /** Runs between two calls (12 to 40 s). */
    private static final int MIN_SILENCE = 120;

    private static final int MAX_SILENCE = 400;

    private static final double HEARD = 20;

    /** Smaller turns are not worth a packet. */
    private static final float MIN_TURN = 1.5f;

    /** The light of the parts, whatever is around them. */
    private static final Display.Brightness BRIGHT = new Display.Brightness(15, 15);

    /** @param body where it looks to, like {@code head} and {@code pitch} in degrees */
    record Pose(float body, float head, float pitch) {

        static Pose of(Animals animal) {
            Location place = animal.getLocation();
            return new Pose(animal.getBodyYaw(), place.getYaw(), place.getPitch());
        }

        boolean isLike(Pose other) {
            return Math.abs(this.body - other.body) < MIN_TURN
                    && Math.abs(this.head - other.head) < MIN_TURN
                    && Math.abs(this.pitch - other.pitch) < MIN_TURN;
        }
    }

    private final Services services;
    private final VerdaniaAnimal kind;
    private final List<ItemDisplay> displays;
    private final ArmorStand bedrockBody;
    private Pose shown;
    private int runs;
    private int nextCall;

    private AnimalLook(
            Services services, VerdaniaAnimal kind, List<ItemDisplay> displays, ArmorStand bedrockBody, Pose pose) {
        this.services = services;
        this.kind = kind;
        this.displays = displays;
        this.bedrockBody = bedrockBody;
        this.shown = pose;
        this.nextCall = silence();
    }

    private static int silence() {
        return ThreadLocalRandom.current().nextInt(MIN_SILENCE, MAX_SILENCE);
    }

    static boolean isWornBy(Animals animal) {
        return animal.getPassengers().stream().anyMatch(ItemDisplay.class::isInstance);
    }

    /** For a grown-up one. On its region. */
    static void putOn(Animals animal, VerdaniaAnimal kind, Services services) {
        Pose pose = Pose.of(animal);
        Location place = animal.getLocation();
        place.setYaw(0f);
        place.setPitch(0f);
        List<ItemDisplay> displays = new ArrayList<>();
        for (Part part : kind.look().parts()) {
            displays.add(animal.getWorld().spawn(place, ItemDisplay.class, display -> {
                display.setItemStack(PackLook.of(part.material(), part.name()));
                display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                display.setBrightness(BRIGHT);
                display.setTransformation(transformation(kind.look(), part, pose));
                display.setInterpolationDuration(INTERPOLATION_TICKS);
                display.setPersistent(false);
            }));
        }
        ArmorStand stand = animal.getWorld().spawn(place, ArmorStand.class, body -> {
            body.setVisibleByDefault(false);
            body.setInvisible(true);
            body.setMarker(true);
            body.setInvulnerable(true);
            body.setSilent(true);
            body.setGravity(false);
            body.setPersistent(false);
            body.setRotation(pose.body(), 0f);
            body.getEquipment()
                    .setItem(
                            EquipmentSlot.HEAD,
                            CustomItem.of(Material.PAPER)
                                    .itemModel(kind.itemModel())
                                    .asItemStack());
        });
        displays.forEach(animal::addPassenger);
        animal.addPassenger(stand);
        AnimalLook look = new AnimalLook(services, kind, List.copyOf(displays), stand, pose);
        look.showToBedrockPlayers();
        services.scheduler().runOnTimer(displays.getFirst(), look, null, PERIOD_TICKS, PERIOD_TICKS);
    }

    @Override
    public void accept(TaskHandle task) {
        // A parrot on a shoulder is no entity any more
        if (!(this.displays.getFirst().getVehicle() instanceof Animals animal) || !animal.isValid()) {
            task.cancel();
            this.displays.forEach(AnimalLook::remove);
            remove(this.bedrockBody);
            return;
        }
        this.runs++;
        if (this.runs % SHOW_EVERY_RUNS == 0) showToBedrockPlayers();
        if (this.runs % GLOW_EVERY_RUNS == 0) glow(animal);
        if (this.runs >= this.nextCall) {
            this.nextCall = this.runs + silence();
            call(animal);
        }
        turn(Pose.of(animal));
    }

    private static void remove(Entity part) {
        if (part.isValid()) part.remove();
    }

    private void turn(Pose pose) {
        if (pose.isLike(this.shown)) return;
        this.shown = pose;
        List<Part> parts = this.kind.look().parts();
        for (int index = 0; index < parts.size(); index++) {
            ItemDisplay display = this.displays.get(index);
            display.setInterpolationDelay(0);
            display.setTransformation(transformation(this.kind.look(), parts.get(index), pose));
        }
        if (this.bedrockBody.isValid()) this.bedrockBody.setRotation(pose.body(), 0f);
    }

    private void glow(Animals animal) {
        Location middle = animal.getLocation().add(0, animal.getHeight() / 2, 0);
        double side = animal.getWidth() / 2;
        animal.getWorld().spawnParticle(this.kind.glow(), middle, 1, side, animal.getHeight() / 3, side, 0.005);
    }

    /** The others hear the animal of the game anyway. */
    private void call(Animals animal) {
        Location place = animal.getLocation();
        for (Player player : animal.getTrackedBy()) {
            Location ear = player.getLocation();
            if (ear.getWorld() != place.getWorld() || ear.distanceSquared(place) > HEARD * HEARD) continue;
            if (this.services.hasPack().test(player)) {
                player.playSound(place, this.kind.voice(), SoundCategory.NEUTRAL, 0.7f, animal.isAdult() ? 1f : 1.4f);
            }
        }
    }

    private void showToBedrockPlayers() {
        if (!this.bedrockBody.isValid()) return;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (this.services.bedrockPlayers().isBedrock(player)
                    && player.getWorld().equals(this.bedrockBody.getWorld())) {
                player.showEntity(this.services.plugin(), this.bedrockBody);
            }
        }
    }

    /** Where a part is, seen from where the displays ride. An item looks forward with its north side. */
    static Transformation transformation(Look look, Part part, Pose pose) {
        Quaternionf body = new Quaternionf().rotationY((float) Math.toRadians(-pose.body()));
        Vector3f seat = body.transform(new Vector3f(0, look.seatHeight(), look.seatForward()));
        Neck neck = part.neck();
        Quaternionf rotation = new Quaternionf(body);
        Vector3f place;
        if (neck == null) {
            place = body.transform(new Vector3f(0, part.height(), part.forward()));
        } else {
            rotation = new Quaternionf()
                    .rotationY((float) Math.toRadians(-pose.head()))
                    .rotateX((float) Math.toRadians(pose.pitch()));
            place = rotation.transform(new Vector3f(0, part.height() - neck.height(), part.forward() - neck.forward()))
                    .add(body.transform(new Vector3f(0, neck.height(), neck.forward())));
        }
        return new Transformation(place.sub(seat), rotation, new Vector3f(part.size()), new Quaternionf());
    }
}
