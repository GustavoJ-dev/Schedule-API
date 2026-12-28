package com.gestaoescalas.schedule.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Configura e disponibiliza um relógio UTC para a aplicação.
 *
 * O Clock é utilizado para centralizar o controle de tempo,
 * facilitando a implementação e os testes de funcionalidades
 * que dependem de datas e horários.
 */
@Configuration
public class TimeConfig {

    /**
     * Cria um bean de Clock utilizando o horário atual em UTC.
     *
     * @return relógio configurado para utilizar o fuso horário UTC.
     */
    @Bean
    public Clock clock(){

        return Clock.systemUTC();
    }
}
