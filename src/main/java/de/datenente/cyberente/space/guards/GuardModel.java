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

import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.updater.Version;
import de.datenente.cyberente.utils.CustomItem;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The 3D guards of the resource pack, put together of parts that turn around a hinge. Places and names are those of {@code
 * scripts/guard_design.py} in the pack.
 */
public enum GuardModel {
    /** As large as the iron golem it stands for. */
    STATION("station", "rifle", 1.35f),
    /** In missions, with a gun. */
    SHOOTER("mars", "rifle", 1),
    /** The same with a baton and a shield. */
    FIGHTER("mars", "baton", 1);

    /** The first pack that has them, on Java and on Bedrock. */
    static final Version SINCE = Version.of(7, 2, 0);

    private static final float PIXEL = 1 / 16f;

    /** What a part does. */
    enum Joint {
        /** Only turns with the body. */
        BODY(0, 12),
        /** Looks up and down, too. */
        HEAD(0, 24.5f),
        ARMS(0, 21.5f),
        LEFT_LEG(3, 12.5f),
        RIGHT_LEG(-3, 12.5f);

        /** Of the hinge: to the left of the guard, and above the ground (blocks). */
        private final float side;

        private final float height;

        Joint(float side, float height) {
            this.side = side * PIXEL;
            this.height = height * PIXEL;
        }

        private boolean isLooking() {
            return this == HEAD || this == ARMS;
        }
    }

    /**
     * How one stands, in degrees.
     *
     * @param body where it goes to
     * @param look where it looks and aims to
     * @param pitch down
     * @param step how far the left leg is in front
     */
    record Pose(float body, float look, float pitch, float step) {

        /** Smaller changes are not worth a packet. */
        private static final float EXACT = 2;

        boolean isLike(Pose other) {
            return isLike(this.body, other.body)
                    && isLike(this.look, other.look)
                    && isLike(this.pitch, other.pitch)
                    // It has to stand still in the end
                    && (this.step == other.step || this.step != 0 && isLike(this.step, other.step));
        }

        private static boolean isLike(float one, float other) {
            return Math.abs(one - other) < EXACT;
        }
    }

    private final String skin;
    private final String arms;
    private final float size;

    GuardModel(String skin, String arms, float size) {
        this.skin = skin;
        this.arms = arms;
        this.size = size;
    }

    static List<Joint> joints() {
        return List.of(Joint.values());
    }

    /** Whether the mob itself wears it on Bedrock. Then it moves with its bones and can be hit as ever. */
    boolean isWorn() {
        return this != STATION;
    }

    ItemStack item(Joint joint) {
        String part = switch (joint) {
            case BODY -> "body";
            case HEAD -> "head";
            case ARMS -> this.arms;
            case LEFT_LEG, RIGHT_LEG -> "leg";
        };
        return paper("guard/" + this.skin + "_" + part);
    }

    /** All of it, for Bedrock. */
    ItemStack bedrockItem() {
        return paper("guard_" + this.skin);
    }

    private static ItemStack paper(String model) {
        return CustomItem.of(Material.PAPER)
                .itemModel(SpaceKeys.of(model).asString())
                .asItemStack();
    }

    /** Where a part is, seen from the feet. An item looks forward with its north side. */
    Transformation place(Joint joint, Pose pose) {
        Quaternionf body = new Quaternionf().rotationY((float) Math.toRadians(-pose.body()));
        Vector3f hinge =
                body.transform(new Vector3f(joint.side, joint.height, 0)).mul(this.size);
        Quaternionf turn = new Quaternionf(body);
        if (joint.isLooking()) {
            turn.rotationY((float) Math.toRadians(-pose.look())).rotateX((float) Math.toRadians(pose.pitch()));
        } else if (joint == Joint.LEFT_LEG) {
            turn.rotateX((float) Math.toRadians(-pose.step()));
        } else if (joint == Joint.RIGHT_LEG) {
            turn.rotateX((float) Math.toRadians(pose.step()));
        }
        return new Transformation(hinge, turn, new Vector3f(this.size), new Quaternionf());
    }
}
