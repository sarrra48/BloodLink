package tn.tp.dev.requestservice.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Urgency {
    CRITICAL(20), HIGH(15), NORMAL(10);

    private final int initialRadiusKm;
}