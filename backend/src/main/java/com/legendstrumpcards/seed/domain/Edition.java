package com.legendstrumpcards.seed.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "editions")
public class Edition {
	@Id
	@Column(name = "edition_code")
	private String editionCode;
	@Column(nullable = false)
	private String name;
	@Column(nullable = false)
	private String version;
	@Column(nullable = false)
	private boolean active = true;

	protected Edition() {}
	public Edition(String editionCode, String name, String version) {
		this.editionCode = editionCode;
		this.name = name;
		this.version = version;
	}
	public String getEditionCode() { return editionCode; }
	public void setName(String name) { this.name = name; }
	public void setVersion(String version) { this.version = version; }
	public void setActive(boolean active) { this.active = active; }
}
