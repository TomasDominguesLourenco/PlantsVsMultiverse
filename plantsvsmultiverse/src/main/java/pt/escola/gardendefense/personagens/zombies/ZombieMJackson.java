package pt.escola.gardendefense.personagens.zombies;

import javafx.scene.image.Image;
import pt.escola.gardendefense.combate.Projetil;

/** Zombie com um ciclo de dança inspirado no moonwalk. */
public class ZombieMJackson extends Zombie {
    private static final int FPS_MOONWALK = 12;
    private static final double DURACAO_MOONWALK = 3;
    private static final double FATOR_VELOCIDADE = 1.6;
    private static final double DURACAO_DESVIO = 0.32;
    private static final double ANGULO_DESVIO = 34;
    private static final int RAIO_LINHAS_DESVIO = 1;
    private static final int COLUNAS_ATRAS_DESVIO = 2;

    private SpriteSheetView vista;
    private double tempoMoonwalk;
    private double velocidadeNormal;

    private static final class Moonwalk {
        private static final Image[] FRAMES = SpriteSheetView.load("zombies_sprites/michael_jackson_moonwalk.png",
                176, 200, 4, 8);
    }

    @Override
    public SpriteSheetView criarVista() {
        vista = criarVistaCaminhada("michael_jackson_walk.png", "michael_jackson_melee.png", 9);
        return vista;
    }

    @Override
    public boolean desviarProjetil(ContextoZombie contexto, Projetil projetil) {
        if (tempoMoonwalk > 0) return false;

        tempoMoonwalk = DURACAO_MOONWALK;
        velocidadeNormal = contexto.velocidade();
        contexto.velocidade(velocidadeNormal * FATOR_VELOCIDADE);
        if (vista != null) vista.playFor(Moonwalk.FRAMES, FPS_MOONWALK, DURACAO_MOONWALK);
        contexto.esquivarAliadosAtras(projetil, RAIO_LINHAS_DESVIO, COLUNAS_ATRAS_DESVIO,
                DURACAO_DESVIO, ANGULO_DESVIO);
        return true;
    }

    @Override
    public void atualizar(ContextoZombie contexto, double tpf) {
        if (tempoMoonwalk == 0) return;

        tempoMoonwalk = Math.max(0, tempoMoonwalk - tpf);
        double faseDesvio = (DURACAO_MOONWALK - tempoMoonwalk) / DURACAO_DESVIO;
        contexto.inclinar(faseDesvio < 1 ? ANGULO_DESVIO * Math.sin(Math.PI * faseDesvio) : 0);
        if (tempoMoonwalk == 0) {
            contexto.velocidade(velocidadeNormal);
        }
    }

    @Override
    public int getPesoSpawn() {
        return 5;
    }

    @Override
    public String getNome() {
        return "Zombie Michael Jackson";
    }

    @Override
    public int getVidaMax() {
        return 3;
    }

    @Override
    public String getTextura() {
        return "zombies_sprites/michael_jackson_sprite.png";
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
