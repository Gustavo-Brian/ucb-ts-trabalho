package br.ucb.teste.software.gerenciadorfuncionarios;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(exclude = org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration.class)
public class GerenciadorfuncionariosApplication {

	public static void main(String[] args) {
		SpringApplication.run(GerenciadorfuncionariosApplication.class, args);
	}

}
