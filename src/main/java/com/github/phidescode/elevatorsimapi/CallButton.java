package com.github.phidescode.elevatorsimapi;

/**
 * Represents the call buttons on a floor, which can be used to request an elevator
 * to go up or down.
 */
public class CallButton {

    private boolean goingUpPressed;
    private boolean goingDownPressed;

    /**
     * Default constructor. Initializes both buttons to an un-pressed state.
     */
    public CallButton() {
        this.goingUpPressed = false;
        this.goingDownPressed = false;
    }

    /**
     * Checks if the 'up' button has been pressed.
     * @return true if the 'up' button is active, false otherwise.
     */
    public boolean isGoingUpPressed() {
        return goingUpPressed;
    }

    /**
     * Sets the state of the 'up' button.
     * @param goingUpPressed The new state for the 'up' button.
     */
    public void setGoingUpPressed(boolean goingUpPressed) {
        this.goingUpPressed = goingUpPressed;
    }

    /**
     * Checks if the 'down' button has been pressed.
     * @return true if the 'down' button is active, false otherwise.
     */
    public boolean isGoingDownPressed() {
        return goingDownPressed;
    }

    /**
     * Sets the state of the 'down' button.
     * @param goingDownPressed The new state for the 'down' button.
     */
    public void setGoingDownPressed(boolean goingDownPressed) {
        this.goingDownPressed = goingDownPressed;
    }

    @Override
    public String toString() {
        return "CallButton{" +
                "goingUp=" + goingUpPressed +
                ", goingDown=" + goingDownPressed +
                '}';
    }
}