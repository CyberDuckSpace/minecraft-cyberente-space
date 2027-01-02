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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.datenente.cyberente.space.features.Feature;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class CarModelsTest {

    static final CarModels MODELS = CarModels.bundled(Logger.getLogger("test"));

    /** The driver's head while seated (eyes at about 1.65): no solid box may be there. */
    static final Vector3f HEAD_MIN = new Vector3f(-0.25f, 1.25f, -0.25f);

    static final Vector3f HEAD_MAX = new Vector3f(0.25f, 1.75f, 0.25f);

    /**
     * Java item models may span -16..32 pixels; the pack draws the car at 8 pixels per block, centered at 8: at most 3
     * blocks from the center and 4 blocks high.
     */
    static final float MAX_REACH = 3f;

    static final float MAX_HEIGHT = 4f;

    /** Players are 0.6 blocks wide: places closer than this put two players into each other. */
    static final float MIN_PLACE_DISTANCE = 0.6f;

    @Test
    void classicComesFirstAndAllModelsAreThere() {
        assertEquals(
                List.of(
                        "classic",
                        "sports",
                        "sedan",
                        "compact",
                        "van",
                        "rover",
                        "battle",
                        "armored",
                        "speedboat",
                        "motorboat",
                        "fishingboat"),
                MODELS.ids());
        assertEquals("classic", MODELS.orDefault("gibtsnicht").id());
        assertEquals("sports", MODELS.get("SPORTS").orElseThrow().id());
    }

    /** No item, no recipe and no place in the shop: {@link CarModels#ids} is what they ask. */
    @Test
    void theDuckBoatIsOnlyLent() {
        CarModel duck = MODELS.get("duckboat").orElseThrow();
        assertTrue(duck.isOfTown() && duck.isBoat());
        assertEquals(Feature.DUCK_TOWN, duck.feature());
        assertFalse(MODELS.ids().contains(duck.id()));
        assertEquals(1, duck.places());
    }

    @Test
    void everyModelHasLightsAndOnlyCarsHaveWheels() {
        for (String id : MODELS.ids()) {
            CarModel model = MODELS.get(id).orElseThrow();
            assertEquals(model.isBoat() ? 0 : 4, count(model, CarModel.Role.WHEEL), id);
            assertEquals(2, count(model, CarModel.Role.HEADLIGHT), id);
            assertEquals(2, count(model, CarModel.Role.TAILLIGHT), id);
            assertTrue(model.exhaust().y < -1, id);
        }
    }

    @Test
    void noSolidBoxInAHeadAndModelsFitTheResourcePack() {
        for (String id :
                Stream.concat(MODELS.ids().stream(), Stream.of("duckboat")).toList()) {
            CarModel model = MODELS.get(id).orElseThrow();
            List<Vector2f> places = new ArrayList<>(model.passengers());
            places.add(model.driver());
            for (CarModel.Part part : model.parts()) {
                Vector3f min = new Vector3f(part.center()).sub(new Vector3f(part.size()).div(2));
                Vector3f max = new Vector3f(part.center()).add(new Vector3f(part.size()).div(2));
                for (Vector2f place : places) {
                    boolean inHead = min.x < place.x + HEAD_MAX.x
                            && max.x > place.x + HEAD_MIN.x
                            && min.y < HEAD_MAX.y
                            && max.y > HEAD_MIN.y
                            && min.z < place.y + HEAD_MAX.z
                            && max.z > place.y + HEAD_MIN.z;
                    if (part.role() != CarModel.Role.GLASS) assertFalse(inHead, id + " " + place + " " + part);
                }
                float reach = Math.max(Math.max(-min.x, max.x), Math.max(-min.z, max.z));
                assertTrue(reach <= MAX_REACH && min.y >= 0 && max.y <= MAX_HEIGHT, id + " " + part);
            }
        }
    }

    @Test
    void placesDoNotOverlapAndTheDriverSitsLeft() {
        assertEquals(
                List.of(4, 2, 4, 2, 6, 2, 2, 2, 2, 4, 6),
                MODELS.ids().stream().map(id -> MODELS.orDefault(id).places()).toList());
        for (String id : MODELS.ids()) {
            CarModel model = MODELS.get(id).orElseThrow();
            assertTrue(model.driver().x > 0, id);
            List<Vector2f> places = new ArrayList<>(model.passengers());
            places.add(model.driver());
            for (int a = 0; a < places.size(); a++) {
                for (int b = a + 1; b < places.size(); b++) {
                    assertTrue(places.get(a).distance(places.get(b)) >= MIN_PLACE_DISTANCE, id + " " + a + " " + b);
                }
            }
            assertEquals(model.passengers().get(0).x - model.driver().x, model.passengerOffset(0).x, 1e-6);
        }
    }

    @Test
    void turningThroughTheTransformationMatchesTheMovingDirection() {
        // A box one block in front of the driver, no driver offset
        CarModel.Part part = new CarModel.Part(
                CarModel.Role.BODY, new Vector3f(0, 0.5f, 1), new Vector3f(0.2f, 0.2f, 0.2f), null, null);
        Vector2f driver = new Vector2f();
        Vector3f straight =
                CarModel.transformation(part, 0, driver, 0f, BitePose.REST).getTranslation();
        assertEquals(0.9f, straight.z, 1e-5);
        // Turned by 90 degrees (yaw 0 → 90: the car now drives towards -X), the box is in front again
        Vector3f turned =
                CarModel.transformation(part, 0, driver, 90f, BitePose.REST).getTranslation();
        Vector3f center = new Vector3f(turned)
                .add(CarModel.transformation(part, 0, driver, 90f, BitePose.REST)
                        .getLeftRotation()
                        .transform(new Vector3f(0.1f, 0.1f, 0.1f)));
        assertEquals(-1f, center.x, 1e-5);
        assertEquals(0f, center.z, 1e-5);
        assertEquals(0.5f, center.y, 1e-5);
    }

    @Test
    void onlyTheBattleCarHasAMouthAndItShootsToTheFront() {
        assertEquals(
                List.of("battle"),
                MODELS.ids().stream()
                        .filter(id -> MODELS.orDefault(id).hasMouth())
                        .toList());
        CarModel.Part frame = mouthPart(CarModel.Mouth.FRAME);
        // Turned by 90 degrees the front is at -X
        float in = frontOf(frame, 90f, BitePose.REST).x;
        float out = frontOf(frame, 90f, new BitePose(1f, 0f, 1f)).x;
        assertEquals(-CarModel.MOUTH_REACH, out - in, 1e-5);
    }

    @Test
    void onlyTheArmoredCarShootsAndNothingIsInFrontOfItsCannon() {
        assertEquals(
                List.of("armored"),
                MODELS.ids().stream()
                        .filter(id -> MODELS.orDefault(id).isArmored())
                        .toList());
        CarModel model = MODELS.orDefault("armored");
        assertEquals(Feature.ARMORED_CAR, model.feature());
        Vector3f muzzle = model.turret().muzzle();
        for (CarModel.Part part : model.parts()) {
            boolean isInTheWay = part.maxZ() > muzzle.z && Math.abs(part.center().y - muzzle.y) < part.size().y / 2;
            assertFalse(isInTheWay, part.toString());
        }
    }

    @Test
    void theTurretTurnsAboveTheCarWithoutTouchingIt() {
        CarModel model = MODELS.orDefault("armored");
        float lowest = Float.MAX_VALUE;
        float highest = 0f;
        for (CarModel.Part part : model.parts()) {
            float half = part.size().y / 2f;
            if (part.turret() == null) highest = Math.max(highest, part.center().y + half);
            else lowest = Math.min(lowest, part.center().y - half);
        }
        assertEquals(highest, lowest, 1e-4, "it sits on the roof");
        CarModel.Part ring = model.parts().stream()
                .filter(part -> part.turret() == CarModel.TurretPart.BASE)
                .findFirst()
                .orElseThrow();
        assertEquals(model.turret().center(), new Vector2f(ring.center().x, ring.center().z));
        assertEquals(
                1,
                model.parts().stream()
                        .filter(part -> part.turret() == CarModel.TurretPart.GUN)
                        .count());
    }

    @Test
    void theTurretModelOfThePackTurnsAroundTheMiddleOfTheTurret() {
        CarModel model = MODELS.orDefault("armored");
        // The middle of the turret, seen from the middle of the item model
        Vector3f middle = new Vector3f(0f, 1.27f, -0.15f);
        for (float carTurn : new float[] {0f, 90f, -135f}) {
            Vector3f expected = shown(CarModel.packTransformation(0.5, model.driver(), carTurn), middle);
            for (float yaw : new float[] {0f, 45f, 180f, -90f}) {
                for (CarModel.TurretPart part : CarModel.TurretPart.values()) {
                    Transformation turned = model.packTurretTransformation(part, 0.5, carTurn, new TurretPose(yaw, 0f));
                    assertNear(expected, shown(turned, middle));
                }
            }
        }
        assertEquals("cyberente:car_armored_turret_lime", model.turretModel(CarModel.TurretPart.BASE, "lime"));
        assertEquals("cyberente:car_armored_gun", model.turretModel(CarModel.TurretPart.GUN, "lime"));
    }

    /** Players without the pack see the cannon end where the laser comes out. */
    @Test
    void theBlocksOfTheTurretMoveLikeTheLaser() {
        CarModel model = MODELS.orDefault("armored");
        CarModel.Part cannon = model.parts().stream()
                .filter(part -> part.turret() == CarModel.TurretPart.GUN)
                .findFirst()
                .orElseThrow();
        for (float carTurn : new float[] {0f, 90f}) {
            for (TurretPose pose : List.of(TurretPose.REST, new TurretPose(130f, 45f), new TurretPose(-90f, -20f))) {
                Vector3f end = new Vector3f(cannon.center()).add(0f, 0f, cannon.size().z / 2f);
                model.turret().move(end, CarModel.TurretPart.GUN, pose);
                Vector expected = CarBody.offset(carTurn, end.x - model.driver().x, end.z - model.driver().y)
                        .setY(end.y);
                Transformation blocks = model.transformation(cannon, 0, carTurn, BitePose.REST, pose);
                Vector3f shown = shown(blocks, new Vector3f(0.5f, 0.5f, 1f).mul(blocks.getScale()));
                assertNear(expected.toVector3f(), shown);
            }
        }
    }

    private static Vector3f shown(Transformation transformation, Vector3f point) {
        return transformation.getLeftRotation().transform(new Vector3f(point)).add(transformation.getTranslation());
    }

    private static void assertNear(Vector3f expected, Vector3f actual) {
        assertEquals(0f, expected.distance(actual), 1e-4f, expected + " " + actual);
    }

    @Test
    void theJawsOpenUpAndDown() {
        BitePose open = new BitePose(0f, 1f, 0.1f);
        for (float turn : new float[] {0f, 90f}) {
            CarModel.Part upper = mouthPart(CarModel.Mouth.UPPER);
            CarModel.Part lower = mouthPart(CarModel.Mouth.LOWER);
            assertTrue(frontOf(upper, turn, open).y > frontOf(upper, turn, BitePose.REST).y + 0.3f);
            assertTrue(frontOf(lower, turn, open).y < frontOf(lower, turn, BitePose.REST).y - 0.15f);
        }
    }

    @Test
    void theOpenMouthStaysAboveTheGround() {
        BitePose open = new BitePose(0f, 1f, 0.1f);
        for (CarModel.Part part : MODELS.orDefault("battle").parts()) {
            if (part.mouth() == null) continue;
            for (float y : new float[] {0f, 1f}) {
                for (float z : new float[] {0f, 1f}) assertTrue(corner(part, 0f, open, y, z).y >= 0, part.toString());
            }
        }
    }

    /** A box as long as a jaw, from its hinge to the front. */
    private static CarModel.Part mouthPart(CarModel.Mouth mouth) {
        return new CarModel.Part(
                CarModel.Role.TRIM, new Vector3f(0, 0.45f, 1.98f), new Vector3f(1f, 0.1f, 0.6f), mouth, null);
    }

    private static Vector3f frontOf(CarModel.Part part, float turn, BitePose bite) {
        return corner(part, turn, bite, 0.5f, 1f);
    }

    /** Where a point of the box (0 to 1 along y and z) is in the world. */
    private static Vector3f corner(CarModel.Part part, float turn, BitePose bite, float y, float z) {
        Transformation shown = CarModel.transformation(part, 0, new Vector2f(), turn, bite);
        Vector3f point = new Vector3f(0.5f, y, z).mul(shown.getScale());
        return shown.getLeftRotation().transform(point).add(shown.getTranslation());
    }

    /** Water is drawn everywhere, also inside a hull: the floor of the boat has to hide it. */
    @Test
    void theHullOfABoatIsHigherThanTheWater() {
        for (String id : MODELS.ids()) {
            CarModel model = MODELS.orDefault(id);
            if (!model.isBoat()) continue;
            CarModel.Part hull = model.parts().getFirst();
            assertTrue(hull.center().y + hull.size().y / 2 > BoatFloat.DRAFT + 0.1, id);
            assertTrue(hull.center().y - hull.size().y / 2 < BoatFloat.DRAFT, id);
        }
    }

    @Test
    void lengthReachesFromBumperToBumper() {
        assertEquals(3.2f, MODELS.orDefault("classic").length(), 1e-5);
    }

    @Test
    void packModelSitsOnTheGroundBelowTheCarCenterAndTurnsAlong() {
        // Driver 0.35 to the left, display origin 0.5 above the ground
        Vector2f driver = new Vector2f(0.35f, 0.05f);
        Vector3f straight = CarModel.packTransformation(0.5, driver, 0f).getTranslation();
        assertEquals(-0.35f, straight.x, 1e-5);
        assertEquals(CarModel.PACK_MODEL_LIFT - 0.5f, straight.y, 1e-5);
        assertEquals(-0.05f, straight.z, 1e-5);
        // Turned by 90 degrees (now driving towards -X): the center, right of and behind the driver, turns along
        Vector3f turned = CarModel.packTransformation(0.5, driver, 90f).getTranslation();
        assertEquals(0.05f, turned.x, 1e-5);
        assertEquals(-0.35f, turned.z, 1e-5);
    }

    @Test
    void itemModelsKeepTheOldNamesForTheClassicCar() {
        assertEquals("cyberente:car_red", MODELS.orDefault("classic").itemModel("red"));
        assertEquals(
                "cyberente:car_sports_light_blue", MODELS.orDefault("sports").itemModel("light_blue"));
    }

    @Test
    void everyModelHasAGermanName() throws IOException {
        String json = Files.readString(Path.of("src/main/resources/storage/messages.json"), StandardCharsets.UTF_8);
        JsonObject messages = JsonParser.parseString(json).getAsJsonObject();
        for (String id : MODELS.ids()) {
            assertTrue(messages.has("vehicle.model.name." + id), id);
        }
    }

    static long count(CarModel model, CarModel.Role role) {
        return model.parts().stream().filter(part -> part.role() == role).count();
    }
}
