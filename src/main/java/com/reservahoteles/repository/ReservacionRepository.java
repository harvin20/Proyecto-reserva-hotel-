package com.reservahoteles.repository;

import com.reservahoteles.model.Reservacion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReservacionRepository extends JpaRepository<Reservacion, Long> { }
