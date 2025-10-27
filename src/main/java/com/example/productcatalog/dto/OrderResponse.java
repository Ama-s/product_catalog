package com.example.productcatalog.dto;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class OrderResponse {
    private Long id;
    private LocalDate orderDate;
    private Double totalPrice;
    private List<OrderItemResponse> items;
}
