package com.legendstrumpcards.game.domain;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.*;

@Entity @Table(name="games")
public class Game {
	@Id private UUID id;
	@Column(name="opponent_type",nullable=false,length=20) private String opponentType;
	@Column(length=20) private String difficulty;
	@Column(name="cards_each",nullable=false) private int cardsEach;
	@ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="deck_id") private Deck deck;
	@Column(name="game_seed",nullable=false) private long gameSeed;
	@Column(nullable=false,length=20) private String status="PLAYING";
	@ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="current_turn_player_id") private GamePlayer currentTurnPlayer;
	@Column(name="tie_pot_card_count",nullable=false) private int tiePotCardCount;
	@Column(name="round_limit") private Integer roundLimit;
	@Column(name="round_count",nullable=false) private int roundCount;
	@ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="winner_player_id") private GamePlayer winnerPlayer;
	@Column(name="created_at",nullable=false,updatable=false) private Instant createdAt=Instant.now();
	@Column(name="updated_at",nullable=false) private Instant updatedAt=Instant.now();
	@Version private long version;

	protected Game() {}
	public Game(UUID id,String opponentType,String difficulty,int cardsEach,Deck deck,long gameSeed){
		this.id=id;this.opponentType=opponentType;this.difficulty=difficulty;this.cardsEach=cardsEach;this.deck=deck;this.gameSeed=gameSeed;
	}
	public UUID getId(){return id;} public String getOpponentType(){return opponentType;} public String getDifficulty(){return difficulty;}
	public int getCardsEach(){return cardsEach;} public Deck getDeck(){return deck;} public long getGameSeed(){return gameSeed;}
	public String getStatus(){return status;} public GamePlayer getCurrentTurnPlayer(){return currentTurnPlayer;}
	public int getTiePotCardCount(){return tiePotCardCount;} public int getRoundCount(){return roundCount;}
	public GamePlayer getWinnerPlayer(){return winnerPlayer;} public long getVersion(){return version;}
	public void setCurrentTurnPlayer(GamePlayer p){this.currentTurnPlayer=p;this.updatedAt=Instant.now();}
	public void setTiePotCardCount(int c){this.tiePotCardCount=c;this.updatedAt=Instant.now();}
	public void setRoundCount(int c){this.roundCount=c;this.updatedAt=Instant.now();}
	public void incrementRoundCount(){roundCount++;updatedAt=Instant.now();}
	public void complete(GamePlayer winner){status="COMPLETED";winnerPlayer=winner;updatedAt=Instant.now();}
	public void abandon(){status="ABANDONED";winnerPlayer=null;updatedAt=Instant.now();}
}
