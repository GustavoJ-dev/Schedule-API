package com.gestaoescalas.schedule.config;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.mysql.MySQLContainer;

@TestConfiguration(proxyBeanMethods = false)
public class TestContainersConfiguration {

    @Bean
    @ServiceConnection
    MySQLContainer mySQLContainer(){

        return new MySQLContainer("mysql:8.4.13")
                .withDatabaseName("schedule_db")
                .withUsername("schedule_user")
                .withPassword("schedulePassword");
    }

}
