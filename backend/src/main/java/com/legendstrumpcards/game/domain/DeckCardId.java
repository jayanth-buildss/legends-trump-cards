package com.legendstrumpcards.game.domain;

import java.io.Serializable;
import java.util.Objects;

public class DeckCardId implements Serializable {
	private Long deck;
	private Long legend;
	public DeckCardId() {}
	public DeckCardId(Long deck,Long legend){this.deck=deck;this.legend=legend;}
	public boolean equals(Object o){if(this==o)return true;if(!(o instanceof DeckCardId x))return false;return Objects.equals(deck,x.deck)&&Objects.equals(legend,x.legend);}
	public int hashCode(){return Objects.hash(deck,legend);}
}
