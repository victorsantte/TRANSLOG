package com.translog;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

@SpringBootApplication
@EnableJpaRepositories(basePackages = {
		"com.translog.comercial.infrastructure",
		"com.translog.comum.infrastructure",
		"com.translog.financeiro.infrastructure",
		"com.translog.frota.infrastructure",
		"com.translog.iam.infrastructure",
		"com.translog.motoristas.infrastructure",
		"com.translog.notificacoes.infrastructure",
		"com.translog.rastreabilidade.infrastructure",
		"com.translog.viagens.infrastructure",
		"com.translog.wms.infrastructure" })
@EnableMongoRepositories(basePackages = "com.translog.rastreabilidade.infrastructure.mongo")
public class TranslogBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(TranslogBackendApplication.class, args);
	}

}
