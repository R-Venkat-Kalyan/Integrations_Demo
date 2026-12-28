package com.ems.eventservice.repo;

import com.ems.eventservice.entity.Reservation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    Optional<Reservation> findByReservationId(String reservationId);

    List<Reservation> findByEvent_EventId(String eventId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("Select r from Reservation r where r.reservationId = :reservationId")
    Optional<Reservation> findByReservationIdWithLock(@Param("reservationId") String reservationId);


}
