package pt.escola.gardendefense.personagens.zombies;

import javafx.scene.image.Image;
import pt.escola.gardendefense.combate.AlvoPlanta;

import java.util.Arrays;

/** Corre para a planta mais próxima e explode ao aterrar sobre ela. */
public class ZombieReze extends Zombie {
    private enum Fase { CAMINHADA, CORRIDA, SALTO, IMPACTO }

    private static final double ALCANCE_ATAQUE = 190;
    private static final double VELOCIDADE_CORRIDA = 150;
    private static final double DISTANCIA_SALTO = 74;
    private static final double DURACAO_SALTO = 0.5;
    private static final double ALTURA_SALTO = 92;
    private static final int RAIO_EXPLOSAO = 1;
    private static final int DANO_EXPLOSAO = 999_999;

    private Fase fase = Fase.CAMINHADA;
    private SpriteSheetView vista;
    private double destinoX;
    private double inicioSaltoX;
    private double tempoSalto;

    private static final class Sprites {
        private static final Image[] ATAQUE = SpriteSheetView.load("zombies_sprites/reze_attack.png", 176, 200, 4, 8);
        private static final Image[] CORRIDA = Arrays.copyOfRange(ATAQUE, 0, 4);
        private static final Image[] SALTO = Arrays.copyOfRange(ATAQUE, 4, 8);
    }

    @Override
    public SpriteSheetView criarVista() {
        vista = criarVistaCaminhada("reze_walk.png", null, 10);
        return vista;
    }

    @Override
    public void atualizar(ContextoZombie contexto, double tpf) {
        if (fase == Fase.CAMINHADA) prepararAtaque(contexto);
        if (fase == Fase.CORRIDA) tpf = correr(contexto, tpf);
        if (fase == Fase.SALTO) saltar(contexto, tpf);
    }

    private void prepararAtaque(ContextoZombie contexto) {
        double x = contexto.entidade().getX();
        double centro = x + getLargura() / 2;
        AlvoPlanta maisProxima = null;
        for (AlvoPlanta planta : contexto.plantasNaLinha()) {
            double distancia = centro - planta.centroX();
            if (distancia >= 0 && distancia <= ALCANCE_ATAQUE
                    && (maisProxima == null || planta.centroX() > maisProxima.centroX())) {
                maisProxima = planta;
            }
        }
        if (maisProxima == null) return;

        destinoX = maisProxima.centroX() - getLargura() / 2;
        fase = Fase.CORRIDA;
        double duracaoCorrida = (x - destinoX - DISTANCIA_SALTO) / VELOCIDADE_CORRIDA;
        if (vista != null && duracaoCorrida > 0) vista.playFor(Sprites.CORRIDA, 16, duracaoCorrida);
    }

    private double correr(ContextoZombie contexto, double tpf) {
        double x = contexto.entidade().getX();
        double pontoSalto = Math.min(x, destinoX + DISTANCIA_SALTO);
        double tempoAteSalto = (x - pontoSalto) / VELOCIDADE_CORRIDA;
        if (tempoAteSalto > tpf) {
            contexto.moverPara(x - VELOCIDADE_CORRIDA * tpf, 0);
            return 0;
        }

        fase = Fase.SALTO;
        inicioSaltoX = pontoSalto;
        if (vista != null) vista.playFor(Sprites.SALTO, 8, DURACAO_SALTO);
        return tpf - tempoAteSalto;
    }

    private void saltar(ContextoZombie contexto, double tpf) {
        tempoSalto = Math.min(DURACAO_SALTO, tempoSalto + tpf);
        double progresso = tempoSalto / DURACAO_SALTO;
        double x = inicioSaltoX + (destinoX - inicioSaltoX) * progresso;
        double altura = 4 * ALTURA_SALTO * progresso * (1 - progresso);
        contexto.moverPara(x, altura);
        if (progresso < 1) return;

        fase = Fase.IMPACTO;
        for (AlvoPlanta alvo : contexto.plantasNaArea(RAIO_EXPLOSAO, RAIO_EXPLOSAO)) {
            contexto.danificar(alvo, DANO_EXPLOSAO);
        }
        contexto.explosao();
        contexto.vida(0);
    }

    @Override
    public int getPesoSpawn() {
        return 5;
    }

    @Override
    public String getNome() {
        return "Zombie Reze";
    }

    @Override
    public int getVidaMax() {
        return 3;
    }

    @Override
    public String getTextura() {
        return "zombies_sprites/reze_sprite.png";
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
        return 50;
    }

    @Override
    public double getDanoPorSegundo() {
        return 35;
    }
}
