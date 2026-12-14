package com.example.eventwaitlist;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping("/events")
    public List<Event> events() {
        return eventService.getEvents();
    }

    @GetMapping("/events/{id}")
    public Event event(@PathVariable("id") int id) {
        return eventService.getEvent(id);
    }

    @PostMapping("/events")
    public Event createEvent(@Valid @RequestBody EventCreateRequest request) {
        return eventService.createEvent(request.name(), request.capacity());
    }

    @PostMapping("/events/{id}/join")
    public Map<String, Object> join(@PathVariable("id") int id,
                                    @Valid @RequestBody ParticipantRequest request) {
        return eventService.join(id, request.name(), request.email());
    }

    @PostMapping("/events/{id}/cancel")
    public Map<String, Object> cancel(@PathVariable("id") int id,
                                      @Valid @RequestBody ParticipantRequest request) {
        return eventService.cancel(id, request.email());
    }

    @GetMapping("/events/{id}/status")
    public Map<String, Object> status(@PathVariable("id") int id) {
        return eventService.getStatus(id);
    }

    @DeleteMapping("/events/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEvent(@PathVariable("id") int id) {
        eventService.deleteEvent(id);
    }
}