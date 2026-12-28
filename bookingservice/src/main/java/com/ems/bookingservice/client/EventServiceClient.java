package com.ems.bookingservice.client;

import com.ems.bookingservice.dto.EventReservationRequest;
import com.ems.bookingservice.dto.EventReservationResponse;
import com.ems.bookingservice.dto.EventResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;


@Component
public class EventServiceClient {

    private final RestTemplate restTemplate;
    private final String eventBaseUrl;

    public EventServiceClient(RestTemplate restTemplate, @Value("${event.service.base.url}") String eventBaseUrl){

        this.restTemplate = restTemplate;
        this.eventBaseUrl = eventBaseUrl;
    }

    public EventReservationResponse reserveSeats(EventReservationRequest request){

        String url = eventBaseUrl + "/api/events/reservations";
        try{
            ResponseEntity<EventReservationResponse> response = restTemplate.postForEntity(
                    url, request, EventReservationResponse.class
            );

            EventReservationResponse body = response.getBody();

            if(body == null){
                throw new RuntimeException("Invalid Request");
            }
            return body;
        }
        catch (Exception e){
            throw new RuntimeException("Something went wrong", e);
        }

    }

    public void releaseReservation(String reservationId){
        String url = eventBaseUrl + "/api/events/reservations/" +reservationId;
        try{
            restTemplate.delete(url);
        }
        catch(Exception e){
            throw new RuntimeException("Something went wrong", e);
        }

    }

    public EventResponse getEvent(String eventId){
        String url = eventBaseUrl + "/api/events/" +eventId;
        try{
            ResponseEntity<EventResponse> response = restTemplate.getForEntity(url, EventResponse.class);
            EventResponse body = response.getBody();
            if(body == null){
                throw new RuntimeException("Empty Response from Event Service");
            }
            return  body;
        }
        catch (Exception e){
            throw new RuntimeException("Failed to fetch event", e);
        }
    }
}
