package com.order.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestCleintConfiguration {

	@Bean
	public RestClient restClientInstance(RestClient.Builder builder)
	{
		return builder.build();
	}
}
