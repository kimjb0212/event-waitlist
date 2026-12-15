package com.example.eventwaitlist;

import jakarta.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EventService {

    private final EventRepository eventRepository;

    public EventService(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @PostConstruct
    public void initData() {
        if (eventRepository.count() == 0) {
            eventRepository.save(new Event("동아리 보드게임 모임", 1));
            eventRepository.save(new Event("자바 스터디", 4));
        }
    }

    public List<Event> getEvents() {
        return eventRepository.findAll();
    }

    public Event getEvent(int id) {
        return findEvent(id);
    }

    public Event createEvent(String name, int capacity) {
        return eventRepository.save(new Event(name, capacity));
    }

    public void deleteEvent(int id) {
        Event event = findEvent(id);
        eventRepository.delete(event);
    }

    @Transactional
    public Map<String, Object> join(int id, String name, String email) {
        Event event = findEventForUpdate(id);

        if (name == null || name.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "이름을 입력해주세요");
        }
        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "이메일을 입력해주세요");
        }

        String cleanName = name.trim();
        String cleanEmail = email.trim().toLowerCase();

        if (findByEmail(event.getParticipants(), cleanEmail) != null
                || findByEmail(event.getWaitlist(), cleanEmail) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 신청했어요");
        }

        Participant participant = new Participant(cleanName, cleanEmail);

        String status;
        if (event.getParticipants().size() < event.getCapacity()) {
            event.getParticipants().add(participant);
            status = "JOINED";
        } else {
            event.getWaitlist().add(participant);
            status = "WAITLISTED";
        }

        Map<String, Object> result = new HashMap<>();
        result.put("eventId", id);
        result.put("name", cleanName);
        result.put("status", status);
        result.put("participants", event.getParticipants());
        result.put("waitlist", event.getWaitlist());
        return result;
    }

    @Transactional
    public Map<String, Object> cancel(int id, String email) {
        Event event = findEventForUpdate(id);

        List<Participant> participants = event.getParticipants();
        List<Participant> waitlist = event.getWaitlist();

        String target = email == null ? "" : email.trim().toLowerCase();
        Participant found = findByEmail(participants, target);

        Participant promoted = null;
        if (found != null) {
            participants.remove(found);
            if (!waitlist.isEmpty()) {
                promoted = waitlist.remove(0);
                participants.add(promoted);
            }
        } else {
            found = findByEmail(waitlist, target);
            if (found == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "신청 내역이 없어요");
            }
            waitlist.remove(found);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("eventId", id);
        result.put("canceled", found.getName());
        result.put("promoted", promoted == null ? null : promoted.getName());
        result.put("participants", participants);
        result.put("waitlist", waitlist);
        return result;
    }

    public Map<String, Object> getStatus(int id) {
        Event event = findEvent(id);

        Map<String, Object> result = new HashMap<>();
        result.put("eventId", id);
        result.put("name", event.getName());
        result.put("capacity", event.getCapacity());
        result.put("remaining", event.getCapacity() - event.getParticipants().size());
        result.put("participants", event.getParticipants());
        result.put("waitlist", event.getWaitlist());
        return result;
    }

    private Participant findByEmail(List<Participant> list, String email) {
        for (Participant p : list) {
            if (p.getEmail().equalsIgnoreCase(email)) {
                return p;
            }
        }
        return null;
    }

    private Event findEvent(int id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "행사가 없어요"));
    }

    private Event findEventForUpdate(int id) {
        return eventRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "행사가 없어요"));
    }
}