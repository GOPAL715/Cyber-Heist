package com.cyberheist.duel;

import com.cyberheist.exception.ApiException;
import org.springframework.http.HttpStatus;

/**
 * Duel failures. Duels and players the caller cannot see are reported as
 * not found; state errors (already answered, not a friend) are distinguished
 * so the client can show the right message.
 */
public class DuelException extends ApiException {

    public DuelException(HttpStatus status, String message) {
        super(status, message);
    }

    public static DuelException duelNotFound() {
        return new DuelException(HttpStatus.NOT_FOUND, "Duel not found");
    }

    public static DuelException playerNotFound() {
        return new DuelException(HttpStatus.NOT_FOUND, "Player not found");
    }

    public static DuelException notFriends() {
        return new DuelException(HttpStatus.BAD_REQUEST, "You can only duel players you are friends with");
    }

    public static DuelException selfDuel() {
        return new DuelException(HttpStatus.BAD_REQUEST, "You cannot duel yourself");
    }

    public static DuelException notPending() {
        return new DuelException(HttpStatus.BAD_REQUEST, "This duel is no longer pending");
    }

    public static DuelException notActive() {
        return new DuelException(HttpStatus.BAD_REQUEST, "This duel is not active");
    }

    public static DuelException puzzleNotFound() {
        return new DuelException(HttpStatus.NOT_FOUND, "Puzzle not found for this duel");
    }
}
