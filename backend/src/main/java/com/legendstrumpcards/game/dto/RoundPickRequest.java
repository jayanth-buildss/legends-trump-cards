package com.legendstrumpcards.game.dto;

import jakarta.validation.constraints.NotBlank;

public record RoundPickRequest(@NotBlank String stat) {
}
