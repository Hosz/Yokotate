package com.kyofoundation.yokotate;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class YokotateApplication {

	public static void main(String[] args) {
		SpringApplication.run(YokotateApplication.class, args);
	}

}
