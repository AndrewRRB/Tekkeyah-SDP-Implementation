package com.tekkeyah.repository;

import com.tekkeyah.model.entity.Event;
import com.tekkeyah.model.entity.PaymentStatus;
import com.tekkeyah.model.entity.Ticket;
import com.tekkeyah.model.entity.TicketPayment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TicketPaymentRepository extends JpaRepository<TicketPayment, Integer> {

    List<TicketPayment> findByParticularEventAndStatus(Event event, PaymentStatus status);

    List<TicketPayment> findByTicketIn(Collection<Ticket> tickets);

    Optional<TicketPayment> findByTicketAndStatus(Ticket ticket, PaymentStatus status);
}