package com.ES.tickets.entity.enums;

import java.time.LocalDateTime;

public enum PeriodoInforme {
    LAST_MONTH,
    LAST_CUARTER,
    LAST_YEAR,
    CUSTOM;

    public LocalDateTime calcularDesde(LocalDateTime hasta, LocalDateTime fromPersonalizado) {
        return switch (this) {
            case LAST_MONTH -> hasta.minusMonths(1);
            case LAST_CUARTER -> hasta.minusMonths(3);
            case LAST_YEAR -> hasta.minusYears(1);
            case CUSTOM -> fromPersonalizado;
        };
    }
}
