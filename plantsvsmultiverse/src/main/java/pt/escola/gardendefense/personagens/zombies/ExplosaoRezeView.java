package pt.escola.gardendefense.personagens.zombies;

import javafx.scene.Group;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Rectangle;
import javafx.scene.transform.Scale;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/** Clarão, onda de choque, fogo e fragmentos ancorados ao ponto de impacto. */
public final class ExplosaoRezeView extends Group {
    private static final double DURACAO = 0.95;
    private static final int FPS = 10;
    private static final double TAMANHO = 252;
    private static final Image[] FOGO = SpriteSheetView.load("zombies_sprites/reze_explosion.png", 192, 192, 4, 8);

    private final Ellipse clarao = new Ellipse(0, -16, 110, 56);
    private final Ellipse onda = new Ellipse();
    private final ImageView fogo = new ImageView(FOGO[0]);
    private final List<Fragmento> fragmentos = new ArrayList<>();
    private double tempo;

    private record Fragmento(Rectangle vista, double vx, double vy, double duracao) {}

    public ExplosaoRezeView(double escala) {
        setMouseTransparent(true);
        getTransforms().add(new Scale(escala, escala, 0, 0));
        clarao.setFill(new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#fff8dd")), new Stop(0.35, Color.web("#ffc05b")),
                new Stop(1, Color.TRANSPARENT)));
        onda.setFill(null);
        onda.setStroke(Color.web("#ffe7a7"));
        fogo.setFitWidth(TAMANHO);
        fogo.setFitHeight(TAMANHO);
        fogo.setX(-TAMANHO / 2);
        fogo.setY(-TAMANHO * 0.8);
        getChildren().addAll(clarao, onda, fogo);

        var aleatorio = new SplittableRandom();
        for (int i = 0; i < 24; i++) {
            boolean brasa = i % 3 != 0;
            double tamanho = aleatorio.nextDouble(3, brasa ? 7 : 10);
            var vista = new Rectangle(-tamanho / 2, -tamanho / 2, tamanho, tamanho);
            vista.setFill(brasa ? Color.web("#ffb342") : Color.web("#5e3b2b"));
            fragmentos.add(new Fragmento(vista, aleatorio.nextDouble(-210, 210),
                    aleatorio.nextDouble(-250, -90), aleatorio.nextDouble(0.35, 0.78)));
            getChildren().add(vista);
        }
        avancar(0);
    }

    public boolean avancar(double segundos) {
        tempo += segundos;
        if (tempo >= DURACAO) return false;

        clarao.setOpacity(Math.max(0, 1 - tempo / 0.16));
        double progressoOnda = Math.min(1, tempo / 0.34);
        double alcance = 14 + 134 * (1 - Math.pow(1 - progressoOnda, 3));
        onda.setRadiusX(alcance);
        onda.setRadiusY(alcance * 0.27);
        onda.setStrokeWidth(5 - 4 * progressoOnda);
        onda.setOpacity(1 - progressoOnda);

        fogo.setImage(FOGO[Math.min(FOGO.length - 1, (int) (tempo * FPS))]);
        fogo.setOpacity(Math.min(1, (DURACAO - tempo) / 0.24));

        double entradaFragmentos = Math.min(1, tempo / 0.04);
        for (Fragmento fragmento : fragmentos) {
            var vista = fragmento.vista();
            vista.setTranslateX(fragmento.vx() * tempo);
            vista.setTranslateY(Math.min(0, fragmento.vy() * tempo + 260 * tempo * tempo));
            vista.setRotate(fragmento.vx() * tempo);
            vista.setOpacity(entradaFragmentos * Math.max(0, 1 - tempo / fragmento.duracao()));
        }
        return true;
    }
}
