package com.kazumiii.gachacrate.gacha;

/** A pull that can't happen, with a message for the player (colors allowed). */
public class GachaException extends Exception {
    public GachaException(String message) {
        super(message);
    }
}
