package com.ems.eventservice.exceptions;

public class InsufficientSeatsException extends RuntimeException{

    public InsufficientSeatsException(String message){
        super(message);
    }
}
