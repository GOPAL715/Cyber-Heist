package com.cyberheist.tournament;

import com.cyberheist.exception.ApiException;
import org.springframework.http.HttpStatus;

/** A tournament request that names a season which cannot be shown. */
public class TournamentException extends ApiException {

    public TournamentException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }

    public static TournamentException seasonMustStartOnMonday() {
        return new TournamentException("Tournament seasons start on a Monday");
    }

    public static TournamentException seasonNotStarted() {
        return new TournamentException("That tournament season has not started yet");
    }
}
