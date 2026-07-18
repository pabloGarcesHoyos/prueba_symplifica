package com.symplifica.dashboard.validation;

/**
 * Shared regex patterns used by both request DTOs (the "official" validation
 * boundary) and JPA entities (defense-in-depth on flush) — kept in one place
 * so the two never drift apart.
 */
public final class ValidationPatterns {

    /**
     * Letters (Unicode-aware, so tildes/ñ are allowed), spaces and hyphens
     * only — no digits, no other symbols. Used for a person's name.
     */
    public static final String PERSON_NAME = "^[\\p{L}][\\p{L}\\s-]*$";

    /**
     * Same as {@link #PERSON_NAME} but also allows digits — a benefit's name
     * legitimately contains things like "Bono Q1 2026".
     */
    public static final String NAME_WITH_NUMBERS = "^[\\p{L}0-9][\\p{L}0-9\\s-]*$";

    /**
     * 3-50 characters, ASCII alphanumeric plus {@code . _ -} — no spaces, no
     * other symbols. A username doubles as a login identifier, so it's kept
     * ASCII-only and unambiguous to type, unlike a person's display name.
     */
    public static final String USERNAME = "^[a-zA-Z0-9._-]{3,50}$";

    /**
     * Minimum password complexity for this exercise: at least 8 characters,
     * with at least one letter and one digit. Deliberately not requiring
     * uppercase/lowercase mix or special characters — that tends to push
     * users toward predictable substitutions ("Password1!") without a
     * meaningful strength gain, and 8 chars + letter + digit is a reasonable
     * floor for a small internal admin tool, not a public-facing system.
     */
    public static final String PASSWORD_COMPLEXITY = "^(?=.*[A-Za-z])(?=.*\\d).{8,}$";

    private ValidationPatterns() {
    }
}
