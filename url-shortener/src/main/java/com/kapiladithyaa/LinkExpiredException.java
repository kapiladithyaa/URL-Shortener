package com.kapiladithyaa;

public class LinkExpiredException extends IllegalArgumentException {

    public LinkExpiredException(String code) {
        super("Link has expired: " + code);
    }
}