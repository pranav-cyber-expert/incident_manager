package com.pranav.incidentmanager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableAsync
public class IncidentManagerApplication {

	public static void main(String[] args) {
		SpringApplication.run(IncidentManagerApplication.class, args);
	}

}
