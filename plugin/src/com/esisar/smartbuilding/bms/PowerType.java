package com.esisar.smartbuilding.bms;

public enum PowerType {
    AC("AC"),
    DC("DC"),
    DUAL("Dual");

    private final String label;
    PowerType(String label) { this.label = label; }
    public String getLabel() { return label; }
}
