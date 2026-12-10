package com.cyberheist.leaderboard;

import com.cyberheist.exception.ApiException;
import org.springframework.http.HttpStatus;

/** A leaderboard request that names a board which does not exist. */
public class LeaderboardException extends ApiException {

    public LeaderboardException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
