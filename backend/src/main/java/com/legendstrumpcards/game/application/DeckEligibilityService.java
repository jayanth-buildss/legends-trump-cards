package com.legendstrumpcards.game.application;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.legendstrumpcards.game.infrastructure.DeckCardRepository;

@Service
public class DeckEligibilityService {

	private final DeckCardRepository deckCardRepository;
	private final boolean includeUnverified;

	public DeckEligibilityService(
			DeckCardRepository deckCardRepository,
			@Value("${app.catalog.include-unverified:false}") boolean includeUnverified) {
		this.deckCardRepository = deckCardRepository;
		this.includeUnverified = includeUnverified;
	}

	public List<Long> eligibleLegendIds(Long deckId) {
		return includeUnverified
				? deckCardRepository.findCompleteCardIds(deckId)
				: deckCardRepository.findVerifiedCardIds(deckId);
	}

	public void validateDeckSize(String deckCode, int cardsEach) {
		if (!List.of(5, 10, 15, 25, 50).contains(cardsEach)) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"cardsEach must be 5, 10, 15, 25, or 50");
		}
		if (cardsEach == 50 && !"ALL_2026_ODI".equalsIgnoreCase(deckCode)) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"50 cards each requires the ALL_2026_ODI deck");
		}
	}

	public void validateAvailableCards(String deckCode, Long deckId, int cardsEach) {
		validateDeckSize(deckCode, cardsEach);
		int availableCards = eligibleLegendIds(deckId).size();
		int requiredCards = cardsEach * 2;
		if (availableCards < requiredCards) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"Deck " + deckCode + " has " + availableCards
							+ " eligible cards; " + requiredCards + " are required");
		}
	}

	public boolean includeUnverified() {
		return includeUnverified;
	}
}
