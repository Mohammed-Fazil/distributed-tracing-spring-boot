package com.payment.service;

import org.springframework.stereotype.Service;

@Service
public class OrderService {

	
	public String getPayment(int id)
	{
		return "Payment successful for order " + id;
	}
}
