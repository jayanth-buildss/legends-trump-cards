package com.legendstrumpcards.game.application;

import java.security.SecureRandom;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.legendstrumpcards.game.domain.Deck;
import com.legendstrumpcards.game.domain.Game;
import com.legendstrumpcards.game.domain.GameCard;
import com.legendstrumpcards.game.domain.GamePlayer;
import com.legendstrumpcards.game.dto.CreateGameRequest;
import com.legendstrumpcards.game.dto.GameStateDto;
import com.legendstrumpcards.game.infrastructure.DeckCardRepository;
import com.legendstrumpcards.game.infrastructure.DeckRepository;
import com.legendstrumpcards.game.infrastructure.GameCardRepository;
import com.legendstrumpcards.game.infrastructure.GamePlayerRepository;
import com.legendstrumpcards.game.infrastructure.GameRepository;
import com.legendstrumpcards.legend.Legend;
import com.legendstrumpcards.legend.LegendRepository;

@Service
public class GameCreationService {
	private final GameRepository gameRepository;
	private final GamePlayerRepository playerRepository;
	private final GameCardRepository cardRepository;
	private final DeckRepository deckRepository;
	private final DeckCardRepository deckCardRepository;
	private final LegendRepository legendRepository;
	private final GameQueryService queryService;
	private final DeckEligibilityService eligibilityService;

	public GameCreationService(GameRepository gameRepository,GamePlayerRepository playerRepository,
			GameCardRepository cardRepository,DeckRepository deckRepository,DeckCardRepository deckCardRepository,
			LegendRepository legendRepository,GameQueryService queryService,
			DeckEligibilityService eligibilityService){
		this.gameRepository=gameRepository;this.playerRepository=playerRepository;this.cardRepository=cardRepository;
		this.deckRepository=deckRepository;this.deckCardRepository=deckCardRepository;this.legendRepository=legendRepository;this.queryService=queryService;
		this.eligibilityService=eligibilityService;
	}

	@Transactional
	public GameStateDto createComputerGame(CreateGameRequest request){
		if(request.cardsEach()!=5&&request.cardsEach()!=10&&request.cardsEach()!=15&&request.cardsEach()!=25&&request.cardsEach()!=50)
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"cardsEach must be 5, 10, 15, 25, or 50");
		String difficulty=normalize(request.difficulty());
		if(!List.of("EASY","MEDIUM","HARD").contains(difficulty))
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"difficulty must be EASY, MEDIUM, or HARD");
		Deck deck=deckRepository.findByCodeAndActiveTrue(request.deck())
				.orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Deck not found: "+request.deck()));
		eligibilityService.validateAvailableCards(deck.getCode(), deck.getId(), request.cardsEach());
		List<Long> ids=new java.util.ArrayList<>(eligibilityService.eligibleLegendIds(deck.getId()));
		int required=request.cardsEach()*2;
		long seed=new SecureRandom().nextLong();
		Collections.shuffle(ids,new Random(seed));
		List<Long> selected=ids.subList(0,required);
		UUID gameId=UUID.randomUUID();
		Game game=new Game(gameId,"COMPUTER",difficulty,request.cardsEach(),deck,seed);
		gameRepository.save(game);
		UUID humanId=UUID.randomUUID(),computerId=UUID.randomUUID();
		GamePlayer human=new GamePlayer(humanId,game,displayName(request.displayName()),"HUMAN",1,request.cardsEach());
		GamePlayer computer=new GamePlayer(computerId,game,"Computer","COMPUTER",2,request.cardsEach());
		playerRepository.save(human);playerRepository.save(computer);
		UUID caller=new Random(seed).nextBoolean()?humanId:computerId;
		game.setCurrentTurnPlayer(caller.equals(humanId)?human:computer);
		gameRepository.save(game);
		java.util.Map<Long, Legend> legends = legendRepository.findAllById(selected).stream()
				.collect(java.util.stream.Collectors.toMap(Legend::getId, legend -> legend));
		java.util.List<GameCard> cards = new java.util.ArrayList<>();
		for(int i=0;i<request.cardsEach();i++){
			Legend hl=legends.get(selected.get(i));
			Legend cl=legends.get(selected.get(request.cardsEach()+i));
			cards.add(new GameCard(game,human,hl,i));
			cards.add(new GameCard(game,computer,cl,i));
		}
		cardRepository.saveAll(cards);
		return queryService.getGame(gameId);
	}
	private String normalize(String d){return d==null?"":d.trim().toUpperCase();}
	private String displayName(String d){return d==null||d.isBlank()?"Player":d.trim();}
}
