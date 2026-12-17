package com.restart.api;

import org.springframework.boot.SpringApplication;

public class TestRestartApiApplication {

	public static void main(String[] args) {
		SpringApplication.from(RestartApiApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
