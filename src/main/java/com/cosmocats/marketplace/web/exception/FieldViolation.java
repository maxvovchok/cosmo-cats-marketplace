package com.cosmocats.marketplace.web.exception;

/** One invalid field or parameter in a validation problem. */
public record FieldViolation(String field, String message) {
}
