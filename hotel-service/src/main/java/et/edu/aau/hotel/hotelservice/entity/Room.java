package et.edu.aau.hotel.hotelservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "rooms")
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hotel_id", nullable = false)
    private Hotel hotel;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_type_id", nullable = false)
    private RoomType roomType;

    @Column(name = "room_number", nullable = false, length = 20)
    private String roomNumber;

    @Column(name = "floor")
    private Integer floor;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private RoomStatus status;

    @Column(name = "current_reservation_id")
    private UUID currentReservationId;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Room() {
    }

    public Room(Hotel hotel, RoomType roomType, String roomNumber, Integer floor,
                RoomStatus status, String notes) {
        this.hotel = hotel;
        this.roomType = roomType;
        this.roomNumber = roomNumber;
        this.floor = floor;
        this.status = status;
        this.notes = notes;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void updateDetails(RoomType roomType, String roomNumber, Integer floor, String notes) {
        this.roomType = roomType;
        this.roomNumber = roomNumber;
        this.floor = floor;
        this.notes = notes;
    }

    public void applyOperationalStatus(RoomStatus newStatus) {
        if (newStatus == RoomStatus.OCCUPIED) {
            throw new IllegalArgumentException(
                    "OCCUPIED status is managed exclusively by the reservation check-in workflow");
        }
        this.status = newStatus;
        this.currentReservationId = null;
    }

    public void markOccupied(UUID reservationId) {
        this.status = RoomStatus.OCCUPIED;
        this.currentReservationId = reservationId;
    }

    public void releaseToAvailable() {
        this.status = RoomStatus.AVAILABLE;
        this.currentReservationId = null;
    }

    public UUID getId() {
        return id;
    }

    public Hotel getHotel() {
        return hotel;
    }

    public RoomType getRoomType() {
        return roomType;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public Integer getFloor() {
        return floor;
    }

    public RoomStatus getStatus() {
        return status;
    }

    public UUID getCurrentReservationId() {
        return currentReservationId;
    }

    public String getNotes() {
        return notes;
    }

    public Long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
