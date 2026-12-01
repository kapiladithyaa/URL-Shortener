package com.kapiladithyaa;

public class AliasTakenException extends IllegalArgumentException {

    public AliasTakenException(String alias) {
        super("Alias already taken: " + alias);
    }
}