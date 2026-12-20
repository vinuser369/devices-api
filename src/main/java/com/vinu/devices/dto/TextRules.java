package com.vinu.devices.dto;

/** Validation rules for text, shared by the request classes and the brand filter. */
public final class TextRules {

    /** Text without null characters and broken emoji, because PostgreSQL cannot store them. */
    public static final String STORABLE_TEXT = "[^\\x00\\uD800-\\uDFFF]*";

    public static final String STORABLE_TEXT_MESSAGE = "must not contain invalid characters";

    private TextRules() {
    }
}
