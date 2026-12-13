package dev.therapistmatching;

import org.springframework.boot.SpringApplication;

public class TestTherapistMatchingApplication {

	public static void main(String[] args) {
		SpringApplication.from(TherapistMatchingApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
