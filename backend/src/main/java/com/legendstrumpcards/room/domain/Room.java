package com.legendstrumpcards.room.domain;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.*;
import com.legendstrumpcards.game.domain.Deck;
import com.legendstrumpcards.game.domain.Game;

@Entity @Table(name="rooms")
public class Room {
	@Id private UUID id;
	@Column(name="room_code",nullable=false,length=12,unique=true) private String roomCode;
	@ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="host_player_id") private RoomPlayer hostPlayer;
	@Column(name="cards_each",nullable=false) private int cardsEach;
	@ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="deck_id") private Deck deck;
	@Column(name="deck_code",length=50) private String deckCode;
	@Column(name="difficulty",length=20) private String difficulty;
	@Column(nullable=false,length=20) private String status="WAITING";
	@ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="game_id") private Game game;
	@Column(name="rematch_of_game_id") private UUID rematchOfGameId;
	@Column(name="created_at",nullable=false,updatable=false) private Instant createdAt=Instant.now();
	@Column(name="updated_at",nullable=false) private Instant updatedAt=Instant.now();
	@Column(name="expires_at",nullable=false) private Instant expiresAt;
	protected Room(){}
	public Room(UUID id,String roomCode,int cardsEach,Deck deck,String deckCode,String difficulty,Instant expiresAt){
		this.id=id;this.roomCode=roomCode;this.cardsEach=cardsEach;this.deck=deck;this.deckCode=deckCode;this.difficulty=difficulty;this.expiresAt=expiresAt;
	}
	public UUID getId(){return id;} public String getRoomCode(){return roomCode;} public RoomPlayer getHostPlayer(){return hostPlayer;}
	public int getCardsEach(){return cardsEach;} public Deck getDeck(){return deck;} public String getDeckCode(){return deckCode;}
	public String getDifficulty(){return difficulty;} public String getStatus(){return status;} public Game getGame(){return game;}
	public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;} public Instant getExpiresAt(){return expiresAt;}
	public void setHostPlayer(RoomPlayer p){hostPlayer=p;touch();}
	public void setStatus(String s){status=s;touch();}
	public void setGame(Game g){game=g;touch();}
	public void touch(){updatedAt=Instant.now();}
}
