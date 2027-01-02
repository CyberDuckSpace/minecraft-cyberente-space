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
package de.datenente.cyberente.space.bases.own;

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.bases.BasesCommand;
import de.datenente.cyberente.space.build.AdminItem;
import de.datenente.cyberente.space.build.BuildMode;
import de.datenente.cyberente.space.moon.station.BlockPos;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Chooses the corners of a base: a left click the first one, a right click the second. The admin sees the box as long as he
 * builds; {@link OwnBaseAdmin} makes a base of it.
 */
public final class AreaTool implements AdminItem {

    private static final long SHOW_TICKS = 10;

    /** Further away nobody needs to see it, in blocks. */
    private static final double SIGHT = 64;

    private static final double STEP = 1;
    private static final Particle.DustOptions DUST = new Particle.DustOptions(Color.fromRGB(0xFF_C8_2E), 1.5F);

    /** What an admin has clicked, null until he has. */
    private record Corners(
            World world, @Nullable BlockPos one, @Nullable BlockPos other) {

        Corners with(BlockPos corner, boolean isFirst) {
            return isFirst ? new Corners(this.world, corner, this.other) : new Corners(this.world, this.one, corner);
        }

        Optional<Selection> box() {
            if (this.one == null || this.other == null) return Optional.empty();
            return Optional.of(Selection.of(this.world, this.one, this.other));
        }
    }

    private final Messages messages;
    private final TaskScheduler scheduler;
    private final BuildMode mode;
    private final Map<UUID, Corners> chosen = new ConcurrentHashMap<>();

    public AreaTool(Messages messages, TaskScheduler scheduler, BuildMode mode) {
        this.messages = messages;
        this.scheduler = scheduler;
        this.mode = mode;
    }

    @Override
    public String id() {
        return "base_area";
    }

    @Override
    public Texts texts() {
        return new Texts("build.item.base-area", "build.item.base-area.info");
    }

    @Override
    public String permission() {
        return BasesCommand.ADMIN_PERMISSION;
    }

    @Override
    public ItemStack create() {
        return ItemStack.of(Material.GOLDEN_SHOVEL);
    }

    /** The box an admin has chosen in this world. */
    Optional<Selection> of(Player admin, World world) {
        return Optional.ofNullable(this.chosen.get(admin.getUniqueId()))
                .filter(corners -> corners.world().equals(world))
                .flatMap(Corners::box);
    }

    @Override
    public boolean onClick(Player admin, Click click) {
        Block block = click.block();
        World world = block.getWorld();
        Corners before = this.chosen.get(admin.getUniqueId());
        boolean isNew = before == null;
        if (isNew || !before.world().equals(world)) before = new Corners(world, null, null);
        Corners now = before.with(new BlockPos(block.getX(), block.getY(), block.getZ()), click.isLeft());
        this.chosen.put(admin.getUniqueId(), now);
        if (isNew) this.scheduler.runOnTimer(admin, task -> show(task, admin), () -> forget(admin), 1, SHOW_TICKS);
        now.box()
                .ifPresentOrElse(
                        box -> this.messages.send(admin, "base.own.area", box.width(), box.depth(), box.height()),
                        () -> this.messages.send(
                                admin, click.isLeft() ? "base.own.corner-one" : "base.own.corner-two"));
        return true;
    }

    private void forget(Player admin) {
        this.chosen.remove(admin.getUniqueId());
    }

    // region Showing
    private void show(TaskHandle task, Player admin) {
        if (!this.mode.isOn(admin)) {
            task.cancel();
            forget(admin);
            return;
        }
        of(admin, admin.getWorld()).ifPresent(box -> draw(admin, box));
    }

    /** The outline at the floor, at the height of his eyes and at the top, and the four edges between them. */
    private static void draw(Player admin, Selection box) {
        double west = box.from().x();
        double north = box.from().z();
        double east = box.to().x() + 1;
        double south = box.to().z() + 1;
        double bottom = box.from().y();
        double top = box.to().y() + 1;
        double eyes = Math.clamp(admin.getEyeLocation().getY(), bottom, top);
        for (double y : new double[] {bottom, eyes, top}) {
            for (double x = west; x <= east; x += STEP) {
                dot(admin, x, y, north);
                dot(admin, x, y, south);
            }
            for (double z = north; z <= south; z += STEP) {
                dot(admin, west, y, z);
                dot(admin, east, y, z);
            }
        }
        for (double y = bottom; y <= top; y += STEP) {
            dot(admin, west, y, north);
            dot(admin, west, y, south);
            dot(admin, east, y, north);
            dot(admin, east, y, south);
        }
    }

    private static void dot(Player admin, double x, double y, double z) {
        Location place = new Location(admin.getWorld(), x, y, z);
        if (place.distanceSquared(admin.getLocation()) > SIGHT * SIGHT) return;
        admin.spawnParticle(Particle.DUST, place, 1, 0, 0, 0, 0, DUST, true);
    }
    // endregion
}
