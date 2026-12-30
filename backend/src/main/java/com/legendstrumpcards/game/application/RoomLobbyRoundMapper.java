package com.legendstrumpcards.game.application;

import com.legendstrumpcards.game.domain.GamePlayer;
import com.legendstrumpcards.game.domain.GameRound;
import com.legendstrumpcards.game.dto.CardDto;
import com.legendstrumpcards.game.dto.RoundDto;
import com.legendstrumpcards.game.infrastructure.CardMapper;

public final class RoomLobbyRoundMapper {
	private RoomLobbyRoundMapper(){}
	public static RoundDto map(GameRound r,GamePlayer human,CardMapper mapper){
		boolean callerIsHuman=r.getCallerPlayer().getId().equals(human.getId());
		CardDto humanCard=mapper.map(callerIsHuman?r.getPlayerCard():r.getOpponentCard());
		CardDto opponentCard=mapper.map(callerIsHuman?r.getOpponentCard():r.getPlayerCard());
		var winnerId=r.getWinnerPlayer()==null?null:r.getWinnerPlayer().getId();
		Boolean winnerIsHuman=winnerId==null?null:winnerId.equals(human.getId());
		return new RoundDto(r.getRoundNumber(),r.getPickedStat(),callerIsHuman?r.getPlayerValue():r.getOpponentValue(),
				callerIsHuman?r.getOpponentValue():r.getPlayerValue(),humanCard,opponentCard,
				callerIsHuman,winnerId,winnerIsHuman,r.isTie(),r.getCardsTransferred());
	}
}
