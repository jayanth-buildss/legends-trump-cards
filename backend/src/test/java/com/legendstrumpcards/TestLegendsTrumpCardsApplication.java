package com.legendstrumpcards;

import org.springframework.boot.SpringApplication;

public class TestLegendsTrumpCardsApplication {

	public static void main(String[] args) {
		SpringApplication.from(LegendsTrumpCardsApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
