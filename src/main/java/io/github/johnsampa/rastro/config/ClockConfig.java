package io.github.johnsampa.rastro.config;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Relógio injetável. Como os dados são fictícios e têm datas fixas, o protótipo usa um "agora"
 * fixo (rastro.agora) para que os casos deem sempre o mesmo resultado. Sem a propriedade, usa o
 * relógio real.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock(@Value("${rastro.agora:}") String agora) {
        if (agora == null || agora.isBlank()) {
            return Clock.systemUTC();
        }
        return Clock.fixed(Instant.parse(agora), ZoneOffset.UTC);
    }
}
