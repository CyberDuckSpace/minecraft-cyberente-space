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
package de.datenente.cyberente.space.flags;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * A spawned flag: one block display per run (see {@link FlagGrid}) and a few invisible
 * {@link Interaction} entities as hitbox. All entities stand at the top of the mast and are not
 * persistent (ADR-013); the shape comes from their transformations. Bedrock players see an armor
 * stand with the flag model from the resource pack instead ({@link BedrockFlagModel}).
 *
 * <p>Only touch an instance on the region thread of its mast.
 */
final class FlagModel {

    /** Thickness of the cloth. Every other column is a bit thicker, so overlapping edges do not flicker. */
    static final float THICKNESS = 0.05f;

    static final float THICKNESS_ODD = 0.056f;

    /** Columns are a bit wider than their pixel, so no gaps open while the flag bends. */
    static final float OVERLAP = 1.04f;

    /** Maximum width of one hitbox entity (its box is as deep as it is wide). */
    static final double MAX_HITBOX_WIDTH = 0.6;

    /** The hitboxes follow when the tip of the cloth is this far away from them, in blocks. */
    static final double HITBOX_STEP = 0.25;

    /** The smallest step the client is told about: a direction is sent as one byte. */
    static final double STAND_STEP = 2 * Math.PI / 256;

    /** A flag nobody looks at is only updated in steps this large, so nobody sees it jump when they arrive. */
    static final double REST_STEP = Math.toRadians(3);

    /** One display and where it belongs in the flag. */
    record Part(BlockDisplay display, int column, FlagGrid.Run<Material> run) {}

    final FlagData data;
    final FlagDesign design;
    final List<Part> parts;
    final List<Interaction> hitboxes;
    /** Model for Bedrock players, null if the design is not in the resource pack. */
    final @Nullable ArmorStand bedrockStand;

    final FlagTurn turn;

    final double phaseOffset;
    long ticks;

    private long nextRoomCheck;
    /** Where the cloth, the hitboxes and the stand point; they follow {@link #turn} in steps. */
    private double shownAngle;

    private double hitboxAngle;
    private double standAngle;

    FlagModel(
            FlagData data,
            FlagDesign design,
            List<Part> parts,
            List<Interaction> hitboxes,
            @Nullable ArmorStand bedrockStand,
            FlagTurn turn,
            double phaseOffset) {
        this.data = data;
        this.design = design;
        this.parts = parts;
        this.hitboxes = hitboxes;
        this.bedrockStand = bedrockStand;
        this.turn = turn;
        this.phaseOffset = phaseOffset;
        this.shownAngle = turn.angle();
        this.hitboxAngle = turn.home();
        this.standAngle = turn.angle();
    }

    /**
     * The hitboxes start where the flag was placed to, like those of a flag nobody looks at: a flag that has turned into
     * the next chunk would lose them when only that one is unloaded.
     *
     * @param bedrock spawns the Bedrock model, null if the design is not in the resource pack
     */
    static FlagModel spawn(
            World world,
            FlagData data,
            FlagDesign design,
            FlagTurn turn,
            int period,
            @Nullable BedrockFlagModel bedrock) {
        Location anchor = data.anchor(world);
        double phaseOffset = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
        double[] restAngles = new double[design.width()];
        double[][] restChain = WaveAnimation.chain(turn.angle(), restAngles, data.scale(), turn.offset());

        List<Part> parts = new ArrayList<>(design.displayCount());
        for (int column = 0; column < design.columns().size(); column++) {
            for (FlagGrid.Run<Material> run : design.columns().get(column)) {
                int index = column;
                Transformation transformation = transformation(data, turn.angle(), restAngles, restChain, index, run);
                BlockDisplay display = world.spawn(anchor, BlockDisplay.class, entity -> {
                    entity.setBlock(run.value().createBlockData());
                    entity.setPersistent(false);
                    entity.setRotation(0f, 0f);
                    entity.setTransformation(transformation);
                    entity.setInterpolationDuration(period);
                });
                parts.add(new Part(display, index, run));
            }
        }

        // Hitbox: the cloth at rest, split into boxes so it is not as deep as it is long
        double length = design.width() * data.scale();
        double height = design.height() * data.scaleY();
        int boxes = Math.max(1, (int) Math.ceil(length / MAX_HITBOX_WIDTH));
        double boxWidth = length / boxes;
        List<Interaction> hitboxes = new ArrayList<>(boxes);
        for (int i = 0; i < boxes; i++) {
            Location location = hitboxLocation(world, data, design, turn.home(), i, boxes);
            hitboxes.add(world.spawn(location, Interaction.class, entity -> {
                entity.setPersistent(false);
                entity.setInteractionWidth((float) boxWidth);
                entity.setInteractionHeight((float) height);
                entity.setResponsive(true);
            }));
        }

        ArmorStand bedrockStand = bedrock == null ? null : bedrock.spawn(world, data, design, turn);
        return new FlagModel(data, design, List.copyOf(parts), List.copyOf(hitboxes), bedrockStand, turn, phaseOffset);
    }

    /** The entity that carries the animation timer. */
    BlockDisplay anchor() {
        return this.parts.getFirst().display();
    }

