package pt.escola.gardendefense.personagens.zombies;

import pt.escola.gardendefense.combate.ProjetilConfig;

/**
 * Zombie que atira magia negra, tal como nas comics.
 * Os projéteis dele embatem com os das plantas e anulam-se mutuamente;
 * se acertarem numa planta, esta recebe dano.
 */
public class ZombieDoom extends Zombie {

    /** Arma: magia negra — dano 2, 300 px/s, 1,5s entre tiros. */
    @Override
    public ProjetilConfig getArma() {
        return new ProjetilConfig("magic_projectile.png", 2, 300, 1.5);
    }

    /** 90 dos 100 pesos totais: o zombie mais comum do jardim. */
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
