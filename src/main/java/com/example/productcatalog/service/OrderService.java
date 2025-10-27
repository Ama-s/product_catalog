package com.example.productcatalog.service;

import com.example.productcatalog.dto.OrderItemResponse;
import com.example.productcatalog.dto.OrderRequest;
import com.example.productcatalog.dto.OrderResponse;
import com.example.productcatalog.model.OrderItem;
import com.example.productcatalog.model.Order;
import com.example.productcatalog.model.Product;
import com.example.productcatalog.repo.OrderRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class OrderService {
    private final OrderRepo orderRepo;
    private final ProductService productService;

    public OrderService(OrderRepo orderRepo, ProductService productService) {
        this.orderRepo = orderRepo;
        this.productService = productService;
    }

    @Transactional

    public OrderResponse createOrder(OrderRequest orderRequest) {

        Order order = new Order();

        if (orderRequest.getItems() == null || orderRequest.getItems().isEmpty()) {
            throw new RuntimeException("Order must have at least one item");
        }

        List<OrderItem> orderItems = orderRequest.getItems().stream()
                .map(itemRequest -> {
                    // Fetch Product using ID from DTO and validate
                    Product product = productService.findProductById(itemRequest.getProductId())
                            .orElseThrow(() -> new RuntimeException("Product with id " + itemRequest.getProductId() + " not found"));

                    if (product.getStockQuantity() < itemRequest.getQuantity()) {
                        throw new RuntimeException("Product with id " + product.getId() + " has insufficient stock");
                    }

                    product.setStockQuantity(product.getStockQuantity() - itemRequest.getQuantity());
                    productService.saveProduct(product);

                    // Build the OrderItem entity
                    OrderItem orderItem = new OrderItem();
                    orderItem.setProduct(product);
                    orderItem.setQuantity(itemRequest.getQuantity());
                    orderItem.setOrder(order); // Set the back-reference

                    return orderItem;
                })
                .collect(Collectors.toList());

        // Set properties on the main Order entity
        double total = orderItems.stream()
                .mapToDouble(item -> item.getProduct().getPrice() * item.getQuantity())
                .sum();
        order.setOrderItems(orderItems);
        order.setTotalPrice(total);
        order.setOrderDate(LocalDate.now());

        Order savedOrder = orderRepo.save(order);

        // Map saved JPA entity to Response DTO
        return mapToResponse(savedOrder);
    }

    public List<OrderResponse> findAllOrders() {
        List<Order> orders = orderRepo.findAll();

        // It then maps the full entity list to a DTO list
        return orders.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public Optional<OrderResponse> findOrderById(Long id) {
        return orderRepo.findById(id)
                .map(this::mapToResponse);
    }

    public List<OrderResponse> findByOrderDate(LocalDate orderDate) {
        return orderRepo.findByOrderDate(orderDate).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private OrderResponse mapToResponse(Order order) {
        OrderResponse response = new OrderResponse();

        // Map simple fields
        response.setId(order.getId());
        response.setOrderDate(order.getOrderDate());
        response.setTotalPrice(order.getTotalPrice());

        // Map the items list (This ensures lazy-loaded properties are fetched!)
        List<OrderItemResponse> itemResponses = order.getOrderItems().stream()
                .map(item -> {
                    OrderItemResponse itemResponse = new OrderItemResponse();
                    // Accessing item.getProduct() inside the service/transaction
                    // ensures the product data is fetched before the session closes.
                    itemResponse.setProductId(item.getProduct().getId());
                    itemResponse.setProductName(item.getProduct().getName());
                    itemResponse.setPrice(item.getProduct().getPrice());
                    itemResponse.setQuantity(item.getQuantity());
                    return itemResponse;
                })
                .collect(Collectors.toList());

        response.setItems(itemResponses);
        return response;
    }
}
