package com.legendstrumpcards.seed.application;

import java.io.IOException;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class SeedImportRunner implements CommandLineRunner {
	private final SeedImportService service;
	private final String flag;

	public SeedImportRunner(SeedImportService service,
			@Value("${app.seed.enabled:false}") String flag) {
		this.service = service;
		this.flag = flag;
	}

	@Override
	public void run(String... args) throws IOException {
		org.slf4j.LoggerFactory.getLogger(SeedImportRunner.class)
				.info("Seed import startup enabled={}", flag);
		service.importAll();
	}
}
