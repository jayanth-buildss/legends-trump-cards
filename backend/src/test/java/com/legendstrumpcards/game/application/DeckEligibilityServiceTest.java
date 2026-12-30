package com.legendstrumpcards.game.application;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.legendstrumpcards.game.infrastructure.DeckCardRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DeckEligibilityServiceTest {

	@Test
	void defaultProductionEligibilityUsesVerifiedCardsOnly() {
		DeckCardRepository repository = mock(DeckCardRepository.class);
		when(repository.findVerifiedCardIds(1L)).thenReturn(List.of(1L, 2L, 3L, 4L, 5L, 6L));
		DeckEligibilityService eligibility = new DeckEligibilityService(repository, false);

		assertEquals(6, eligibility.eligibleLegendIds(1L).size());
		ResponseStatusException error = assertThrows(
				ResponseStatusException.class,
				() -> eligibility.validateAvailableCards("LEGEND_CORE", 1L, 5));
		assertTrue(error.getReason().contains("10"));
	}

	@Test
	void devEligibilityIncludesCompletePendingAuditCards() {
		DeckCardRepository repository = mock(DeckCardRepository.class);
		when(repository.findCompleteCardIds(1L)).thenReturn(java.util.stream.LongStream.rangeClosed(1, 60).boxed().toList());
		DeckEligibilityService eligibility = new DeckEligibilityService(repository, true);

		assertEquals(60, eligibility.eligibleLegendIds(1L).size());
		eligibility.validateAvailableCards("LEGEND_CORE", 1L, 5);
		assertEquals(true, eligibility.includeUnverified());
	}

	@Test
	void fiftyCardsRequiresAll2026DeckAndAllDeckNeeds120Cards() {
		DeckCardRepository repository = mock(DeckCardRepository.class);
		DeckEligibilityService eligibility = new DeckEligibilityService(repository, false);

		ResponseStatusException wrongDeck = assertThrows(
				ResponseStatusException.class,
				() -> eligibility.validateAvailableCards("LEGEND_CORE", 1L, 50));
		assertTrue(wrongDeck.getReason().contains("ALL_2026_ODI"));

		DeckEligibilityService allDeckEligibility = new DeckEligibilityService(repository, false);
		when(repository.findVerifiedCardIds(2L)).thenReturn(java.util.stream.LongStream.rangeClosed(1, 99).boxed().toList());
		ResponseStatusException shortAllDeck = assertThrows(
				ResponseStatusException.class,
				() -> allDeckEligibility.validateAvailableCards("ALL_2026_ODI", 2L, 50));
		assertTrue(shortAllDeck.getReason().contains("99"));

		when(repository.findVerifiedCardIds(2L)).thenReturn(java.util.stream.LongStream.rangeClosed(1, 120).boxed().toList());
		eligibility.validateAvailableCards("ALL_2026_ODI", 2L, 50);
	}
}
