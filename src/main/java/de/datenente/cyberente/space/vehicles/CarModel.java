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
package de.datenente.cyberente.space.vehicles;

import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.updater.Version;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * One model of a car or a boat (classic, sports car, motorboat, …), built from block displays for Java players. The models come from the bundled
 * {@code vehicle-models.json} ({@link CarModels}); the resource pack has a copy of that file for the Bedrock models.
 *
 * <p>All coordinates are in blocks relative to the ground below the car's center: +Z is the front, +X the left side, Y
 * goes up. The driver sits on the left ({@link #driver}): the seat entity is there, so the boxes are moved by the
 * driver's place. Display entities rotate their model with their yaw, so the model turns with the car when the car sets
 * the yaw of every part.
 *
 * @param id the name in commands, messages ({@code vehicle.model.name.<id>}) and the resource pack
 * @param kind where it drives
 * @param driver the driver's place (x, z)
 * @param passengers the places of the passengers (x, z); others get in with a right click
 * @param parts the boxes of the model
 * @param ingredient what the recipe of this car needs
 * @param turret of an armoured car; null for all others
 * @param isOfTown whether it belongs to a town: there it is lent, and nobody can get one
 * @param hasCabin whether it is closed all around, so there is air on moon and Mars too
 * @param since the first resource pack that has it; null if every one does
 */
public record CarModel(
        String id,
        Kind kind,
        Vector2f driver,
        List<Vector2f> passengers,
        List<Part> parts,
        Material ingredient,
        @Nullable Turret turret,
        boolean isOfTown,
        boolean hasCabin,
        @Nullable Version since) {

    /** The model of the cars up to 3.9.3 and of players who never chose one. */
    public static final String DEFAULT_ID = "classic";

    /**
     * Ticks over which clients turn the displays to a new direction: a little longer than one update (every tick
     * while steering), so late packets do not show as jerks.
     */
    static final int TURN_INTERPOLATION_TICKS = 2;

    /**
     * The item model of the resource pack is drawn one block lower than the ground below the car's center: its pixel
     * 8 (the item's center) is at the display origin, and {@code display.fixed} scales it to full size.
     */
    static final float PACK_MODEL_LIFT = 1f;

    /** Item model of the car in the resource pack: {@code cyberente:car_<color>} (classic) or {@code car_<model>_<color>}. */
    static final String ITEM_MODEL_PREFIX = "cyberente:car_";

    /** Free blocks a car needs above the ground. */
    private static final int HEIGHT = 2;

    /** How far the mouth shoots forward (blocks). The pack has the same number. */
    static final float MOUTH_REACH = 0.7f;

    public CarModel {
        passengers = List.copyOf(passengers);
        parts = List.copyOf(parts);
    }

    /** Number of places, the driver included. */
    public int places() {
        return 1 + this.passengers.size();
    }

    /** Whether the car can ram and bite, like the battle car. */
    public boolean hasMouth() {
        return this.parts.stream().anyMatch(part -> part.mouth() != null);
    }

    /** Whether it shoots and protects who sits in it. */
    public boolean isArmored() {
        return this.turret != null;
    }

    /** What has to be on for it. */
    Feature feature() {
        if (this.isOfTown) return Feature.DUCK_TOWN;
        if (isBoat()) return Feature.BOATS;
        return isArmored() ? Feature.ARMORED_CAR : Feature.CARS;
    }

    /** From the front to the rear bumper (blocks). */
    float length() {
        float front = 0;
        float rear = 0;
        for (Part part : this.parts) {
            front = Math.max(front, part.maxZ());
            rear = Math.min(rear, part.minZ());
        }
        return front - rear;
    }

    /** The room it takes where it stands, around the driver. */
    VehicleShape shape() {
        double front = 0;
        double rear = 0;
        double side = 0;
        for (Part part : this.parts) {
            front = Math.max(front, part.maxZ());
            rear = Math.min(rear, part.minZ());
            side = Math.max(side, Math.abs(part.center().x) + part.size().x / 2.0);
        }
        return new VehicleShape(
                front - this.driver.y, this.driver.y - rear, side - this.driver.x, side + this.driver.x, HEIGHT);
    }

    /** A passenger place relative to the driver (x, z), where its seat entity goes. */
    public Vector2f passengerOffset(int index) {
        return new Vector2f(this.passengers.get(index)).sub(this.driver);
    }

    /** Whether it drives on land or floats. */
    public enum Kind {
        CAR,
        BOAT;

        /** The kind of a {@code "kind"} value in vehicle-models.json, e.g. {@code "boat"}. */
        static Kind parse(String name) {
            return valueOf(name.toUpperCase(Locale.ROOT));
        }
    }

    public boolean isBoat() {
        return this.kind == Kind.BOAT;
    }

    /** What a box is made of: the body takes the chosen colour, the rest is fixed. */
    public enum Role {
        BODY(null, false),
        /** Seen from inside, the glass faces are culled: free view for the driver. */
        GLASS(Material.GLASS, false),
        WHEEL(Material.BLACK_CONCRETE, false),
        BLACK(Material.BLACK_CONCRETE, false),
        TRIM(Material.LIGHT_GRAY_CONCRETE, false),
        /** Teeth. */
        WHITE(Material.WHITE_CONCRETE, false),
        /** The inside of the mouth. */
        MOUTH(Material.RED_CONCRETE, false),
        BEAK(Material.ORANGE_CONCRETE, false),
        HEADLIGHT(Material.SEA_LANTERN, true),
        TAILLIGHT(Material.REDSTONE_BLOCK, true);

        /** The block shown, null for the body (the car colour). */
        final @Nullable Material material;

        /** Rendered at full brightness (lights). */
        final boolean glowing;

        Role(@Nullable Material material, boolean glowing) {
            this.material = material;
            this.glowing = glowing;
        }

        /** The role of a {@code "role"} value in vehicle-models.json, e.g. {@code "headlight"}. */
        static Role parse(String name) {
            return valueOf(name.toUpperCase(Locale.ROOT));
        }
    }

    /** The moving parts of the mouth: all of them shoot forward, the jaws also turn around their hinge. */
    public enum Mouth {
        FRAME(0f, 0f, 0f),
        UPPER(0.61f, 1.68f, -40f),
        LOWER(0.3f, 1.68f, 18f);

        /** The hinge (y, z); the pack has the same place. */
        private final Vector3f hinge;

        /** Degrees around the X axis when wide open; above 0 = the front goes down. */
        private final float openAngle;

        Mouth(float hingeY, float hingeZ, float openAngle) {
            this.hinge = new Vector3f(0f, hingeY, hingeZ);
            this.openAngle = openAngle;
        }

        /** The part of a {@code "mouth"} value in vehicle-models.json, e.g. {@code "upper"}. */
        static Mouth parse(String name) {
            return valueOf(name.toUpperCase(Locale.ROOT));
        }

        /** Moves a point of this part and returns how it is turned. */
        Quaternionf move(Vector3f point, BitePose bite) {
            Quaternionf turned = new Quaternionf().rotationX((float) Math.toRadians(bite.open() * this.openAngle));
            turned.transform(point.sub(this.hinge)).add(this.hinge);
            point.z += bite.reach() * MOUTH_REACH;
            return turned;
        }
    }

    /** The moving parts of a turret. */
    public enum TurretPart {
        /** Turns with everything on it. */
        BASE("turret"),
        /** The cannon, which also goes up and down. */
        GUN("gun");

        /** In the names of the item models in the resource pack. */
        private final String modelName;

        TurretPart(String modelName) {
            this.modelName = modelName;
        }

        /** The part of a {@code "turret"} value in vehicle-models.json, e.g. {@code "gun"}. */
        static TurretPart parse(String name) {
            return valueOf(name.toUpperCase(Locale.ROOT));
        }
    }

    /**
     * How the turret of an armoured car moves.
     *
     * @param muzzle where the laser comes out while it points forward
     * @param center what the turret turns around (x, z)
     * @param hinge what the cannon goes up and down around, while it points forward
     */
    public record Turret(Vector3f muzzle, Vector2f center, Vector3f hinge) {

        /** Moves a point of this part and returns how it is turned. */
        Quaternionf move(Vector3f point, TurretPart part, TurretPose pose) {
            if (part == TurretPart.GUN) {
                Quaternionf lifted = new Quaternionf().rotationX((float) Math.toRadians(pose.barrelPitch()));
                lifted.transform(point.sub(this.hinge)).add(this.hinge);
            }
            Vector3f middle = new Vector3f(this.center.x, 0f, this.center.y);
            pose.turned(TurretPart.BASE).transform(point.sub(middle)).add(middle);
            return pose.turned(part);
        }
    }

    /**
     * One box of the model.
     *
     * @param center center of the box
     * @param size size of the box
     * @param mouth which part of the mouth it is, null if it is none
     * @param turret which part of the turret it is, null if it is none
     */
    public record Part(
            Role role,
            Vector3f center,
            Vector3f size,
            @Nullable Mouth mouth,
            @Nullable TurretPart turret) {

        float minZ() {
            return this.center.z - this.size.z / 2f;
        }

        float maxZ() {
            return this.center.z + this.size.z / 2f;
        }
    }

    /** The exhaust pipe in the middle of the rear end, relative to the driver (x, z). */
    public Vector2f exhaust() {
        float rear = 0;
        for (Part part : this.parts) {
            rear = Math.min(rear, part.minZ());
        }
        return new Vector2f(-this.driver.x, rear - this.driver.y);
    }

    /** The item model of this model in that colour (resource pack: Java item display and Bedrock stand-in). */
    public String itemModel(String color) {
        String model = DEFAULT_ID.equals(this.id) ? "" : this.id + "_";
        return ITEM_MODEL_PREFIX + model + color;
    }

    /** The name of a part of the turret in the resource pack; the cannon has the same colour on every car. */
    String turretModel(TurretPart part, String color) {
        String name = ITEM_MODEL_PREFIX + this.id + "_" + part.modelName;
        return part == TurretPart.GUN ? name : name + "_" + color;
    }

    /**
     * Spawns the parts at the given location, not yet mounted.
     *
     * @param bodyMaterial the colour of the body
     * @param heightOffset height of the display origin above the ground (where the parts ride)
     * @param bodyParts gets the displays of the body (for repainting)
     */
    List<BlockDisplay> spawn(
            World world, Location location, Material bodyMaterial, double heightOffset, List<BlockDisplay> bodyParts) {
        List<BlockDisplay> displays = new ArrayList<>(this.parts.size());
        for (Part part : this.parts) {
            Material material = part.role().material == null ? bodyMaterial : part.role().material;
            BlockDisplay spawned = world.spawn(location, BlockDisplay.class, display -> {
                display.setBlock(material.createBlockData());
                display.setTransformation(transformation(part, heightOffset, 0f, BitePose.REST, TurretPose.REST));
                display.setInterpolationDuration(TURN_INTERPOLATION_TICKS);
                display.setPersistent(false);
                display.setRotation(location.getYaw(), 0f);
                if (part.role().glowing) display.setBrightness(new Display.Brightness(15, 15));
            });
            displays.add(spawned);
            if (part.role() == Role.BODY) bodyParts.add(spawned);
        }
        return displays;
    }

    /**
     * A block display spans (0,0,0)..(1,1,1): scale it to the part size and move its corner. The display rides the
     * driver's seat, so the corner is relative to the driver.
     *
     * @param turn degrees the car has turned since the display was spawned: the displays keep their entity yaw and
     *     turn through the transformation, which clients interpolate smoothly (a new entity yaw every tick flickers)
     */
    static Transformation transformation(Part part, double heightOffset, Vector2f driver, float turn, BitePose bite) {
        Vector3f size = part.size();
        Vector3f corner = new Vector3f(part.center()).sub(size.x / 2f, size.y / 2f, size.z / 2f);
        Quaternionf jaw =
                part.mouth() == null ? new Quaternionf() : part.mouth().move(corner, bite);
        return onSeat(corner, jaw, new Vector3f(size), heightOffset, driver, turn);
    }

    /** Like the other one, also for the parts of the turret. */
    Transformation transformation(Part part, double heightOffset, float turn, BitePose bite, TurretPose pose) {
        if (this.turret == null || part.turret() == null) {
            return transformation(part, heightOffset, this.driver, turn, bite);
        }
        Vector3f corner = new Vector3f(part.center()).sub(new Vector3f(part.size()).div(2f));
        Quaternionf turned = this.turret.move(corner, part.turret(), pose);
        return onSeat(corner, turned, new Vector3f(part.size()), heightOffset, this.driver, turn);
    }

    /**
     * From the car to the driver's seat, where the displays ride.
     *
     * @param point of the car where the display begins
     * @param turned how the part is turned in the car
     */
    private static Transformation onSeat(
            Vector3f point, Quaternionf turned, Vector3f scale, double heightOffset, Vector2f driver, float turn) {
        point.sub(driver.x, (float) heightOffset, driver.y);
        // Clients draw a display turned by -yaw around Y; a larger yaw is a turn by -turn
        Quaternionf rotation = new Quaternionf().rotationY((float) Math.toRadians(-turn));
        rotation.transform(point);
        return new Transformation(point, rotation.mul(turned), scale, new Quaternionf());
    }

    /**
     * The item display with the whole car from the resource pack (Java players with the pack). It rides the driver's
     * seat like the block displays; the item display renderer turns the model by 180° around Y, which makes the
     * pack's coordinates (x mirrored, z mirrored) match +X left and +Z front.
     *
     * @param turn see {@link #transformation}
     */
    static Transformation packTransformation(double heightOffset, Vector2f driver, float turn) {
        Vector3f middle = new Vector3f(0f, PACK_MODEL_LIFT, 0f);
        return onSeat(middle, new Quaternionf(), new Vector3f(1f), heightOffset, driver, turn);
    }

    /** The same for a part of the turret, whose item model is drawn at the same place as the car. */
    Transformation packTurretTransformation(TurretPart part, double heightOffset, float turn, TurretPose pose) {
        if (this.turret == null) throw new IllegalStateException(this.id + " has no turret");
        Vector3f middle = new Vector3f(0f, PACK_MODEL_LIFT, 0f);
        Quaternionf turned = this.turret.move(middle, part, pose);
        return onSeat(middle, turned, new Vector3f(1f), heightOffset, this.driver, turn);
    }

    /**
     * Puts the displays (in the order of {@link #parts}) at the given turn, bite and turret, interpolated by the
     * clients.
     *
     * @param onlyTurret leaves all other displays alone
     */
    void move(
            List<BlockDisplay> displays,
            double heightOffset,
            float turn,
            BitePose bite,
            TurretPose pose,
            boolean onlyTurret) {
        for (int index = 0; index < displays.size(); index++) {
            BlockDisplay display = displays.get(index);
            Part part = this.parts.get(index);
            if (!display.isValid() || onlyTurret && part.turret() == null) continue;
            display.setInterpolationDelay(0);
            display.setTransformation(transformation(part, heightOffset, turn, bite, pose));
        }
    }
}
