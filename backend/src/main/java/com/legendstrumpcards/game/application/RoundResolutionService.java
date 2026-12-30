package com.legendstrumpcards.game.application;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.legendstrumpcards.game.domain.Game;
import com.legendstrumpcards.game.domain.GameCard;
import com.legendstrumpcards.game.domain.GamePlayer;
import com.legendstrumpcards.game.domain.GameRound;
import com.legendstrumpcards.game.domain.OdiStat;
import com.legendstrumpcards.game.domain.StatComparator;
import com.legendstrumpcards.game.dto.CardDto;
import com.legendstrumpcards.game.dto.RoundDto;
import com.legendstrumpcards.game.dto.RoundPickResponseDto;
import com.legendstrumpcards.game.infrastructure.CardMapper;
import com.legendstrumpcards.game.infrastructure.GameCardRepository;
import com.legendstrumpcards.game.infrastructure.GamePlayerRepository;
import com.legendstrumpcards.game.infrastructure.GameRepository;
import com.legendstrumpcards.game.infrastructure.GameRoundRepository;

@Service
public class RoundResolutionService {
	private final GameRepository gameRepository;
	private final GamePlayerRepository playerRepository;
	private final GameCardRepository cardRepository;
	private final GameRoundRepository roundRepository;
	private final GameQueryService queryService;
	private final CardMapper cardMapper;

	public RoundResolutionService(GameRepository gameRepository,GamePlayerRepository playerRepository,
			GameCardRepository cardRepository,GameRoundRepository roundRepository,
			GameQueryService queryService,CardMapper cardMapper){
		this.gameRepository=gameRepository;this.playerRepository=playerRepository;this.cardRepository=cardRepository;
		this.roundRepository=roundRepository;this.queryService=queryService;this.cardMapper=cardMapper;
	}

	@Transactional
	public RoundPickResponseDto pick(UUID gameId,int roundNumber,String idempotencyKey,String requestedStat){
		return resolveRound(gameId, roundNumber, idempotencyKey, requestedStat, false);
	}

	@Transactional
	public RoundPickResponseDto computerTurn(UUID gameId,int roundNumber,String idempotencyKey){
		return resolveRound(gameId, roundNumber, idempotencyKey, null, true);
	}

