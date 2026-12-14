package com.cyberheist.player;

import com.cyberheist.exception.ApiException;
import org.springframework.http.HttpStatus;

/** Profile-flair failures: unknown title/avatar, or a title not yet earned. */
public class ProfileException extends ApiException {

    public ProfileException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }

    public static ProfileException unknownTitle() {
        return new ProfileException("Unknown title");
    }

    public static ProfileException titleNotEarned() {
        return new ProfileException("You have not earned that title yet");
    }

    public static ProfileException invalidAvatar() {
        return new ProfileException("That avatar is not available");
    }

    public static ProfileException invalidDeviceToken() {
        return new ProfileException("A valid device token is required");
    }

    public static ProfileException wrongPassword() {
        return new ProfileException("Password is incorrect");
    }
}
