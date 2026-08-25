package com.payment.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.payment.service.OrderService;

@RestController
@RequestMapping("payments")
public class PaymentController {

	private final OrderService orderService;

	public PaymentController(OrderService orderService) {
		super();
		this.orderService = orderService;
	}

	@GetMapping("/{id}")
	public String getPayment(@PathVariable int id) {

		return orderService.getPayment(id);
	}
}