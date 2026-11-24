package com.example.donezo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class DonezoApplication {

	public static void main(String[] args) {
		SpringApplication.run(DonezoApplication.class, args);
	}

}
