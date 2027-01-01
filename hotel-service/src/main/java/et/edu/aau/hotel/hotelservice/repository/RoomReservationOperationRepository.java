package et.edu.aau.hotel.hotelservice.repository;

import et.edu.aau.hotel.hotelservice.entity.RoomOperationType;
import et.edu.aau.hotel.hotelservice.entity.RoomReservationOperation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface RoomReservationOperationRepository extends JpaRepository<RoomReservationOperation, UUID> {

    boolean existsByRoomId(UUID roomId);

    boolean existsByRoomIdAndReservationIdAndOperationType(
            UUID roomId, UUID reservationId, RoomOperationType operationType);

    boolean existsByRoomIdAndReservationIdAndOperationTypeAndIdempotencyKey(
            UUID roomId, UUID reservationId, RoomOperationType operationType, String idempotencyKey);

    /**
     * Checks whether a successful CHECK_IN exists for this room and reservation
     * that has NOT been compensated by a matching CHECK_IN_COMPENSATED record.
     */
    @Query("""
            SELECT COUNT(ci) > 0
            FROM RoomReservationOperation ci
            WHERE ci.room.id = :roomId
              AND ci.reservationId = :reservationId
              AND ci.operationType = et.edu.aau.hotel.hotelservice.entity.RoomOperationType.CHECK_IN
              AND NOT EXISTS (
                  SELECT 1
                  FROM RoomReservationOperation comp
                  WHERE comp.room.id = ci.room.id
                    AND comp.reservationId = ci.reservationId
                    AND comp.operationType = et.edu.aau.hotel.hotelservice.entity.RoomOperationType.CHECK_IN_COMPENSATED
                    AND comp.idempotencyKey = ci.idempotencyKey
              )
            """)
    boolean existsUncompensatedCheckIn(@Param("roomId") UUID roomId,
                                       @Param("reservationId") UUID reservationId);
}
