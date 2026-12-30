package com.legendstrumpcards.game.domain;

import jakarta.persistence.*;
import com.legendstrumpcards.legend.domain.Legend;

@Entity @Table(name="game_cards",uniqueConstraints=@UniqueConstraint(columnNames={"game_id","player_id","deck_position"}))
public class GameCard {
	@Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
	@ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="game_id") private Game game;
	@ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="player_id") private GamePlayer player;
	@ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="legend_id") private Legend legend;
	@Column(name="deck_position",nullable=false) private int deckPosition;
	@Column(name="in_tie_pot",nullable=false) private boolean inTiePot;
	protected GameCard(){}
	public GameCard(Game game,GamePlayer player,Legend legend,int deckPosition){this.game=game;this.player=player;this.legend=legend;this.deckPosition=deckPosition;}
	public Long getId(){return id;} public Game getGame(){return game;} public GamePlayer getPlayer(){return player;}
	public Legend getLegend(){return legend;} public int getDeckPosition(){return deckPosition;} public boolean isInTiePot(){return inTiePot;}
	public void setPlayer(GamePlayer p){player=p;} public void setDeckPosition(int p){deckPosition=p;} public void setInTiePot(boolean b){inTiePot=b;}
	public void moveToTiePot(){player=null;inTiePot=true;}
	public void transferTo(GamePlayer p,int position){player=p;deckPosition=position;inTiePot=false;}
}
