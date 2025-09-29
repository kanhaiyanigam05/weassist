package egss.chatapp.notifications;

import javafx.application.Platform;
import javafx.scene.media.AudioClip;

import java.net.URL;
import java.util.Objects;

public final class SoundPlayer {
    private final AudioClip clip;

    public SoundPlayer(URL soundUrl) {
        Objects.requireNonNull(soundUrl, "soundUrl");
        this.clip = new AudioClip(soundUrl.toExternalForm());
    }

    public void play() {
        if (clip == null) return;
        if (Platform.isFxApplicationThread()) {
            clip.play();
        } else {
            Platform.runLater(clip::play);
        }
    }
}