package com.github.phidescode.elevatorsimapi;

/**
 * Represents the call buttons on a floor, which can be used to request an elevator
 * to go up or down.
 */
public class CallButton {

    private boolean upPressed;
    private boolean downPressed;

    /**
     * Default constructor. Initializes both buttons to an un-pressed state.
     */
    public CallButton() {
        this.upPressed = false;
        this.downPressed = false;
    }

    /**
     * Checks if the 'up' button has been pressed.
     * @return true if the 'up' button is active, false otherwise.
     */
    public boolean isUpPressed() {
        return upPressed;
    }

    /**
     * Sets the state of the 'up' button.
     * @param upPressed The new state for the 'up' button.
     */
    public void setUpPressed(boolean upPressed) {
        this.upPressed = upPressed;
    }

    /**
     * Checks if the 'down' button has been pressed.
     * @return true if the 'down' button is active, false otherwise.
     */
    public boolean isDownPressed() {
        return downPressed;
    }

    /**
     * Sets the state of the 'down' button.
     * @param downPressed The new state for the 'down' button.
     */
    public void setDownPressed(boolean downPressed) {
        this.downPressed = downPressed;
    }

    @Override
    public String toString() {
        return "CallButton{" +
                "up=" + upPressed +
                ", down=" + downPressed +
                '}';
    }
}