    boolean isValid() {
        return !this.parts.isEmpty() && anchor().isValid();
    }

    /** Whether the blocks around the mast have not been looked at for {@code interval} ticks. */
    boolean isRoomCheckDue(long gameTime, long interval) {
        boolean waiting = gameTime < this.nextRoomCheck && this.nextRoomCheck - gameTime <= interval;
        if (!waiting) this.nextRoomCheck = gameTime + interval;
        return !waiting;
    }

    /** Moves the cloth one step further; the client interpolates over {@code period} ticks. */
    void animate(int period, WaveAnimation.Wind wind) {
        this.ticks += period;
        show(period, wind);
        turnHitboxes(this.turn.angle());
        turnStand();
    }

    /** Nobody looks: only keeps the direction, so whoever arrives sees the flag where it belongs. */
    void rest() {
        if (distance(this.shownAngle) > REST_STEP) show(0, WaveAnimation.CALM);
        turnHitboxes(this.turn.home());
        turnStand();
    }

    private void show(int period, WaveAnimation.Wind wind) {
        this.shownAngle = this.turn.angle();
        double[] angles =
                WaveAnimation.angles(this.design.width(), this.data.scale(), this.ticks / 20.0, this.phaseOffset, wind);
        double[][] chain = WaveAnimation.chain(this.shownAngle, angles, this.data.scale(), this.turn.offset());
        for (Part part : this.parts) {
            BlockDisplay display = part.display();
            if (!display.isValid()) continue;
            display.setInterpolationDelay(0);
            display.setInterpolationDuration(period);
            display.setTransformation(
                    transformation(this.data, this.shownAngle, angles, chain, part.column(), part.run()));
        }
    }

    private double distance(double angle) {
        return Math.abs(FlagTurn.wrap(this.turn.angle() - angle));
    }

    /** All at once, and later if one of them would leave the loaded chunks or the region (Folia). */
    private void turnHitboxes(double angle) {
        double length = this.data.offset() + this.design.width() * this.data.scale();
        double way = Math.abs(FlagTurn.wrap(angle - this.hitboxAngle)) * length;
        if (way == 0 || (way < HITBOX_STEP && angle != this.turn.home())) return;

        World world = anchor().getWorld();
        List<Location> locations = new ArrayList<>(this.hitboxes.size());
        for (int i = 0; i < this.hitboxes.size(); i++) {
            Location location = hitboxLocation(world, this.data, this.design, angle, i, this.hitboxes.size());
            if (!FlagRoom.isReadable(world, location.getBlockX(), location.getBlockZ())) return;
            locations.add(location);
        }
        for (int i = 0; i < locations.size(); i++) {
            Interaction hitbox = this.hitboxes.get(i);
            // Folia only knows the asynchronous one; at such a short distance it is done at once
            if (hitbox.isValid()) hitbox.teleportAsync(locations.get(i));
        }
        this.hitboxAngle = angle;
    }

    private void turnStand() {
        if (this.bedrockStand == null || this.standAngle == this.turn.angle()) return;
        if (distance(this.standAngle) < STAND_STEP && !this.turn.isHome()) return;
        this.standAngle = this.turn.angle();
        BedrockFlagModel.turn(this.bedrockStand, this.data, this.turn);
    }

    /** Where box {@code index} of {@code boxes} stands when the cloth points to {@code angle}. */
    private static Location hitboxLocation(
            World world, FlagData data, FlagDesign design, double angle, int index, int boxes) {
        double boxWidth = design.width() * data.scale() / boxes;
        double distance = data.offset() + (index + 0.5) * boxWidth;
        double height = design.height() * data.scaleY();
        return data.anchor(world).add(Math.cos(angle) * distance, -height, -Math.sin(angle) * distance);
    }

    void remove() {
        for (Part part : this.parts) part.display().remove();
        for (Entity hitbox : this.hitboxes) hitbox.remove();
        if (this.bedrockStand != null) this.bedrockStand.remove();
    }

    /**
     * A block display spans (0,0,0)..(1,1,1). Scale it to the run, turn it in the direction of its
     * column and move it to the start of the column (the columns are chained, see
     * {@link WaveAnimation#chain}). The top edge of the flag is level with the top of the mast.
     */
    static Transformation transformation(
            FlagData data, double base, double[] angles, double[][] chain, int column, FlagGrid.Run<Material> run) {
        float scale = (float) data.scale();
        float scaleY = (float) data.scaleY();
        float thickness = column % 2 == 0 ? THICKNESS : THICKNESS_ODD;

        Quaternionf rotation = new Quaternionf().rotateY((float) (base + angles[column]));
        Vector3f corner = new Vector3f(0f, (float) (-run.to() * scaleY), -thickness / 2f).rotate(rotation);
        Vector3f translation = new Vector3f((float) chain[column][0], 0f, (float) chain[column][1]).add(corner);
        Vector3f size = new Vector3f(scale * OVERLAP, (float) ((run.to() - run.from()) * scaleY), thickness);
        return new Transformation(translation, rotation, size, new Quaternionf());
    }
}
