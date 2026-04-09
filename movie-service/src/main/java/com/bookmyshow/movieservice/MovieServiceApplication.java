package com.bookmyshow.movieservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.TimeZone;

@SpringBootApplication
public class MovieServiceApplication {
    public static void main(String[] args) {
        // Set the default timezone to Kolkata
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"));
        SpringApplication.run(MovieServiceApplication.class, args);
    }
}
