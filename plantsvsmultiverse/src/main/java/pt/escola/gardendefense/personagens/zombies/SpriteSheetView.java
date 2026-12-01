package pt.escola.gardendefense.personagens.zombies;

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;

import java.util.Objects;

/** Reproduz uma grelha de fotogramas por ordem de leitura, usando o tempo do jogo. */
public final class SpriteSheetView extends ImageView {
    static final int FRAME_PADDING = 2;
    private final Image[] frames;
    private final Image[] attackFrames;
    private final int fps;
    private double elapsed;
    private boolean walking = true;
    private Image[] temporaryFrames;
    private int temporaryFps;
    private double temporaryDuration;
    private double temporaryElapsed;

    SpriteSheetView(Image[] frames, int fps, double width, double height) {
        this(frames, null, fps, width, height);
    }

    SpriteSheetView(Image[] frames, Image[] attackFrames, int fps, double width, double height) {
        super(frames[0]);
        this.frames = frames;
        this.attackFrames = attackFrames;
        this.fps = fps;
        setFitWidth(width);
        setFitHeight(height);
        setPreserveRatio(true);
    }

    static Image[] load(String file, int frameWidth, int frameHeight, int columns, int frameCount) {
        String path = "/assets/textures/" + file;
        var url = Objects.requireNonNull(SpriteSheetView.class.getResource(path), path);
        var sheet = new Image(url.toExternalForm());
        Image[] frames = new Image[frameCount];
        var source = sheet.getPixelReader();
        for (int i = 0; i < frameCount; i++) {
            int sourceX = (i % columns) * frameWidth;
            int sourceY = (i / columns) * frameHeight;
            // Independent textures with a transparent border keep filtering inside each frame.
            var frame = new WritableImage(frameWidth + 2 * FRAME_PADDING, frameHeight + 2 * FRAME_PADDING);
            var destination = frame.getPixelWriter();
            for (int y = 0; y < frameHeight; y++) {
                for (int x = 0; x < frameWidth; x++) {
                    int argb = source.getArgb(sourceX + x, sourceY + y);
                    if ((argb >>> 24) >= 24) {
                        destination.setArgb(x + FRAME_PADDING, y + FRAME_PADDING, argb);
                    }
                }
            }
            frames[i] = frame;
        }
        return frames;
    }

    void playOnce(Image[] frames) {
        playFor(frames, fps, (double) frames.length / fps);
    }

    void playFor(Image[] frames, int rate, double duration) {
        temporaryFrames = frames;
        temporaryFps = rate;
        temporaryDuration = duration;
        temporaryElapsed = 0;
        setImage(frames[0]);
    }

    public void advance(double seconds) {
        advance(seconds, true);
    }

    public void advance(double seconds, boolean moving) {
        if (temporaryFrames != null) {
            temporaryElapsed += seconds;
            if (temporaryElapsed < temporaryDuration) {
                int frame = (int) (temporaryElapsed * temporaryFps) % temporaryFrames.length;
                setImage(temporaryFrames[frame]);
                return;
            }
            seconds = temporaryElapsed - temporaryDuration;
            temporaryFrames = null;
        }
        if (walking != moving) {
            elapsed = 0;
            walking = moving;
        }
        Image[] cycle = moving ? frames : attackFrames;
        if (cycle == null) {
            setImage(frames[0]);
            return;
        }
        elapsed = (elapsed + seconds) % ((double) cycle.length / fps);
        int frame = Math.min((int) (elapsed * fps), cycle.length - 1);
        setImage(cycle[frame]);
    }
}
