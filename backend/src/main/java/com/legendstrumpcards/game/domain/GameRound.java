package com.legendstrumpcards.game.domain;

import java.math.BigDecimal;
import java.time.Instant;
import jakarta.persistence.*;

@Entity @Table(name="game_rounds",uniqueConstraints={@UniqueConstraint(columnNames={"game_id","round_number"}),@UniqueConstraint(columnNames={"game_id","idempotency_key"})})
public class GameRound {
	@Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
	@ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="game_id") private Game game;
	@Column(name="round_number",nullable=false) private int roundNumber;
	@ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="caller_player_id") private GamePlayer callerPlayer;
	@Column(name="picked_stat",nullable=false,length=30) private String pickedStat;
	@ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="player_card_id") private GameCard playerCard;
	@ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="opponent_card_id") private GameCard opponentCard;
	@Column(name="player_value",precision=12,scale=2) private BigDecimal playerValue;
	@Column(name="opponent_value",precision=12,scale=2) private BigDecimal opponentValue;
	@ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="winner_player_id") private GamePlayer winnerPlayer;
	@Column(nullable=false) private boolean tie;
	@Column(name="cards_transferred",nullable=false) private int cardsTransferred;
	@Column(name="idempotency_key",length=128) private String idempotencyKey;
	@Column(name="created_at",nullable=false,updatable=false) private Instant createdAt=Instant.now();
	protected GameRound(){}
	public GameRound(Game game,int roundNumber,GamePlayer caller,String pickedStat,GameCard playerCard,GameCard opponentCard,BigDecimal playerValue,BigDecimal opponentValue,GamePlayer winner,boolean tie,int transferred,String key){
		this.game=game;this.roundNumber=roundNumber;this.callerPlayer=caller;this.pickedStat=pickedStat;this.playerCard=playerCard;this.opponentCard=opponentCard;this.playerValue=playerValue;this.opponentValue=opponentValue;this.winnerPlayer=winner;this.tie=tie;this.cardsTransferred=transferred;this.idempotencyKey=key;
	}
	public Long getId(){return id;} public Game getGame(){return game;} public int getRoundNumber(){return roundNumber;} public GamePlayer getCallerPlayer(){return callerPlayer;}
	public String getPickedStat(){return pickedStat;} public GameCard getPlayerCard(){return playerCard;} public GameCard getOpponentCard(){return opponentCard;}
	public BigDecimal getPlayerValue(){return playerValue;} public BigDecimal getOpponentValue(){return opponentValue;} public GamePlayer getWinnerPlayer(){return winnerPlayer;}
	public boolean isTie(){return tie;} public int getCardsTransferred(){return cardsTransferred;} public String getIdempotencyKey(){return idempotencyKey;}
}
