package me.pintoadmin.cardTerminal.games.multiplayer.golf;

import com.googlecode.lanterna.input.*;
import me.pintoadmin.cardTerminal.*;

import java.io.*;

public class GolfLocal extends Game {
    public GolfLocal(){}

    public void updateLocals(){}

    public synchronized void drawGame() throws IOException{

    }


    public void holdScores(){}

    public void endGame(){}

    @Override
    public Game newGame() {
        return new GolfLocal();
    }

    @Override
    public Game restart() {
        return new GolfLocal();
    }

    @Override
    public long getSeed() {
        return 0;
    }

    @Override
    public void resize() {
        try {
            drawGame();
        } catch (IOException e){
            System.out.println("Ignored exception: "+e.getMessage());
        }
    }

    @Override
    public Action handleInput(KeyStroke keyStroke) {
        return Action.NONE;
    }
}
