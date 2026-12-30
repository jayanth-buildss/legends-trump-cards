package com.legendstrumpcards.game.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "decks")
public class Deck {
	@Id @GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	@Column(nullable=false,length=40,unique=true)
	private String code;
	@Column(nullable=false,length=120)
	private String name;
	private String description;
	@Column(nullable=false)
	private boolean active = true;
	@Column(name="created_at",nullable=false,updatable=false)
	private Instant createdAt=Instant.now();
	@Column(name="updated_at",nullable=false)
	private Instant updatedAt=Instant.now();

	protected Deck() {}
	public Deck(String code,String name,String description,boolean active) {
		this.code=code; this.name=name; this.description=description; this.active=active;
	}
	public Long getId(){return id;} public String getCode(){return code;} public String getName(){return name;}
	public String getDescription(){return description;} public boolean isActive(){return active;}
	public void setDescription(String description) { this.description = description; }
	public void setActive(boolean active) { this.active = active; }
}
