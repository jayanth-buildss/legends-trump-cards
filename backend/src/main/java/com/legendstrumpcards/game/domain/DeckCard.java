package com.legendstrumpcards.game.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import com.legendstrumpcards.legend.domain.Legend;

@Entity
@Table(name="deck_cards")
@IdClass(DeckCardId.class)
public class DeckCard {
	@Id
	@ManyToOne @JoinColumn(name="deck_id",nullable=false)
	private Deck deck;
	@Id
	@ManyToOne @JoinColumn(name="legend_id",nullable=false)
	private Legend legend;
	private Integer sortOrder;

	protected DeckCard() {}
	public DeckCard(Deck deck,Legend legend,Integer sortOrder){this.deck=deck;this.legend=legend;this.sortOrder=sortOrder;}
	public Deck getDeck(){return deck;} public Legend getLegend(){return legend;}
}
