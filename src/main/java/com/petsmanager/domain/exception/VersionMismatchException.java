package com.petsmanager.domain.exception;

public class VersionMismatchException extends RuntimeException {

    public VersionMismatchException(Long expected, Long actual) {
        super("Version mismatch: expected " + expected + " but current version is " + actual);
    }
}
