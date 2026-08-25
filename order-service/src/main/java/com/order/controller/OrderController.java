package com.order.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.order.client.PaymentClient;

@RestController
@RequestMapping("orders")
public class OrderController {

	private final PaymentClient paymentClient;

	public OrderController(PaymentClient paymentClient) {
		this.paymentClient = paymentClient;
	}

	@GetMapping("/{id}")
	public String getOrder(@PathVariable int id) {

		String paymentResponse = paymentClient.getPayment(id);

		return "Order " + id + " -> " + paymentResponse;
	}
}