package com.legendstrumpcards.game.infrastructure;

import java.util.List;
import java.util.UUID;

public interface GameRepository {
	Long findActiveDeckId(String deckCode);
	List<Long> findEligibleLegendIds(Long deckId);
	void insertGame(UUID gameId, String difficulty, int cardsEach, Long deckId, long seed);
	void insertFriendGame(UUID gameId, String difficulty, int cardsEach, Long deckId, long seed);
	void insertPlayer(UUID playerId, UUID gameId, String displayName, String playerType, int seat, int cardCount);
	void setCurrentTurn(UUID gameId, UUID callerId);
	GameRow findById(UUID gameId);
	GameRow lockById(UUID gameId);
	UUID findPlayerId(UUID gameId, String playerType);
	void updateTurn(UUID gameId, UUID callerId);
	void complete(UUID gameId, UUID winnerId);
	void incrementRoundCount(UUID gameId);
	void updateTiePot(UUID gameId, int count);
	void updatePlayerCardCount(UUID playerId, int count);
}
