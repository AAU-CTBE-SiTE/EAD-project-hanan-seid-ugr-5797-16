package et.edu.aau.hotel.hotelservice.exception;

public class InvalidRoomStatusTransitionException extends RuntimeException {
    public InvalidRoomStatusTransitionException(String message) {
        super(message);
    }
}
