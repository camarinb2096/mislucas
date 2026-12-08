package org.mislucas.controller;

import java.util.Objects;
import javafx.scene.Parent;
import javafx.scene.Scene;

/** Replaces the content of the application's window. */
public final class ScreenNavigator {
    private final Scene scene;

    /**
     * Binds navigation to the application scene.
     *
     * @param scene the scene displaying the current screen
     */
    public ScreenNavigator(Scene scene) {
        this.scene = Objects.requireNonNull(scene, "scene");
    }

    /**
     * Displays the supplied screen in the existing window.
     *
     * @param screen the root node of the new screen
     */
    public void show(Parent screen) {
        scene.setRoot(Objects.requireNonNull(screen, "screen"));
    }
}
