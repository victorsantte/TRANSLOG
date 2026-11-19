package com.translog.comum.infrastructure;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Habilita as rotinas agendadas simples (ex.: recálculo diário de situações). */
@Configuration
@EnableScheduling
public class ConfiguracaoAgendamento {
}
