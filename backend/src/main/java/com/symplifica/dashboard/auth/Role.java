package com.symplifica.dashboard.auth;

/**
 * Modeled as an enum (not a free-text string column) so the set of valid
 * roles is closed and compiler-checked, even though this exercise only needs
 * one. Adding a second role later is a one-line enum change, not a data
 * migration.
 */
public enum Role {
    ADMIN
}
