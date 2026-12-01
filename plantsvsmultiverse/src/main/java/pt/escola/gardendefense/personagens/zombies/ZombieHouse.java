package pt.escola.gardendefense.personagens.zombies;

/**
 * Zombie básico: vida, velocidade e DPS usados pelo jogo desde a v1.
 * Ao morrer mostra um popup com imagem e toca um som —
 * troca via {@link #getTexturaPopup()} e {@link #getSomMorte()}.
 */
public class ZombieHouse extends Zombie {
    @Override
    public SpriteSheetView criarVista() {
        return criarVistaCaminhada("doctor_house_walk.png", "doctor_house_melee.png", 7);
    }


    /** Tamanho do popup de morte em px. */
    private static final double LARGURA_POPUP = 180;
    private static final double ALTURA_POPUP = 180;

    @Override
    public void aoMorrer(ContextoZombie contexto) {
        contexto.popup(getTexturaPopup(), LARGURA_POPUP, ALTURA_POPUP);
        contexto.tocarSom(getSomMorte());
    }

    /**
     * Imagem do popup de morte (relativa a {@code assets/textures/}).
     * Muda o return para trocar a imagem.
     */
    protected String getTexturaPopup() {
        return "zombies_sprites/doctor_house_sprite.png";
    }

    /**
     * Som tocado ao morrer (relativo a {@code assets/sounds/}).
     * Muda o return para trocar o som.
     */
    protected String getSomMorte() {
        return "ui-tap.wav";
    }

    /** 90 dos 100 pesos totais: o zombie mais comum do jardim. */
    @Override
    public int getPesoSpawn() {
        return 5;
    }

    @Override
    public String getNome() {
        return "Zombie House";
    }

    @Override
    public int getVidaMax() {
        return 3;
    }

    @Override
    public String getTextura() {
        return "zombies_sprites/doctor_house_sprite.png";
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
