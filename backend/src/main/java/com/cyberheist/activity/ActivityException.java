package com.cyberheist.activity;

import com.cyberheist.exception.ApiException;
import org.springframework.http.HttpStatus;

/** An activity-feed request that cannot be served as shaped (Phase 23 cursor). */
public class ActivityException extends ApiException {

    public ActivityException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }

    public static ActivityException incompleteCursor() {
        return new ActivityException("Feed cursor must include both the timestamp and the id");
    }

    public static ActivityException invalidCursor() {
        return new ActivityException("Invalid feed cursor");
    }
}
