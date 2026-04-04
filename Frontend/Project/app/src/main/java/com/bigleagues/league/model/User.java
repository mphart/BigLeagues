package com.bigleagues.league.model;

import androidx.annotation.NonNull;

/**
 * Data model representing a user in the context of a league.
 * Contains basic profile information and status.
 */
public class User {
    /** The unique identifier for the user. */
    public Long id;
    /** The user's unique login name. */
    public String username;
    /** The user's email address. */
    public String email;
    /** The user's full name. */
    public String name;
    /** The user's residential zipcode. */
    public int zipcode;
    /** The user's residential state. */
    public String state;
    /** Flag indicating if the user account is currently active. */
    public boolean ifActive;

    @NonNull
    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", username='" + username + '\'' +
                ", email='" + email + '\'' +
                ", name='" + name + '\'' +
                ", zipcode=" + zipcode +
                ", state='" + state + '\'' +
                ", ifActive=" + ifActive +
                '}';
    }
}