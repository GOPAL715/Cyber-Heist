package com.cyberheist.liveroom;

import com.cyberheist.exception.ApiException;
import org.springframework.http.HttpStatus;

/**
 * Live-room failures. Unknown codes and non-participants' views read
 * as not found (a room code is a capability); state violations are
 * conflicts so the client can refresh and show the current room.
 */
public class LiveRoomException extends ApiException {

    public LiveRoomException(HttpStatus status, String message) {
        super(status, message);
    }

    public static LiveRoomException roomNotFound() {
        return new LiveRoomException(HttpStatus.NOT_FOUND, "Live room not found");
    }

    public static LiveRoomException notParticipant() {
        return new LiveRoomException(HttpStatus.NOT_FOUND, "Live room not found");
    }

    public static LiveRoomException onlyHost() {
        return new LiveRoomException(HttpStatus.FORBIDDEN, "Only the host can do that");
    }

    public static LiveRoomException notActive() {
        return new LiveRoomException(HttpStatus.CONFLICT, "This room is not running");
    }

    public static LiveRoomException alreadyStarted() {
        return new LiveRoomException(HttpStatus.CONFLICT, "This room has already started");
    }

    public static LiveRoomException alreadyFinished() {
        return new LiveRoomException(HttpStatus.CONFLICT, "This room has finished");
    }

    public static LiveRoomException roomFull() {
        return new LiveRoomException(HttpStatus.BAD_REQUEST, "This room is full");
    }
}
