package com.ems.eventservice.service;

import com.ems.eventservice.dto.*;
import com.ems.eventservice.entity.Event;
import com.ems.eventservice.entity.Reservation;
import com.ems.eventservice.enums.ReservationStatus;
import com.ems.eventservice.exceptions.InsufficientSeatsException;
import com.ems.eventservice.exceptions.ResourceAlreadyExistsException;
import com.ems.eventservice.exceptions.ResourceNotFoundException;
import com.ems.eventservice.repo.EventRepository;
import com.ems.eventservice.repo.ReservationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EventService {

    private final EventRepository eventRepository;
    private final ReservationRepository reservationRepository;

    public EventResponse createEvent(CreateEventRequest request){
        if(eventRepository.existsByEventId(request.eventId())){
              throw new ResourceAlreadyExistsException("Event Already Exists: "+request.eventId());
        }
        Event event = new Event(request.eventId(), request.eventName(),
                request.venue(), request.totalSeats());

        Event savedEvent = eventRepository.save(event);

        return mapToEventResponse(savedEvent);

    }

    public List<EventResponse> findAllEvents(){

        return eventRepository.findAll().stream().
                map(this::mapToEventResponse).toList();
    }

    public EventResponse findEventByEventId(String eventId){
        Event event = eventRepository.findByEventId(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event Not Found: "+eventId));
        return mapToEventResponse(event);
    }

    @Transactional
    public EventResponse updateEvent(String eventId, UpdateEventRequest request) {

        // 1. Retrieve the existing event
        Event event = eventRepository.findByEventIdWithLock(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found: " + eventId));

        // 2. Calculate already reserved seats
        int reservedSeats = event.getTotalSeats() - event.getAvailableSeats();

        // 3. Validate new capacity
        if (request.totalSeats() < reservedSeats) {
            throw new InsufficientSeatsException(
                    "Cannot reduce capacity below already reserved seats: " + reservedSeats
            );
        }

        // 4. Update event details
        event.setEventName(request.eventName());
        event.setVenue(request.venue());
        event.setTotalSeats(request.totalSeats());

        // 5. Recalculate available seats
        int newAvailableSeats = request.totalSeats() - reservedSeats;
        event.setAvailableSeats(newAvailableSeats);

        // 6. Save and return updated event
        return mapToEventResponse(eventRepository.save(event));
    }

    @Transactional
    public ReservationResponse createReservation(ReservationRequest request){

        Event event = eventRepository.findByEventIdWithLock(request.eventId())
                .orElseThrow(() -> new ResourceNotFoundException("Event doesn't exist: "+request.eventId()));

        if (request.seatCount() <= 0)
            throw new IllegalArgumentException("Seat Count must be greater than 0");

        if(event.getAvailableSeats() < request.seatCount())
            throw new InsufficientSeatsException("Insufficient seat count");

        event.setAvailableSeats(event.getAvailableSeats() - request.seatCount());

        Reservation newReservation = new Reservation("RES-"+ UUID.randomUUID(), event, request.seatCount(), ReservationStatus.RESERVED);

        eventRepository.save(event);

        return mapToReservationResponse(reservationRepository.save(newReservation));

    }

    @Transactional
    public void releaseReservation(String reservationId){
        Reservation reservation = reservationRepository.findByReservationIdWithLock(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("No Reservation Found: "+reservationId));

        if(reservation.getStatus() == ReservationStatus.RELEASED){
            throw new IllegalArgumentException("Reservation is already released");
        }

        // 3. Lock the associated Event record
        Event event = eventRepository.findByEventIdWithLock(
                        reservation.getEvent().getEventId())
                .orElseThrow(() -> new ResourceNotFoundException("Event doesn't exist"));

        event.setAvailableSeats(event.getAvailableSeats() + reservation.getSeatCount());

        reservation.setStatus(ReservationStatus.RELEASED);

        eventRepository.save(event);

        reservationRepository.save(reservation);
    }


    private EventResponse mapToEventResponse(Event event) {

        return new EventResponse(event.getEventId(), event.getEventName(), event.getVenue(),
                event.getTotalSeats(), event.getAvailableSeats(), event.getCreatedAt());
    }

    private ReservationResponse mapToReservationResponse(Reservation reservation){
        return new ReservationResponse(reservation.getReservationId(), reservation.getEvent().getEventId(),
                reservation.getSeatCount(), reservation.getStatus(), reservation.getCreatedAt());
    }
}
