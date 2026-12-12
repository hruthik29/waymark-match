package dev.waymark.match;

import org.springframework.boot.SpringApplication;

public class TestWaymarkMatchApplication {

	public static void main(String[] args) {
		SpringApplication.from(WaymarkMatchApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
