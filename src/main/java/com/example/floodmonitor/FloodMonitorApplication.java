package com.example.floodmonitor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@org.springframework.scheduling.annotation.EnableScheduling //aktiviert geplante Aufgaben, damit die Simulation regelmäßig ausgeführt werden kann.
@SpringBootApplication //aktiviert die zentrale Spring-Boot-Konfiguration, darunter automatische Konfiguration und Component Scanning.
public class FloodMonitorApplication {
    public static void main(String[] args) {
        SpringApplication.run(FloodMonitorApplication.class, args);
    }
}
