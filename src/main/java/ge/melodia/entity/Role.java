/*
 * Role.java
 *
 * Version 2.0
 *
 * Author: Elene Margalitadze
 *
 * Copyright (c) 2026 Elene Margalitadze
 *
 * 24 December 2026
 *
 * Roles a user can have.
 */
package ge.melodia.entity;

/**
 * USER can manage their own profile, likes and playlists. ADMIN can
 * also manage the music catalog and all users.
 */
public enum Role {
    USER,
    ADMIN
}
