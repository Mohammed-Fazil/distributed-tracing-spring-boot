package com.order.controller;

import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import com.order.client.PaymentClient;

@RestController
@RequestMapping("orders")
public class OrderController {
	@Autowired
	private PaymentClient paymentClient;

	@Autowired
	private RestClient restClient;

	

	public OrderController(PaymentClient paymentClient) {
		this.paymentClient = paymentClient;
	}

	@GetMapping("/{id}")
	public String getOrder(@PathVariable int id) {

		String paymentResponse = paymentClient.getPayment(id);

		String body = restClient.get().uri("http://localhost:8082/payments/" + id).retrieve().body(String.class);

		return "Order " + id + " -> " + body;
	}
}