package com.cyberheist.friend;

import com.cyberheist.exception.ApiException;
import org.springframework.http.HttpStatus;

/**
 * Friend-graph failures. Requests and players the caller may not see are
 * reported as not found rather than forbidden, following the codebase's
 * ownership convention: another player's pending request simply does not
 * exist from the wrong side of the pair.
 */
public class FriendException extends ApiException {

    public FriendException(HttpStatus status, String message) {
        super(status, message);
    }

    public static FriendException requestNotFound() {
        return new FriendException(HttpStatus.NOT_FOUND, "Friend request not found");
    }

    public static FriendException playerNotFound() {
        return new FriendException(HttpStatus.NOT_FOUND, "Player not found");
    }

    public static FriendException selfRequest() {
        return new FriendException(HttpStatus.BAD_REQUEST, "You cannot send a friend request to yourself");
    }

    public static FriendException notPending() {
        return new FriendException(HttpStatus.BAD_REQUEST, "This friend request is no longer pending");
    }
}
