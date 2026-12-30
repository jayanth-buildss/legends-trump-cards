package com.legendstrumpcards.game.application;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.legendstrumpcards.game.domain.Game;
import com.legendstrumpcards.game.domain.GamePlayer;
import com.legendstrumpcards.game.domain.GameRound;
import com.legendstrumpcards.game.dto.CardDto;
import com.legendstrumpcards.game.dto.GameStateDto;
import com.legendstrumpcards.game.dto.RoundDto;
import com.legendstrumpcards.game.infrastructure.CardMapper;
import com.legendstrumpcards.game.infrastructure.GameCardRepository;
import com.legendstrumpcards.game.infrastructure.GamePlayerRepository;
import com.legendstrumpcards.game.infrastructure.GameRepository;
import com.legendstrumpcards.game.infrastructure.GameRoundRepository;

@Service
public class GameQueryService {
	private final GameRepository gameRepository;
	private final GameCardRepository cardRepository;
	private final GameRoundRepository roundRepository;
	private final GamePlayerRepository playerRepository;
	private final CardMapper cardMapper;

	public GameQueryService(GameRepository gameRepository,GameCardRepository cardRepository,
			GameRoundRepository roundRepository,GamePlayerRepository playerRepository,CardMapper cardMapper){
		this.gameRepository=gameRepository;this.cardRepository=cardRepository;this.roundRepository=roundRepository;
		this.playerRepository=playerRepository;this.cardMapper=cardMapper;
	}

	@Transactional(readOnly=true)
	public GameStateDto getGame(UUID gameId){
		GamePlayer human=playerRepository.findByGameIdAndPlayerType(gameId,"HUMAN")
				.orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Human player not found"));
		return getGameForPlayer(gameId,human.getId());
	}

	@Transactional(readOnly=true)
	public GameStateDto getGameForPlayer(UUID gameId,UUID viewerPlayerId){
		Game game=gameRepository.findById(gameId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Game not found"));
		GamePlayer human=playerRepository.findByGameIdAndPlayerType(gameId,"HUMAN")
				.orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Human player not found"));
		GamePlayer viewer=playerRepository.findById(viewerPlayerId)
				.orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Player not found"));
		GamePlayer opponent=findOpponent(game,viewer,human);
		CardDto viewerTop=cardRepository.findTopCard(gameId,viewer.getId()).map(cardMapper::map).orElse(null);
		RoundDto last=roundRepository.findLast(gameId).map(r->mapRound(r,human)).orElse(null);
		UUID callerId=game.getCurrentTurnPlayer()==null?null:game.getCurrentTurnPlayer().getId();
		UUID winnerId=game.getWinnerPlayer()==null?null:game.getWinnerPlayer().getId();
		boolean callerIsViewer=callerId!=null&&callerId.equals(viewer.getId());
		Boolean winnerIsViewer=winnerId==null?null:winnerId.equals(viewer.getId());
		return new GameStateDto(game.getId(),game.getStatus(),game.getCardsEach(),game.getDifficulty(),
				(int)cardRepository.countByGameIdAndPlayerIdAndInTiePotFalse(gameId,viewer.getId()),
				(int)cardRepository.countByGameIdAndPlayerIdAndInTiePotFalse(gameId,opponent.getId()),
				game.getTiePotCardCount(),callerId,winnerId,callerIsViewer,winnerIsViewer,viewerTop,last);
	}

	private GamePlayer findOpponent(Game game,GamePlayer viewer,GamePlayer human){
		if(viewer.getId().equals(human.getId())){
			return playerRepository.findByGameIdAndPlayerType(game.getId(),"COMPUTER")
					.or(()->playerRepository.findByGameIdAndPlayerType(game.getId(),"GUEST"))
					.orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Opponent not found"));
		}
		return human;
	}

	public RoundDto mapRound(GameRound r,GamePlayer human){
		boolean callerIsHuman=r.getCallerPlayer().getId().equals(human.getId());
		CardDto humanCard=cardMapper.map(callerIsHuman?r.getPlayerCard():r.getOpponentCard());
		CardDto opponentCard=cardMapper.map(callerIsHuman?r.getOpponentCard():r.getPlayerCard());
		UUID winnerId=r.getWinnerPlayer()==null?null:r.getWinnerPlayer().getId();
		Boolean winnerIsHuman=winnerId==null?null:winnerId.equals(human.getId());
		return new RoundDto(r.getRoundNumber(),r.getPickedStat(),
				callerIsHuman?r.getPlayerValue():r.getOpponentValue(),
				callerIsHuman?r.getOpponentValue():r.getPlayerValue(),
				humanCard,opponentCard,callerIsHuman,winnerId,winnerIsHuman,
				r.isTie(),r.getCardsTransferred());
	}
}
