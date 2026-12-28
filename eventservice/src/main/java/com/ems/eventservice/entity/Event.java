package com.ems.eventservice.entity;

import jakarta.annotation.Nullable;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "events")
@Getter
@Setter
@NoArgsConstructor
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String eventId;

    @Column(nullable = false)
    private String eventName;

    @Column(nullable = false)
    private String venue;

    @Column(nullable = false)
    private int totalSeats;

    @Column(nullable = false)
    private int availableSeats;

    @Column(nullable = false)
    private LocalDateTime createdAt;


    public Event(String eventId, String eventName, String venue, int totalSeats) {

        this.eventId = eventId;
        this.eventName = eventName;
        this.venue = venue;
        this.totalSeats = totalSeats;
        this.availableSeats= totalSeats;
        this.createdAt = LocalDateTime.now();
    }
}