	private RoundPickResponseDto resolveRound(UUID gameId,int roundNumber,String idempotencyKey,String requestedStat,boolean isComputerTurnRequest){
		Game game=gameRepository.findByIdForUpdate(gameId)
				.orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Game not found"));
		var existingByKey=idempotencyKey==null?null:roundRepository.findByGameIdAndIdempotencyKey(gameId,idempotencyKey).orElse(null);
		if(existingByKey!=null) return response(gameId,existingByKey);
		var existingByNumber=roundRepository.findByGameIdAndRoundNumber(gameId,roundNumber).orElse(null);
		if(existingByNumber!=null) return response(gameId,existingByNumber);
		if(!"PLAYING".equals(game.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT,"Game is already completed");
		if(roundNumber!=game.getRoundCount()+1) throw new ResponseStatusException(HttpStatus.CONFLICT,
				"Expected round "+(game.getRoundCount()+1)+", received "+roundNumber);

		GamePlayer human=playerRepository.findByGameIdAndPlayerType(gameId,"HUMAN").orElseThrow();
		GamePlayer opponent=playerRepository.findByGameIdAndPlayerType(gameId,"COMPUTER")
				.or(()->playerRepository.findByGameIdAndPlayerType(gameId,"GUEST")).orElseThrow();
		GamePlayer caller=game.getCurrentTurnPlayer();
		boolean callerIsHuman=caller.getId().equals(human.getId());
		// Enforce turn ownership so a human pick can never be silently swapped for a computer stat.
		if(isComputerTurnRequest && callerIsHuman){
			throw new ResponseStatusException(HttpStatus.CONFLICT,"It is the player's turn to call");
		}
		if(!isComputerTurnRequest && !callerIsHuman){
			throw new ResponseStatusException(HttpStatus.CONFLICT,"It is the opponent's turn to call");
		}
		GameCard callerCard=cardRepository.findTopCard(gameId,caller.getId()).orElse(null);
		GameCard opponentCard=cardRepository.findTopCard(gameId,callerIsHuman?opponent.getId():human.getId()).orElse(null);
		if(callerCard==null||opponentCard==null) throw new ResponseStatusException(HttpStatus.CONFLICT,"No active top cards remain");
		CardDto callerDto=cardMapper.map(callerCard);
		OdiStat stat=callerIsHuman?parse(requestedStat):select(game.getDifficulty(),callerDto,game.getGameSeed(),roundNumber);
		BigDecimal callerValue=value(stat,callerDto);
		BigDecimal opponentValue=value(stat,cardMapper.map(opponentCard));
		StatComparator.Result comparison=StatComparator.compare(stat,callerValue,opponentValue);
		GamePlayer winner=comparison==StatComparator.Result.TIE?null:
				comparison==StatComparator.Result.LEFT?caller:
				(caller.getId().equals(human.getId())?opponent:human);
		int transferred=resolve(game,callerCard,opponentCard,winner);
		GameRound round=new GameRound(game,roundNumber,caller,stat.name(),callerCard,opponentCard,
				callerValue,opponentValue,winner,comparison==StatComparator.Result.TIE,transferred,idempotencyKey);
		roundRepository.save(round);game.incrementRoundCount();
		if(winner!=null) game.setCurrentTurnPlayer(winner);
		gameRepository.save(game);
		long humanCount=cardRepository.countByGameIdAndPlayerIdAndInTiePotFalse(gameId,human.getId());
		long oppCount=cardRepository.countByGameIdAndPlayerIdAndInTiePotFalse(gameId,opponent.getId());
		human.setCardCount((int)humanCount);opponent.setCardCount((int)oppCount);
		playerRepository.save(human);playerRepository.save(opponent);
		UUID finalWinner=com.legendstrumpcards.game.domain.GameRules.winnerWhenOpponentHasNoCards(
				human.getId(),opponent.getId(),(int)humanCount,(int)oppCount);
		if(finalWinner!=null) game.complete(playerRepository.findById(finalWinner).orElse(null));
		gameRepository.save(game);
		return response(gameId,round);
	}

	private RoundPickResponseDto response(UUID gameId,GameRound round){
		GamePlayer human=playerRepository.findByGameIdAndPlayerType(gameId,"HUMAN").orElseThrow();
		RoundDto dto=queryService.mapRound(round,human);
		return new RoundPickResponseDto(queryService.getGame(gameId),dto);
	}
	private int resolve(Game game,GameCard callerCard,GameCard opponentCard,GamePlayer winner){
		if(winner==null){
			callerCard.moveToTiePot();opponentCard.moveToTiePot();cardRepository.save(callerCard);cardRepository.save(opponentCard);
			game.setTiePotCardCount(com.legendstrumpcards.game.domain.GameRules.tiePotCardCountAfterTie(game.getTiePotCardCount()));
			return 2;
		}
		int position=cardRepository.findMaxPosition(game.getId(),winner.getId())+1;
		List<GameCard> ids=new ArrayList<>();ids.add(callerCard);ids.add(opponentCard);ids.addAll(cardRepository.findTiePotCards(game.getId()));
		for(GameCard c:ids){c.transferTo(winner,position++);cardRepository.save(c);}
		game.setTiePotCardCount(0);return ids.size();
	}
	private OdiStat parse(String s){OdiStat st=OdiStat.FROM_REQUEST.get(s);if(st==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unknown stat: "+s);return st;}
	private OdiStat select(String difficulty,CardDto card,long seed,int round){
		List<OdiStat> stats=List.of(OdiStat.MATCHES,OdiStat.RUNS,OdiStat.BATTING_AVERAGE,OdiStat.STRIKE_RATE,OdiStat.HUNDREDS,OdiStat.HIGHEST_SCORE,OdiStat.WICKETS,OdiStat.BOWLING_AVERAGE,OdiStat.ECONOMY,OdiStat.CATCHES);
		List<OdiStat> usable=stats.stream().filter(s->value(s,card)!=null).toList();if(usable.isEmpty())return OdiStat.RUNS;
		Random r=new Random(seed^round);
		if("EASY".equals(difficulty))return usable.get(r.nextInt(usable.size()));
		OdiStat strongest=usable.get(0);Integer rating=rating(strongest,card);
		for(OdiStat s:usable){Integer x=rating(s,card);if(x!=null&&(rating==null||x>rating)){strongest=s;rating=x;}}
		if("MEDIUM".equals(difficulty)&&r.nextInt(100)>=75)return usable.get(r.nextInt(usable.size()));
		return strongest;
	}
	private Integer rating(OdiStat s,CardDto c){return switch(s){case MATCHES,HIGHEST_SCORE,HUNDREDS,RUNS,BATTING_AVERAGE,STRIKE_RATE->c.battingRating();case WICKETS,BOWLING_AVERAGE,ECONOMY->c.bowlingRating();case CATCHES->c.fieldingRating();};}
	private BigDecimal value(OdiStat s,CardDto c){return switch(s){case MATCHES->c.matches()==null?null:BigDecimal.valueOf(c.matches());case RUNS->c.runs()==null?null:BigDecimal.valueOf(c.runs());case BATTING_AVERAGE->c.battingAverage();case STRIKE_RATE->c.strikeRate();case HUNDREDS->c.hundreds()==null?null:BigDecimal.valueOf(c.hundreds());case HIGHEST_SCORE->c.highestScore()==null?null:BigDecimal.valueOf(c.highestScore());case WICKETS->c.wickets()==null?null:BigDecimal.valueOf(c.wickets());case BOWLING_AVERAGE->c.bowlingAverage();case ECONOMY->c.economy();case CATCHES->c.catches()==null?null:BigDecimal.valueOf(c.catches());};}
}
