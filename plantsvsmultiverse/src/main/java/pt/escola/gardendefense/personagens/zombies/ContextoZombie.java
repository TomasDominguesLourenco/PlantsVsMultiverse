package pt.escola.gardendefense.personagens.zombies;

import com.almasb.fxgl.entity.Entity;
import pt.escola.gardendefense.combate.AlvoPlanta;
import pt.escola.gardendefense.combate.Projetil;
import pt.escola.gardendefense.combate.ProjetilConfig;

import java.util.List;

/**
 * Acesso ao jogo para as habilidades especiais dos zombies.
 * O objeto só é válido durante a chamada da habilidade.
 *
 * <p>Exemplos do que dá para fazer: ler {@link #projeteisInimigos()} e
 * chamar {@link #mudarLinha(int)} para desviar de um tiro, ou usar
 * {@link #plantasNaLinha()} com {@link #danificar(AlvoPlanta, int)}
 * num ataque especial.</p>
 */
public interface ContextoZombie {

    /** Entidade gráfica do próprio zombie. */
    Entity entidade();

    /** Linha lógica do tabuleiro (0 = fundo, 4 = frente). */
    int linha();

    /** Muda o zombie de linha. Devolve false se a linha não existir. */
    boolean mudarLinha(int linha);

    /** Velocidade atual em pixels por segundo. */
    double velocidade();

    /** Define a velocidade em pixels por segundo, substituindo a calculada pelo jogo. */
    void velocidade(double pxPorSegundo);

    /** Controla a posição horizontal e a elevação visual do zombie neste fotograma. */
    void moverPara(double x, double altura);

    /** Vida atual do zombie. */
    double vida();

    /** Define a vida atual; um valor igual ou menor que 0 mata o zombie. */
    void vida(double vida);

    /** Projéteis das plantas que ainda estão à frente do zombie e a aproximar-se. */
    List<Projetil> projeteisInimigos();

    /** Faz os aliados no retângulo atrás do zombie esquivarem-se por alguns segundos. */
    void esquivarAliadosAtras(Projetil projetil, int raioLinhas, int colunas, double duracao, double angulo);

    /** Plantas vivas na mesma linha do zombie. */
    List<AlvoPlanta> plantasNaLinha();

    /**
     * Plantas vivas numa área centrada na célula do próprio zombie:
     * {@code ±raioLinhas} linhas e {@code ±raioColunas} colunas
     * (1, 1 ⇒ área 3 × 3). Sai vazio se a área não tem plantas.
     */
    List<AlvoPlanta> plantasNaArea(int raioLinhas, int raioColunas);

    /** Aplica dano a uma planta devolvida por {@link #plantasNaLinha()}. */
    void danificar(AlvoPlanta alvo, int dano);

    /**
     * Efeito visual de onda de choque centrado no próprio zombie: um anel que
     * se expande até {@code raioMax} (px lógicos) e desaparece em
     * {@code duracao} segundos. Só desenha, não faz dano.
     */
    void ondaDeChoque(double raioMax, double duracao);

    /** Cria um efeito visual de explosão junto aos pés do zombie. */
    void explosao();

    /**
     * Destrói os projéteis inimigos (os das plantas) da **mesma linha** do
     * zombie dentro da distância {@code raioMax} na horizontal. Devolve
     * quantos foram bloqueados. Não afeta outras linhas nem os projéteis
     * disparados por zombies.
     */
    int bloquearProjeteis(double raioMax);

    /** Bloqueia um projétil inimigo ativo da mesma linha e devolve true se o removeu. */
    boolean bloquearProjetil(Projetil projetil);

    /**
     * Mostra uma imagem como popup modal centrado no ecrã, com botão ✕.
     * Fica aberto até o jogador o fechar — não tem tempo automático.
     * A textura é relativa a {@code assets/textures/}. Enquanto houver um
     * popup aberto, os cliques do jogo ficam bloqueados.
     */
    void popup(String textura, double largura, double altura);

    /** Mostra cinco popups móveis e avança para o próximo som quando se fecha um deles. */
    void popupsDeMemes(List<String> texturas, List<String> sons);

    /** Toca um som de {@code assets/sounds/}. */
    void tocarSom(String ficheiro);

    /** Dispara o projétil do próprio zombie para a esquerda, na linha indicada. */
    void lancar(ProjetilConfig arma, int linha);

    /** Segundos decorridos desde o início da partida. */
    double tempoDecorrido();

    /**
     * Inclina o sprite do próprio zombie, em graus: positivas fazem o topo
     * inclinar para a direita (para trás de um zombie que anda para a esquerda).
     * Chamar a cada frame — {@code 0} endireita. Só efeito visual: não muda a
     * linha nem a posição lógica, nem dá invulnerabilidade.
     */
    void inclinar(double graus);
}
