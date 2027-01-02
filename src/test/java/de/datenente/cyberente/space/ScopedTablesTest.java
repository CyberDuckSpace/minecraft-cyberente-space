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
package de.datenente.cyberente.space;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.hibernate.DataOf;
import de.datenente.cyberente.hibernate.Scoped;
import de.datenente.cyberente.serverdata.DataKind;
import de.datenente.cyberente.space.flags.SQLFlag;
import de.datenente.cyberente.space.stationchest.SQLChestPayment;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.io.IOException;
import java.lang.reflect.Field;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Every table with data of players or worlds belongs to a server or group (ADR-074). */
class ScopedTablesTest {

    /** Only read to give back what is left from before; its rows already name the server that cares for them. */
    private static final Set<Class<?>> SHARED = Set.of(SQLChestPayment.class);

    private static final Map<String, DataKind> KINDS = Map.ofEntries(
            Map.entry("space_missions", DataKind.MISSIONS),
            Map.entry("space_daily_missions", DataKind.MISSIONS),
            Map.entry("space_points", DataKind.MISSIONS),
            Map.entry("space_sales", DataKind.MISSIONS),
            Map.entry("space_sale_days", DataKind.MISSIONS),
            Map.entry("space_party_missions", DataKind.MISSIONS),
            Map.entry("space_party_workers", DataKind.MISSIONS),
            Map.entry("space_party_rewards", DataKind.MISSIONS),
            Map.entry("space_coin_rewards", DataKind.MISSIONS),
            Map.entry("space_reward_grants", DataKind.MISSIONS),
            Map.entry("space_hand_ins", DataKind.MISSIONS),
            Map.entry("flags", DataKind.SPACE),
            Map.entry("space_storage", DataKind.SPACE),
            Map.entry("space_storage_deliveries", DataKind.SPACE),
            Map.entry("space_station_chest", DataKind.SPACE),
            Map.entry("space_station_chest_log", DataKind.SPACE),
            Map.entry("space_crates", DataKind.SPACE),
            Map.entry("space_cargo_boxes", DataKind.SPACE),
            Map.entry("space_orders", DataKind.SPACE),
            Map.entry("space_vehicle_controls", DataKind.SPACE),
            Map.entry("space_vehicle_backups", DataKind.SPACE),
            Map.entry("space_race_times", DataKind.SPACE),
            Map.entry("space_auction", DataKind.BANK),
            Map.entry("space_auction_changes", DataKind.BANK),
            Map.entry("space_race_stakes", DataKind.BANK),
            Map.entry("space_payouts", DataKind.BANK));

    @Test
    void everyTableHasItsKind() throws Exception {
        Map<String, DataKind> found = new TreeMap<>();
        for (Class<?> entity : entities()) {
            if (SHARED.contains(entity)) {
                assertFalse(Scoped.class.isAssignableFrom(entity), entity.getSimpleName());
                continue;
            }
            assertTrue(Scoped.class.isAssignableFrom(entity), entity.getSimpleName() + " is not Scoped");
            DataOf kind = entity.getAnnotation(DataOf.class);
            assertNotNull(kind, entity.getSimpleName() + " has no @DataOf");
            found.put(entity.getAnnotation(Table.class).name(), kind.value());
        }
        assertEquals(new TreeMap<>(KINDS), found);
    }

    /** Else a row of one server would block the same one of another, and a copy to a group would be left out. */
    @Test
    void theKeysHaveTheScope() throws Exception {
        for (Class<?> entity : entities()) {
            if (SHARED.contains(entity)) continue;
            Field scope = entity.getDeclaredField(Scoped.COLUMN);
            assertEquals(Scoped.LENGTH, scope.getAnnotation(Column.class).length(), entity.getSimpleName());
            if (entity.isAnnotationPresent(IdClass.class)) {
                assertTrue(scope.isAnnotationPresent(Id.class), entity.getSimpleName() + ": scope is not in the id");
            }
            for (UniqueConstraint unique : entity.getAnnotation(Table.class).uniqueConstraints()) {
                assertTrue(
                        Arrays.asList(unique.columnNames()).contains(Scoped.COLUMN),
                        entity.getSimpleName() + ": " + unique.name());
            }
            for (Field field : entity.getDeclaredFields()) {
                Column column = field.getAnnotation(Column.class);
                assertFalse(column != null && column.unique(), entity.getSimpleName() + "." + field.getName());
            }
        }
    }

    private static List<Class<?>> entities() throws IOException, URISyntaxException {
        Path root = Path.of(SQLFlag.class
                .getProtectionDomain()
                .getCodeSource()
                .getLocation()
                .toURI());
        try (Stream<Path> files = Files.walk(root)) {
            return files.map(root::relativize)
                    .map(Path::toString)
                    .filter(name -> name.endsWith(".class") && !name.contains("$"))
                    .map(name ->
                            name.substring(0, name.length() - ".class".length()).replace('/', '.'))
                    .filter(name -> name.substring(name.lastIndexOf('.') + 1).startsWith("SQL"))
                    .map(ScopedTablesTest::load)
                    .filter(type -> type.isAnnotationPresent(Entity.class))
                    .<Class<?>>map(type -> type)
                    .toList();
        }
    }

    private static Class<?> load(String name) {
        try {
            return Class.forName(name, false, ScopedTablesTest.class.getClassLoader());
        } catch (ClassNotFoundException ex) {
            throw new IllegalStateException(name, ex);
        }
    }
}
