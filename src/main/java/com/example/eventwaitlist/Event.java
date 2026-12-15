package com.example.eventwaitlist;

import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Version;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Version
    private Long version;

    private String name;
    private int capacity;

    @ElementCollection(fetch = FetchType.EAGER)
    @OrderColumn
    private List<Participant> participants = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @OrderColumn
    private List<Participant> waitlist = new ArrayList<>();

    protected Event() {
    }

    public Event(String name, int capacity) {
        this.name = name;
        this.capacity = capacity;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getCapacity() {
        return capacity;
    }

    public List<Participant> getParticipants() {
        return participants;
    }

    public List<Participant> getWaitlist() {
        return waitlist;
    }
}