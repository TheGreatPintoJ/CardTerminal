package me.pintoadmin.cardTerminal;

import com.googlecode.lanterna.graphics.*;
import com.googlecode.lanterna.input.*;
import com.googlecode.lanterna.screen.*;
import java.util.function.*;

public abstract class CustomScreen {
    protected final Screen screen = Main.screen;
    protected final TextGraphics g = Main.g;

    protected final Supplier<Integer> WIDTH = () -> g.getSize().getColumns();
    protected final Supplier<Integer> HEIGHT = () -> g.getSize().getRows();

    public enum Action {
        NONE,
        BACK_TO_MENU,
        RESTART,
        NEW_GAME,
        NULL
    }

    public abstract void resize();

    public abstract Action handleInput(KeyStroke keyStroke);
}
