package pt.escola.gardendefense.personagens.zombies;

import javafx.scene.Node;
import javafx.scene.image.Image;
import pt.escola.gardendefense.combate.Projetil;
import pt.escola.gardendefense.combate.ProjetilConfig;
import pt.escola.gardendefense.personagens.Personagem;

import java.util.HashMap;
import java.util.Map;

import static com.almasb.fxgl.dsl.FXGL.texture;

/**
 * Tipo base de todos os zombies: define velocidade e dano por segundo
 * aplicado às plantas que bloqueiam o caminho.
 *
 * <p>Comportamento opcional, tudo com valores por omissão:</p>
 * <ul>
 *   <li>{@link #getArma()} — imagem, dano, velocidade e intervalo de um tiro próprio.</li>
 *   <li>{@link #getPesoSpawn()} — quanto pesa este tipo na sorta dos spawns.</li>
 *   <li>{@link #atualizar(ContextoZombie, double)} — habilidade especial por frame.</li>
 *   <li>{@link #aoMorrer(ContextoZombie)} — efeito quando a vida chega a 0.</li>
 * </ul>
 *
 * <p>Cada zombie ativo é uma instância própria, guardada por si em campos da
 * classe (ex.: {@code private double cooldown;}), sem ser partilhada com os
 * outros zombies do mesmo tipo.</p>
 */
public abstract class Zombie implements Personagem {
    private static final Map<String, Image[]> CAMINHADAS = new HashMap<>();
    private static final Map<String, Image[]> ATAQUES = new HashMap<>();

    /** Ordem de descoberta dos moldes no catálogo. */
    public int getOrdemNoCatalogo() {
        return 100;
    }

    public Node criarVista() {
        return texture(getTextura(), getLargura(), getAltura());
    }

    /** Usa uma grelha de 3 × 2 com seis fotogramas de 176 × 200 píxeis. */
    protected final SpriteSheetView criarVistaCaminhada(String ficheiro, String ataque, int fps) {
        var frames = CAMINHADAS.computeIfAbsent(ficheiro,
                nome -> SpriteSheetView.load("zombies_sprites/" + nome, 176, 200, 3, 6));
        return criarVistaAnimada(frames, ataque, fps);
    }

    protected final SpriteSheetView criarVistaAnimada(Image[] caminhada, String ataque, int fps) {
        var framesAtaque = ataque == null ? null : ATAQUES.computeIfAbsent(ataque,
                nome -> SpriteSheetView.load("zombies_sprites/" + nome, 176, 200, 2, 4));
        var vista = new SpriteSheetView(caminhada, framesAtaque, fps, getLargura(), getAltura());
        vista.setPreserveRatio(false);
        return vista;
    }

    /**
     * Peso deste tipo na escolha aleatória ao spawnar.
     * Se a soma dos pesos de todos os zombies der 100, os valores são
     * percentagens exatas (5 = 5% dos spawns). Peso 0 impede o tipo de aparecer.
     */
    public int getPesoSpawn() {
        return 100;
    }

    /**
     * Arma opcional deste zombie. Por omissão devolve null, ou seja,
     * o zombie não atira. Para um zombie com pistolas:
     * {@code return new ProjetilConfig("pistola.png", 2, 300, 1.2);}
     * onde 2 é o dano, 300 a velocidade em px/s e 1.2 o intervalo em segundos.
     */
    public ProjetilConfig getArma() {
        return null;
    }

    /**
     * Vista do projétil deste zombie. Por omissão usa a textura de {@link #getArma()}.
     * Cada chamada deve devolver um Node novo.
     */
    public Node criarVistaProjetil(double tamanho) {
        ProjetilConfig arma = getArma();
        if (arma == null) {
            throw new IllegalStateException(getNome() + " não tem arma; cria getArma() antes de criar o projétil.");
        }
        return texture(arma.textura(), tamanho, tamanho);
    }

    /** Chamado quando o zombie acaba de lançar um projétil. */
    public void aoDisparar() {
    }

    /**
     * Habilidade especial, chamada a cada frame enquanto a partida decorre.
     * Por omissão não faz nada. O contexto dá acesso ao próprio zombie e ao
     * campo de batalha (projéteis, plantas, linha, vida).
     */
    public void atualizar(ContextoZombie contexto, double tpf) {
        // Sem habilidade por omissão.
    }

    /** Devolve true para se esquivar do tiro e deixá-lo seguir sem causar dano. */
    public boolean desviarProjetil(ContextoZombie contexto, Projetil projetil) {
        return false;
    }

    /**
     * Chamado uma vez quando o zombie morre (vida ≤ 0), antes de ser removido
     * do tabuleiro. Por omissão não faz nada. O contexto permite mostrar
     * popups e tocar sons via {@link ContextoZombie#popup} /
     * {@link ContextoZombie#tocarSom}.
     */
    public void aoMorrer(ContextoZombie contexto) {
        // Sem efeito de morte por omissão.
    }

    /** Velocidade de deslocação em pixels por segundo. */
    public abstract double getVelocidade();

    /** Dano por segundo infligido às plantas que bloqueiam o caminho. */
    public abstract double getDanoPorSegundo();
}
