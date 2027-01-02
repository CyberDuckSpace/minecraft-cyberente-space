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
package de.datenente.cyberente.space.vehicles.backup;

import de.datenente.cyberente.hibernate.DataOf;
import de.datenente.cyberente.hibernate.Scoped;
import de.datenente.cyberente.serverdata.DataKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;
import lombok.NoArgsConstructor;

/** A {@link VehicleBackup}. Not copied to another group: it belongs to the worlds of its server. */
@NoArgsConstructor
@Entity
@Table(
        name = "space_vehicle_backups",
        indexes = @Index(name = "ix_space_vehicle_backups_server", columnList = "scope, server"),
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_space_vehicle_backups_backup",
                        columnNames = {"scope", "backupId"}))
@DataOf(value = DataKind.SPACE, copy = false)
public class SQLVehicleBackup implements Scoped {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** {@link Scoped}: key of the server or group of {@code space} (ADR-074). */
    @Column(nullable = false, length = Scoped.LENGTH)
    private String scope;

    /** Whose worlds it is in. */
    @Column(nullable = false, length = 36)
    private String server;

    @Column(nullable = false, length = 36)
    private String backupId;

    @Column(nullable = false, length = 36)
    private String ownerUuid;

    @Column(nullable = false, length = 100)
    private String world;

    @Column(nullable = false)
    private double x;

    @Column(nullable = false)
    private double y;

    @Column(nullable = false)
    private double z;

    @Column(nullable = false)
    private float yaw;

    @Column(nullable = false, columnDefinition = "longblob")
    private byte[] item;

    /** Milliseconds since 1970. */
    @Column(nullable = false)
    private long placedAt;

    SQLVehicleBackup(String scope, String server, VehicleBackup backup, long placedAt) {
        this.scope = scope;
        this.server = server;
        this.backupId = backup.id().toString();
        this.ownerUuid = backup.owner().toString();
        this.world = backup.world();
        this.x = backup.x();
        this.y = backup.y();
        this.z = backup.z();
        this.yaw = backup.yaw();
        this.item = backup.item();
        this.placedAt = placedAt;
    }

    VehicleBackup backup() {
        return new VehicleBackup(
                UUID.fromString(this.backupId),
                UUID.fromString(this.ownerUuid),
                this.world,
                this.x,
                this.y,
                this.z,
                this.yaw,
                this.item);
    }
}
