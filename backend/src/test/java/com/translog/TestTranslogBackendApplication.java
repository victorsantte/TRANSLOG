package com.translog;

import org.springframework.boot.SpringApplication;

public class TestTranslogBackendApplication {

	public static void main(String[] args) {
		SpringApplication.from(TranslogBackendApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
