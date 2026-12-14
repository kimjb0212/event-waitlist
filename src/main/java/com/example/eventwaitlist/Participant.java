package com.example.eventwaitlist;

import jakarta.persistence.Embeddable;

@Embeddable
public class Participant {

    private String name;
    private String email;

    protected Participant() {
    }

    public Participant(String name, String email) {
        this.name = name;
        this.email = email;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }
}