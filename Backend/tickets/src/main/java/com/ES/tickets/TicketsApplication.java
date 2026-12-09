package com.ES.tickets;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@SpringBootApplication
public class  TicketsApplication {

	public static void main(String[] args) {
		SpringApplication.run(TicketsApplication.class, args);

		String nuevoHash = new BCryptPasswordEncoder().encode("User1234*");
		System.out.println(nuevoHash);
	}

}
