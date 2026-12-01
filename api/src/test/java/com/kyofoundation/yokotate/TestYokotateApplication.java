package com.kyofoundation.yokotate;

import org.springframework.boot.SpringApplication;

public class TestYokotateApplication {

	public static void main(String[] args) {
		SpringApplication.from(YokotateApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
