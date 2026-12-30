package com.legendstrumpcards.game.domain;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.*;

@Entity @Table(name="game_players",uniqueConstraints=@UniqueConstraint(columnNames={"game_id","seat_number"}))
public class GamePlayer {
	@Id private UUID id;
	@ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="game_id") private Game game;
	@Column(name="display_name",nullable=false,length=80) private String displayName;
	@Column(name="player_type",nullable=false,length=20) private String playerType;
	@Column(name="seat_number",nullable=false) private short seatNumber;
	@Column(name="card_count",nullable=false) private int cardCount;
	@Column(name="guest_token_hash",length=128) private String guestTokenHash;
	@Column(name="created_at",nullable=false,updatable=false) private Instant createdAt=Instant.now();
	protected GamePlayer(){}
	public GamePlayer(UUID id,Game game,String displayName,String playerType,int seatNumber,int cardCount){
		this.id=id;this.game=game;this.displayName=displayName;this.playerType=playerType;this.seatNumber=(short)seatNumber;this.cardCount=cardCount;
	}
	public UUID getId(){return id;} public Game getGame(){return game;} public String getDisplayName(){return displayName;}
	public String getPlayerType(){return playerType;} public short getSeatNumber(){return seatNumber;} public int getCardCount(){return cardCount;}
	public void setCardCount(int c){cardCount=c;}
}
