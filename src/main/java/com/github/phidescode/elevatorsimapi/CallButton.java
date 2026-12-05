package com.github.phidescode.elevatorsimapi;

/**
 * Represents the call buttons on a floor, which can be used to request an
 * elevator
 * to go up or down.
 */
public class CallButton {

    private final boolean hasUp;
    private final boolean hasDown;
    private boolean upPressed;
    private boolean downPressed;

    public CallButton() {
        this(true, true);
    }

    /**
     * Default constructor. Initializes both buttons to an un-pressed state.
     */
    public CallButton(boolean hasUp, boolean hasDown) {
        this.hasUp = hasUp;
        this.hasDown = hasDown;
        this.upPressed = false;
        this.downPressed = false;
    }

    public boolean hasUp() {
        return hasUp;
    }

    public boolean hasDown() {
        return hasDown;
    }

    /**
     * Checks if the 'up' button has been pressed.
     * 
     * @return true if the 'up' button is active, false otherwise.
     */
    public boolean isUpPressed() {
        return upPressed;
    }

    /**
     * Sets the state of the 'up' button.
     * 
     * @param upPressed The new state for the 'up' button.
     */
    public void setUpPressed(boolean upPressed) {
        if (upPressed && !hasUp) {
            throw new IllegalArgumentException("This floor does not have an UP button.");
        }
        this.upPressed = upPressed;
    }

    /**
     * Checks if the 'down' button has been pressed.
     * 
     * @return true if the 'down' button is active, false otherwise.
     */
    public boolean isDownPressed() {
        return downPressed;
    }

    /**
     * Sets the state of the 'down' button.
     * 
     * @param downPressed The new state for the 'down' button.
     */
    public void setDownPressed(boolean downPressed) {
        if (downPressed && !hasDown) {
            throw new IllegalArgumentException("This floor does not have a DOWN button.");
        }
        this.downPressed = downPressed;
    }
}