package com.bigleagues.league.model;

import androidx.annotation.NonNull;

public class User {
    public Long id;
    public String username;
    public String email;
    public String name;
    public int zipcode;
    public String state;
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
