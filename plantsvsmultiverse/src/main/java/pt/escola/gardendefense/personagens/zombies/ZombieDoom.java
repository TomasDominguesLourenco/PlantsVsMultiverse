package pt.escola.gardendefense.personagens.zombies;

import javafx.scene.Node;
import javafx.scene.image.Image;
import pt.escola.gardendefense.combate.ProjetilConfig;

import java.util.Arrays;

/**
 * Zombie que atira magia negra, tal como nas comics.
 * Os projéteis dele embatem com os das plantas e anulam-se mutuamente;
 * se acertarem numa planta, esta recebe dano.
 */
public class ZombieDoom extends Zombie {
    private static final int FPS_PERSONAGEM = 8;
    private static final int FPS_PROJETIL = 14;
    private SpriteSheetView vista;

    private static final class Sprites {
        private static final Image[] PERSONAGEM = SpriteSheetView.load("zombies_sprites/doctor_doom_animation.png",
                176, 200, 4, 8);
        private static final Image[] CAMINHADA = Arrays.copyOfRange(PERSONAGEM, 0, 4);
        private static final Image[] DISPARO = Arrays.copyOfRange(PERSONAGEM, 4, 8);
        private static final Image[] MAGIA = SpriteSheetView.load("magic_projectile_animation.png", 96, 96, 2, 4);
    }

    @Override
    public Node criarVista() {
        vista = criarVistaAnimada(Sprites.CAMINHADA, "doctor_doom_melee.png", FPS_PERSONAGEM);
        return vista;
    }

    @Override
    public Node criarVistaProjetil(double tamanho) {
        return new SpriteSheetView(Sprites.MAGIA, FPS_PROJETIL, tamanho, tamanho);
    }

    @Override
    public void aoDisparar() {
        if (vista != null) vista.playOnce(Sprites.DISPARO);
    }

    /** Arma: magia negra — dano 2, 300 px/s, 1,5s entre tiros. */
    @Override
    public ProjetilConfig getArma() {
        return new ProjetilConfig("magic_projectile.png", 2, 300, 1.5);
    }

    @Override
    public int getPesoSpawn() {
        return 5;
    }

    @Override
    public String getNome() {
        return "Zombie Dr. Doom";
    }

    @Override
    public int getVidaMax() {
        return 3;
    }

    @Override
    public String getTextura() {
        return "zombies_sprites/doctor_doom_sprite.png";
    }

    @Override
    public double getLargura() {
        return 38;
    }

    @Override
    public double getAltura() {
        return 80;
    }

    @Override
    public double getVelocidade() {
        return 25;
    }

    @Override
    public double getDanoPorSegundo() {
        return 35;
    }
}
