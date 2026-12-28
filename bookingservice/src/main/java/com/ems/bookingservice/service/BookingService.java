package com.ems.bookingservice.service;

import com.ems.bookingservice.client.EventServiceClient;
import com.ems.bookingservice.dto.*;
import com.ems.bookingservice.entity.Booking;
import com.ems.bookingservice.enums.BookingStatus;
import com.ems.bookingservice.exception.BookingAlreadyCancelledException;
import com.ems.bookingservice.exception.ResourceNotFoundException;
import com.ems.bookingservice.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final EventServiceClient eventServiceClient;

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);

    public BookingResponse createBooking(CreateBookingRequest request){

//        EventResponse eventDetails = eventServiceClient.getEvent(request.eventId());
        EventReservationRequest reservationRequest = new EventReservationRequest(
                request.eventId(), request.seatCount());
        EventReservationResponse reservationResponse = eventServiceClient.reserveSeats(reservationRequest);

        try {
            Booking booking = new Booking("BKG" + UUID.randomUUID(), request.customerId(), reservationResponse.eventId(),
                    reservationResponse.seatCount(), BookingStatus.CONFIRMED, reservationResponse.reservationId());

            Booking savedBooking = bookingRepository.save(booking);
            return mapToBookingResponse(savedBooking);
        }
        catch(DataAccessException ex){
            log.error("Failed To Save Booking, Attempting to release reservation: {}", reservationResponse.reservationId(), ex);

            try{
                eventServiceClient.releaseReservation(reservationResponse.reservationId());
            }
            catch (RuntimeException compensationException){
                log.error("Failed to release reservation after Booking failure: {}",
                        reservationResponse.reservationId(),compensationException);
            }

            throw ex;
        }

    }

    public  BookingResponse getBookingById(String bookingId){
        Booking booking =  bookingRepository.findByBookingId(bookingId).orElseThrow(() -> new ResourceNotFoundException("Booking Doesn't Exist: "+bookingId));
        return mapToBookingResponse(booking);
    }


    public List<BookingResponse> getAllBookings(){
        return bookingRepository.findAll().stream().map(this::mapToBookingResponse).toList();
    }

    public void cancelBooking(String bookingId){
        Booking booking = bookingRepository.findByBookingId(bookingId).orElseThrow(() -> new ResourceNotFoundException("Booking Doesn't Exist: "+bookingId));
        if(booking.getBookingStatus() != BookingStatus.CANCELLED){
            eventServiceClient.releaseReservation(booking.getReservationId());
            booking.setBookingStatus(BookingStatus.CANCELLED);
            bookingRepository.save(booking);
        }
        else{
            throw new BookingAlreadyCancelledException("Booking is already cancelled: "+bookingId);
        }
    }

    private BookingResponse mapToBookingResponse(Booking booking){

        return new BookingResponse(booking.getBookingId(), booking.getCustomerId(), booking.getEventId(),
                booking.getSeatCount(), booking.getReservationId(), booking.getBookingStatus(), booking.getCreatedAt());
    }
}
