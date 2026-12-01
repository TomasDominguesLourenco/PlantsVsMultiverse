package pt.escola.gardendefense.personagens.zombies;

import java.util.Comparator;

/** Bloqueia um projétil com o megafone e precisa de recarregar entre gritos. */
public class ZombieAndreventura extends Zombie {
    private static final double DISTANCIA_GRITO = 70;
    private static final double RAIO_GRITO = 90;
    private static final double DURACAO_GRITO = 0.35;
    private static final double RECARGA_GRITO = 4;
    private double recarga;

    @Override
    public SpriteSheetView criarVista() {
        return criarVistaCaminhada("andre_ventura_walk.png", "andre_ventura_melee.png", 8);
    }


    @Override
    public void atualizar(ContextoZombie contexto, double tpf) {
        recarga = Math.max(0, recarga - tpf);
        if (recarga > 0) return;

        double frente = contexto.entidade().getX();
        var tiro = contexto.projeteisInimigos().stream()
                .filter(p -> frente - p.entity.getX() - p.tamanho <= DISTANCIA_GRITO)
                .max(Comparator.comparingDouble(p -> p.entity.getX() + p.tamanho))
                .orElse(null);
        if (tiro != null && contexto.bloquearProjetil(tiro)) {
            recarga = RECARGA_GRITO;
            contexto.ondaDeChoque(RAIO_GRITO, DURACAO_GRITO);
        }
    }

    @Override
    public int getPesoSpawn() {
        return 10;
    }

    @Override
    public String getNome() {
        return "Zombie Andre Ventura";
    }

    @Override
    public int getVidaMax() {
        return 3;
    }

    @Override
    public String getTextura() {
        return "zombies_sprites/andre_ventura_sprite.png";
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
