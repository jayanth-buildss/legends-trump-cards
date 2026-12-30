package com.legendstrumpcards.game.application;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.legendstrumpcards.game.domain.ComputerOpponent;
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
import com.legendstrumpcards.legend.LegendRepository;

@Service
public class RoundResolutionService {
	private final GameRepository gameRepository;
	private final GamePlayerRepository playerRepository;
	private final GameCardRepository cardRepository;
	private final GameRoundRepository roundRepository;
	private final DeckEligibilityService eligibilityService;
	private final LegendRepository legendRepository;
	private final GameQueryService queryService;
	private final CardMapper cardMapper;

	public RoundResolutionService(GameRepository gameRepository, GamePlayerRepository playerRepository,
			GameCardRepository cardRepository, GameRoundRepository roundRepository,
			DeckEligibilityService eligibilityService, LegendRepository legendRepository,
			GameQueryService queryService, CardMapper cardMapper) {
		this.gameRepository = gameRepository;
		this.playerRepository = playerRepository;
		this.cardRepository = cardRepository;
		this.roundRepository = roundRepository;
		this.eligibilityService = eligibilityService;
		this.legendRepository = legendRepository;
		this.queryService = queryService;
		this.cardMapper = cardMapper;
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
		CardDto callerDto = cardMapper.map(callerCard);
		CardDto opponentDto = cardMapper.map(opponentCard);
		OdiStat stat = callerIsHuman
				? parse(requestedStat)
				: ComputerOpponent.select(game.getDifficulty(), callerDto, buildReferencePool(game, callerDto), game.getGameSeed() ^ roundNumber);
		BigDecimal callerValue = ComputerOpponent.valueOf(stat, callerDto);
		BigDecimal opponentValue = ComputerOpponent.valueOf(stat, opponentDto);
		StatComparator.Result comparison = stat == OdiStat.HIGHEST_SCORE
				? StatComparator.compareHighestScore(
						callerValue, Boolean.TRUE.equals(callerDto.highestScoreNotOut()),
						opponentValue, Boolean.TRUE.equals(opponentDto.highestScoreNotOut()))
				: StatComparator.compare(stat, callerValue, opponentValue);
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
	private OdiStat parse(String s) {
		OdiStat st = OdiStat.FROM_REQUEST.get(s);
		if (st == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown stat: " + s);
		return st;
	}

	/**
	 * Builds a fair reference pool of deck cards excluding the AI's own current card.
	 * On HARD, also excludes cards already seen in resolved rounds so AI adapts without peeking.
	 */
	private List<CardDto> buildReferencePool(Game game, CardDto callerCard) {
		List<Long> deckIds = eligibilityService.eligibleLegendIds(game.getDeck().getId());
		Set<Long> excluded = new HashSet<>();
		excluded.add(callerCard.legendId());
		if ("HARD".equalsIgnoreCase(game.getDifficulty())) {
			for (GameRound r : roundRepository.findRoundsNewestFirst(game.getId())) {
				excluded.add(r.getPlayerCard().getLegend().getId());
				excluded.add(r.getOpponentCard().getLegend().getId());
			}
		}
		List<Long> candidateIds = deckIds.stream().filter(id -> !excluded.contains(id)).toList();
		if (candidateIds.isEmpty()) return List.of();
		return legendRepository.findAllById(candidateIds).stream()
				.filter(l -> l.getStats() != null)
				.map(l -> {
					var s = l.getStats();
					return new CardDto(
							l.getId(), l.getName(), l.getCountry(), l.getRole(),
							l.getRarity().name(), l.getEra().getValue(),
							s.getMatches(), s.getRuns(), s.getBattingAverage(), s.getStrikeRate(),
							s.getHundreds(), s.getHighestScore(), s.isHighestScoreNotOut(),
							s.getWickets(), s.getBowlingAverage(), s.getEconomy(), s.getCatches(),
							s.getBattingRating(), s.getBowlingRating(), s.getFieldingRating(),
							s.getExperienceRating(), s.getOverallRating());
				})
				.toList();
	}
}
