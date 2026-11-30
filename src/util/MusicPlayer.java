
package util;

import javazoom.jl.player.Player;
import java.io.FileInputStream;

public class MusicPlayer {

    private volatile boolean running = false;
    private volatile Player player;
    private Thread musicThread;

    public synchronized void play(String filePath) {
        stop();

        running = true;

        musicThread = new Thread(() -> {
            while (running) {
                try (FileInputStream file =
                        new FileInputStream(filePath)) {

                    Player currentPlayer = new Player(file);
                    player = currentPlayer;

                    currentPlayer.play();

                    player = null;

                } catch (Exception e) {
                    if (running) {
                        System.out.println(
                            "Erreur musique : " + e.getMessage()
                        );
                    }
                    break;
                }
            }
        });

        musicThread.setDaemon(true);
        musicThread.start();
    }

    public synchronized void stop() {
        running = false;

        if (player != null) {
            player.close();
            player = null;
        }

        if (musicThread != null) {
            musicThread.interrupt();
            musicThread = null;
        }
    }
}
