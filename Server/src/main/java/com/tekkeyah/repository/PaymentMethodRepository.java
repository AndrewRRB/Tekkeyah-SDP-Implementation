package com.tekkeyah.repository;

import com.tekkeyah.model.entity.PaymentMethod;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentMethodRepository extends JpaRepository<PaymentMethod, Integer> {

    Optional<PaymentMethod> findByKind(String kind);

    boolean existsByKind(String kind);
}
