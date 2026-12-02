package pt.escola.gardendefense.personagens.zombies;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Ao morrer, mostra cinco memes e toca um som.
 */
public class ZombieHouse extends Zombie {
    @Override
    public SpriteSheetView criarVista() {
        return criarVistaCaminhada("doctor_house_walk.png", "doctor_house_melee.png", 7);
    }


    @Override
    public void aoMorrer(ContextoZombie contexto) {
        List<String> memes = new ArrayList<>();
        for (int i = 1; i <= 9; i++) {
            memes.add("zombies_sprites/mems (" + i + ").jpg");
        }
        Collections.shuffle(memes);
        List<String> sons = new ArrayList<>();
        for (int i = 1; i <= 22; i++) {
            sons.add("memesounds (" + i + ").mp3");
        }
        Collections.shuffle(sons);
        contexto.popupsDeMemes(memes.subList(0, 5), sons.subList(0, 5));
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
