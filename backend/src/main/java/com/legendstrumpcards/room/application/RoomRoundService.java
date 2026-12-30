package com.legendstrumpcards.room.application;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.legendstrumpcards.game.application.GameQueryService;
import com.legendstrumpcards.game.domain.Game;
import com.legendstrumpcards.game.domain.GameCard;
import com.legendstrumpcards.game.domain.GamePlayer;
import com.legendstrumpcards.game.domain.GameRound;
import com.legendstrumpcards.game.domain.GameRules;
import com.legendstrumpcards.game.domain.OdiStat;
import com.legendstrumpcards.game.domain.StatComparator;
import com.legendstrumpcards.game.dto.CardDto;
import com.legendstrumpcards.game.dto.RoundPickResponseDto;
import com.legendstrumpcards.game.infrastructure.CardMapper;
import com.legendstrumpcards.game.infrastructure.GameCardRepository;
import com.legendstrumpcards.game.infrastructure.GamePlayerRepository;
import com.legendstrumpcards.game.infrastructure.GameRepository;
import com.legendstrumpcards.game.infrastructure.GameRoundRepository;

@Service
public class RoomRoundService {
	private final GameRepository gameRepository;
	private final GamePlayerRepository playerRepository;
	private final GameCardRepository cardRepository;
	private final GameRoundRepository roundRepository;
	private final GameQueryService gameQueryService;
	private final CardMapper cardMapper;

	public RoomRoundService(GameRepository gameRepository,GamePlayerRepository playerRepository,
			GameCardRepository cardRepository,GameRoundRepository roundRepository,
			GameQueryService gameQueryService,CardMapper cardMapper){
		this.gameRepository=gameRepository;this.playerRepository=playerRepository;this.cardRepository=cardRepository;
		this.roundRepository=roundRepository;this.gameQueryService=gameQueryService;this.cardMapper=cardMapper;
	}

	@Transactional
	public RoundPickResponseDto pick(UUID gameId,int roundNumber,UUID callerId,String idempotencyKey,String requestedStat){
		if(idempotencyKey==null||idempotencyKey.isBlank())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Idempotency-Key is required");
		if(!idempotencyKey.matches("[A-Za-z0-9._~-]{1,128}"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid Idempotency-Key");
		Game game=gameRepository.findByIdForUpdate(gameId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Game not found"));
		GameRound existing=roundRepository.findByGameIdAndIdempotencyKey(gameId,idempotencyKey)
				.or(()->roundRepository.findByGameIdAndRoundNumber(gameId,roundNumber)).orElse(null);
		if(existing!=null)return new RoundPickResponseDto(gameQueryService.getGameForPlayer(gameId,callerId),gameQueryService.mapRound(existing,playerRepository.findByGameIdAndPlayerType(gameId,"HUMAN").orElseThrow()));
		if(!"PLAYING".equals(game.getStatus()))throw new ResponseStatusException(HttpStatus.CONFLICT,"Game is already completed");
		if(roundNumber!=game.getRoundCount()+1)throw new ResponseStatusException(HttpStatus.CONFLICT,"Expected round "+(game.getRoundCount()+1)+", received "+roundNumber);
		if(!callerId.equals(game.getCurrentTurnPlayer().getId()))throw new ResponseStatusException(HttpStatus.CONFLICT,"It is not your turn");
		GamePlayer human=playerRepository.findByGameIdAndPlayerType(gameId,"HUMAN").orElseThrow();
		GamePlayer opponent=playerRepository.findByGameIdAndPlayerType(gameId,"GUEST").orElseThrow();
		GameCard callerCard=cardRepository.findTopCard(gameId,callerId).orElse(null);
		GameCard opponentCard=cardRepository.findTopCard(gameId,callerId.equals(human.getId())?opponent.getId():human.getId()).orElse(null);
		if(callerCard==null||opponentCard==null)throw new ResponseStatusException(HttpStatus.CONFLICT,"No active top cards remain");
		OdiStat stat=OdiStat.FROM_REQUEST.get(requestedStat);if(stat==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unknown stat: "+requestedStat);
		CardDto callerDto=cardMapper.map(callerCard),opponentDto=cardMapper.map(opponentCard);
		BigDecimal callerValue=value(stat,callerDto),opponentValue=value(stat,opponentDto);
		if(callerValue==null||opponentValue==null)throw new ResponseStatusException(HttpStatus.CONFLICT,"Selected stat is unavailable");
		StatComparator.Result comparison=StatComparator.compare(stat,callerValue,opponentValue);
		GamePlayer winner=comparison==StatComparator.Result.TIE?null:
				comparison==StatComparator.Result.LEFT?playerRepository.findById(callerId).orElseThrow():
				(callerId.equals(human.getId())?opponent:human);
		int transferred=resolve(game,callerCard,opponentCard,winner);
		GameRound round=new GameRound(game,roundNumber,playerRepository.findById(callerId).orElseThrow(),stat.name(),callerCard,opponentCard,callerValue,opponentValue,winner,comparison==StatComparator.Result.TIE,transferred,idempotencyKey);
		roundRepository.save(round);game.incrementRoundCount();if(winner!=null)game.setCurrentTurnPlayer(winner);gameRepository.save(game);
		long hc=cardRepository.countByGameIdAndPlayerIdAndInTiePotFalse(gameId,human.getId()),oc=cardRepository.countByGameIdAndPlayerIdAndInTiePotFalse(gameId,opponent.getId());
		human.setCardCount((int)hc);opponent.setCardCount((int)oc);playerRepository.save(human);playerRepository.save(opponent);
		UUID finalWinner=GameRules.winnerWhenOpponentHasNoCards(human.getId(),opponent.getId(),(int)hc,(int)oc);
		if(finalWinner!=null)game.complete(playerRepository.findById(finalWinner).orElse(null));
		gameRepository.save(game);
		return new RoundPickResponseDto(gameQueryService.getGameForPlayer(gameId,callerId),gameQueryService.mapRound(round,human));
	}
	private int resolve(Game game,GameCard callerCard,GameCard opponentCard,GamePlayer winner){
		if(winner==null){callerCard.moveToTiePot();opponentCard.moveToTiePot();cardRepository.save(callerCard);cardRepository.save(opponentCard);game.setTiePotCardCount(GameRules.tiePotCardCountAfterTie(game.getTiePotCardCount()));return 2;}
		int position=cardRepository.findMaxPosition(game.getId(),winner.getId())+1;
		List<GameCard> ids=new ArrayList<>();ids.add(callerCard);ids.add(opponentCard);ids.addAll(cardRepository.findTiePotCards(game.getId()));
		for(GameCard c:ids){c.transferTo(winner,position++);cardRepository.save(c);}game.setTiePotCardCount(0);return ids.size();
	}
	private BigDecimal value(OdiStat s,CardDto c){return switch(s){case MATCHES->c.matches()==null?null:BigDecimal.valueOf(c.matches());case RUNS->c.runs()==null?null:BigDecimal.valueOf(c.runs());case BATTING_AVERAGE->c.battingAverage();case STRIKE_RATE->c.strikeRate();case HUNDREDS->c.hundreds()==null?null:BigDecimal.valueOf(c.hundreds());case HIGHEST_SCORE->c.highestScore()==null?null:BigDecimal.valueOf(c.highestScore());case WICKETS->c.wickets()==null?null:BigDecimal.valueOf(c.wickets());case BOWLING_AVERAGE->c.bowlingAverage();case ECONOMY->c.economy();case CATCHES->c.catches()==null?null:BigDecimal.valueOf(c.catches());};}
}
