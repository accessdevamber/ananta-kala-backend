package com.anantakala.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

//@ConfigurationPropertiesScan discovers classes annotated with @ConfigurationProperties within the
//application package hierarchy and registers them as Spring beans.
@SpringBootApplication
@ConfigurationPropertiesScan
public class AnantaKalaBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(AnantaKalaBackendApplication.class, args);
	}

}
