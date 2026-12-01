package pt.escola.gardendefense.combate;

import com.almasb.fxgl.entity.Entity;

import java.util.HashSet;
import java.util.Set;
import java.util.function.DoubleConsumer;

/**
 * Projétil em movimento. As plantas disparam para a direita (direcao = 1)
 * e os zombies para a esquerda (direcao = -1).
 */
public class Projetil {

    public final Entity entity;
    public final int linha;
    public final int dano;
    public final double velocidade;
    public final double lift;
    public final double tamanho;
    /** +1 para a direita, -1 para a esquerda. */
    public final int direcao;
    private final DoubleConsumer animacao;
    private Set<Entity> alvosQueDesviaram;

    public Projetil(Entity entity, int linha, int dano, double velocidade,
                    double lift, double tamanho, int direcao) {
        this(entity, linha, dano, velocidade, lift, tamanho, direcao, null);
    }

    public Projetil(Entity entity, int linha, int dano, double velocidade,
                    double lift, double tamanho, int direcao, DoubleConsumer animacao) {
        this.entity = entity;
        this.linha = linha;
        this.dano = dano;
        this.velocidade = velocidade;
        this.lift = lift;
        this.tamanho = tamanho;
        this.direcao = direcao < 0 ? -1 : 1;
        this.animacao = animacao;
    }

    public void animar(double segundos) {
        if (animacao != null) animacao.accept(segundos);
    }

    /** Verdadeiro quando o projétil viaja para a direita (disparado por uma planta). */
    public boolean paraDireita() {
        return direcao > 0;
    }

    public boolean foiDesviadoPor(Entity alvo) {
        return alvosQueDesviaram != null && alvosQueDesviaram.contains(alvo);
    }

    public void registarDesvio(Entity alvo) {
        if (alvosQueDesviaram == null) {
            alvosQueDesviaram = new HashSet<>();
        }
        alvosQueDesviaram.add(alvo);
    }

    /** Altura usada na projeção de cada fotograma. */
    public double alturaVisual() {
        return lift;
    }

    /**
     * Verdadeiro quando este projétil e {@code outro} estão na mesma linha,
     * em direções opostas (planta → e zombie ←) e se sobrepõem — ou seja,
     * colidem e anulam-se mutuamente.
     */
    public boolean colideCom(Projetil outro) {
        if (linha != outro.linha || paraDireita() == outro.paraDireita()) {
            return false;
        }
        double alcance = (tamanho + outro.tamanho) / 2;
        double dx = (entity.getX() + tamanho / 2) - (outro.entity.getX() + outro.tamanho / 2);
        double dy = (alturaVisual() + tamanho / 2) - (outro.alturaVisual() + outro.tamanho / 2);
        return Math.abs(dx) <= alcance && Math.abs(dy) <= alcance;
    }
}
