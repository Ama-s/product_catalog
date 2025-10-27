package com.example.productcatalog.repo;


import com.example.productcatalog.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface OrderRepo extends JpaRepository<Order, Long> {
    List<Order> findByOrderDate(LocalDate orderDate);
}
