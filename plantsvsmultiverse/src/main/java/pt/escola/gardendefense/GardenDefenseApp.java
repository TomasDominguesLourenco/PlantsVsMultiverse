package pt.escola.gardendefense;

import com.almasb.fxgl.app.GameApplication;
import com.almasb.fxgl.app.GameSettings;
import com.almasb.fxgl.entity.Entity;
import com.almasb.fxgl.input.UserAction;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.media.Media;
import javafx.scene.media.MediaException;
import javafx.scene.media.MediaPlayer;
import javafx.scene.paint.Color;
import javafx.scene.Node;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextBoundsType;
import javafx.scene.transform.Scale;
import javafx.stage.WindowEvent;
import javafx.util.Duration;

import pt.escola.gardendefense.combate.AlvoPlanta;
import pt.escola.gardendefense.combate.Projetil;
import pt.escola.gardendefense.combate.ProjetilConfig;
import pt.escola.gardendefense.personagens.plants.CatalogoPlantas;
import pt.escola.gardendefense.personagens.plants.Planta;
import pt.escola.gardendefense.personagens.plants.VistaAnimada;
import pt.escola.gardendefense.personagens.zombies.CatalogoZombies;
import pt.escola.gardendefense.personagens.zombies.ContextoZombie;
import pt.escola.gardendefense.personagens.zombies.ExplosaoRezeView;
import pt.escola.gardendefense.personagens.zombies.Zombie;
import pt.escola.gardendefense.personagens.zombies.ZombieMJackson;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.logging.Level;
import java.util.logging.Logger;

import static com.almasb.fxgl.dsl.FXGL.*;

public class GardenDefenseApp extends GameApplication {

    private static final Logger LOG = Logger.getLogger(GardenDefenseApp.class.getName());
    private enum State { MENU, ENTERING_GARDEN, PLAYING, PAUSED, GAME_OVER }

    private static final int WIDTH = 1000;
    private static final int HEIGHT = 600;
    private static final int ROWS = 5;
    private static final int COLS = 9;

    private static final double GRID_X = 100;
    private static final double GRID_Y = 100;
    private static final double CELL_W = 90;
    private static final double CELL_H = 90;

    private static final int SUN_AMOUNT = 25;
    private static final int PROJECTILE_SIZE = 16;
    private static final int LIMITE_PRIMEIRA_APARICAO_MICHAEL_JACKSON = 4;
    private static final double ZOMBIES_POR_SEGUNDO_INICIO = 1.0 / 6;
    private static final double ZOMBIES_POR_SEGUNDO_MAX = 0.8;
    private static final double SEGUNDOS_ATE_RITMO_MAX = 180;
    private static final double ZOMBIE_SPRITE_SCALE_X = 1.45;
    private static final double ZOMBIE_SPRITE_SCALE_Y = 0.94;


    private final List<Planta> plantas = CatalogoPlantas.carregar();
    private final Planta plantaPadrao = plantas.getFirst();
    private Planta plantaSelecionada = plantaPadrao;
    private final List<Zombie> moldesZombies = CatalogoZombies.carregar();

    private State state = State.MENU;

    private int sun = 150;
    private int score = 0;
    private int lives = 3;
    private double elapsed = 0;

    private final boolean[][] hasPlant = new boolean[ROWS][COLS];
    private final Plant[][] plantGrid = new Plant[ROWS][COLS];
    private final double[][] shootTimers = new double[ROWS][COLS];

    private final List<ActiveZombie> zombies = new ArrayList<>();
    private final List<Projetil> projeteis = new ArrayList<>();
    private final List<Sun> suns = new ArrayList<>();
    private final List<ExplosaoAtiva> explosoes = new ArrayList<>();
    private final List<Node> popupsAbertos = new ArrayList<>();
    private Group grupoDeMemesAberto;
    private MediaPlayer somDosMemes;
    private final Timeline movimentoDosMemes = new Timeline();

    private double spawnProgress = 0;
    private int spawnsAteMichaelJackson = LIMITE_PRIMEIRA_APARICAO_MICHAEL_JACKSON;
    private double sunTimer = 0;

    private GardenUI ui;
    private GardenTransition gardenTransition;
    private Polygon hoverHighlight;
    private boolean portalSelected;
    private Cursor portalCursor;
    private MusicPlaylist musicPlaylist;

    private static class Plant {
        final Planta definicao;
        final VistaAnimada animation;
        Entity entity;
        final int row;
        final int col;
        double hp;
        ActiveZombie attackTarget;
        double impactTimer;
        double shotWindup = -1;
        boolean preparingShot;
        int burstShotsRemaining;
        double burstShotTimer;
        double extraShotCooldown;
        double sunProductionTimer;
        PlantPortal portal;
        Entity portalEntity;

        Plant(Planta definicao, Entity entity, int row, int col, VistaAnimada animation) {
            this.definicao = definicao;
            this.animation = animation;
            this.hp = definicao.getVidaMax();
            this.entity = entity;
            this.row = row;
            this.col = col;
        }
    }

    private static class ActiveZombie {
        final Zombie definicao;
        Entity entity;
        int row;
        int hp;
        final int maxHp;
        final pt.escola.gardendefense.personagens.zombies.SpriteSheetView animation;
        double speed;
        double shootTimer;
        double inclinacao;
        double tempoEsquivaAliada;
        double duracaoEsquivaAliada;
        double anguloEsquivaAliada;
        boolean movimentoEspecial;
        double alturaMovimento;

        ActiveZombie(Zombie definicao, Entity entity, int row, int hp, double speed, Node view) {
            this.definicao = definicao;
            this.entity = entity;
            this.row = row;
            this.hp = hp;
            this.maxHp = hp;
            this.animation = view instanceof pt.escola.gardendefense.personagens.zombies.SpriteSheetView sprite
                    ? sprite : null;
            this.speed = speed;
        }

        double centroX() {
            return entity.getX() + definicao.getLargura() / 2;
        }

        double inclinacaoAtual() {
            if (tempoEsquivaAliada <= 0) return inclinacao;
            double progresso = tempoEsquivaAliada / duracaoEsquivaAliada;
            double inclinacaoAliada = anguloEsquivaAliada * Math.sin(Math.PI * progresso);
            return Math.max(inclinacao, inclinacaoAliada);
        }
    }

    private record ExplosaoAtiva(Entity entidade, ExplosaoRezeView vista) {}

    private static class Bullet extends Projetil {
        double firstStep;
        ArcFlight arc;

        Bullet(Entity entity, int row, double speed, int dano, double lift, VistaAnimada animation, double firstStep) {
            super(entity, row, dano, speed, lift, PROJECTILE_SIZE, 1,
                    animation == null ? null : animation::advance);
            this.firstStep = firstStep;
        }

        @Override
        public double alturaVisual() {
            return arc == null ? lift : arc.altura;
        }
    }

    private static class ArcFlight {
        final ActiveZombie target;
        final double startX;
        final double duration;
        double elapsed;
        double altura;

        ArcFlight(ActiveZombie target, double startX, double speed, double lift) {
            this.altura = lift;
            this.target = target;
            this.startX = startX;
            double distance = Math.max(0, targetX() - startX);
            double speedAtDistance = speed + 0.5 * distance;
            this.duration = Math.max(0.18, distance / speedAtDistance);
        }

        double extraCooldown() { return Math.max(0, targetX() - startX) / CELL_W * 0.30; }

        double targetX() {
            return target.entity.getX() + target.definicao.getLargura() / 2 - PROJECTILE_SIZE / 2.0;
        }
    }

    private static class Sun {
        static final double LIFETIME = 10.0;
        Entity entity;
        final double targetY;
        final int amount;
        double life = LIFETIME;
        SunToss toss;

        Sun(Entity entity, double targetY, int amount) {
            this.entity = entity;
            this.targetY = targetY;
            this.amount = amount;
        }
    }

    private record SunToss(double x, double y, double targetX) {}

    private final Random random = new Random();

    @Override
    protected void initSettings(GameSettings settings) {
        settings.setWidth(WIDTH);
        settings.setHeight(HEIGHT);
        settings.setTitle("Plants vs. Multiverse");
        settings.setVersion("2.0");
        settings.setFullScreenAllowed(true);
        settings.setFullScreenFromStart(true);
        settings.setPreserveResizeRatio(true);
        // All menu and pause controls belong to GardenUI, including ESC.
        settings.setMainMenuEnabled(false);
        settings.setGameMenuEnabled(false);
    }

    @Override
    protected void initGame() {
        javafx.application.Platform.runLater(() -> {
            musicPlaylist = new MusicPlaylist(getPrimaryStage(),
                    getSettings().globalMusicVolumeProperty(), getSettings().isPauseMusicWhenMinimized());
            musicPlaylist.playNext();
        });
        getGameScene().setBackgroundColor(Color.web("#1d2c24"));

        hoverHighlight = new Polygon();
        hoverHighlight.setMouseTransparent(true);
        hoverHighlight.setStrokeWidth(2);
        hoverHighlight.setVisible(false);
        getGameScene().addUINode(hoverHighlight);
        ui = new GardenUI(plantas, plant -> {
            if (state == State.PLAYING) selectPlant(plant);
        }, () -> {
            if (state == State.PLAYING && popupsAbertos.isEmpty()) selectPortal(!portalSelected);
        }, this::startGame, this::showMenu, this::togglePause, () -> {
            if (musicPlaylist != null) musicPlaylist.playNext();
        },
                () -> javafx.application.Platform.exit());
        getGameScene().addUINode(ui.root);
        gardenTransition = new GardenTransition(getGameScene().getContentRoot());
        getPrimaryStage().setFullScreenExitKeyCombination(javafx.scene.input.KeyCombination.NO_MATCH);
        getPrimaryStage().setFullScreenExitHint("");
        getPrimaryStage().addEventHandler(WindowEvent.WINDOW_HIDDEN, event -> pararEfeitosDosMemes());
        getPrimaryStage().focusedProperty().addListener((_, _, focused) -> {
            if (!focused && state == State.PLAYING) pauseGame();
        });

        showMenu();
    }

    @Override
    protected void initInput() {
        getInput().addAction(new UserAction("Confirmar") {
            @Override
            protected void onActionBegin() {
                if (state == State.MENU || state == State.GAME_OVER) {
                    startGame();
                } else if (state == State.PAUSED) {
                    resumeGame();
                }
            }
        }, KeyCode.ENTER);

        getInput().addAction(new UserAction("Menu") {
            @Override
            protected void onActionBegin() {
                if (state == State.GAME_OVER) showMenu();
                else togglePause();
            }
        }, KeyCode.M);

        getInput().addAction(new UserAction("Pausar ou continuar") {
            @Override
            protected void onActionBegin() {
                if (portalSelected) selectPortal(false);
                else togglePause();
            }
        }, KeyCode.ESCAPE);

        getInput().addAction(new UserAction("Pausa rápida") {
            @Override
            protected void onActionBegin() { togglePause(); }
        }, KeyCode.P);

        KeyCode[] atalhos = { KeyCode.DIGIT1, KeyCode.DIGIT2, KeyCode.DIGIT3,
                KeyCode.DIGIT4, KeyCode.DIGIT5, KeyCode.DIGIT6,
                KeyCode.DIGIT7, KeyCode.DIGIT8, KeyCode.DIGIT9 };
        for (int i = 0; i < Math.min(plantas.size(), atalhos.length); i++) {
            bindPlantSelection(plantas.get(i), atalhos[i]);
        }

        getInput().addAction(new UserAction("Clique") {
            @Override
            protected void onActionBegin() {
                handleClick();
            }
        }, MouseButton.PRIMARY);
    }

    private void bindPlantSelection(Planta plant, KeyCode key) {
        getInput().addAction(new UserAction("Selecionar " + plant.getClass().getName()) {
            @Override
            protected void onActionBegin() {
                if (state == State.PLAYING) {
                    selectPlant(plant);
                }
            }
        }, key);
    }

    private void selectPlant(Planta plant) {
        if (!plantas.contains(plant)) return;
        plantaSelecionada = plant;
        selectPortal(false);
    }

    private void selectPortal(boolean active) {
        if (active && !portalSelected) play("portal-ready.wav");
        portalSelected = active;
        if (active && portalCursor == null) portalCursor = PlantPortal.createCursor();
        getPrimaryStage().getScene().setCursor(active ? portalCursor : Cursor.DEFAULT);
        ui.showPortalSelected(active);
        if (!active) ui.showSelectedPlant(plantaSelecionada);
    }

    private void handleClick() {
        if (!popupsAbertos.isEmpty()) return;
        double mx = getInput().getMouseXUI();
        double my = getInput().getMouseYUI();

        if (state != State.PLAYING) {
            return;
        }

        // Seed-tray clicks select a template; they must not collect a sun behind the HUD.
        if (my < 100) return;

        if (portalSelected) {
            Plant target = portalTarget(mx, my);
            if (target != null) openPortal(target);
            return;
        }

        if (tryCollectSun(mx, my)) {
            return;
        }

        tryPlant(mx, my);
    }

    private Plant portalTarget(double mx, double my) {
        for (int row = ROWS - 1; row >= 0; row--) {
            double groundY = BoardProjection.chao(row);
            double scale = BoardProjection.scaleAt(groundY);
            for (Plant plant : plantGrid[row]) {
                if (plant == null || plant.portal != null) continue;
                double width = plant.definicao.getLargura();
                var foot = BoardProjection.screen(plant.entity.getX() + width / 2, groundY);
                if (Math.abs(mx - foot.getX()) <= width * scale / 2
                        && my >= foot.getY() - plant.definicao.getAltura() * scale
                        && my <= foot.getY()) return plant;
            }
        }
        var ground = BoardProjection.world(mx, my);
        int row = (int) Math.floor((ground.getY() - GRID_Y) / CELL_H);
        int col = (int) Math.floor((ground.getX() - GRID_X) / CELL_W);
        if (row < 0 || row >= ROWS || col < 0 || col >= COLS) return null;
        Plant plant = plantGrid[row][col];
        return plant != null && plant.portal == null ? plant : null;
    }

    private void openPortal(Plant plant) {
        double width = plant.definicao.getLargura();
        double height = plant.definicao.getAltura();
        var ring = new PlantPortal.Ring(width, height);
        plant.portalEntity = entityBuilder().at(plant.entity.getX(), plant.entity.getY())
                .view(ring).buildAndAttach();
        BoardProjection.place(plant.portalEntity, width, height, plant.row, 0);
        plant.portalEntity.setZIndex(plant.row * 10 + 1);
        var art = plant.entity.getViewComponent().getChildren().getLast();
        plant.portal = new PlantPortal(ring, art, width, height);
        play("portal-open.wav");
        selectPortal(false);
    }

    private boolean tryCollectSun(double mx, double my) {
        for (Sun s : new ArrayList<>(suns)) {
            Entity e = s.entity;
            double cx = e.getX() + 27;
            double cy = e.getY() + 27;
            double dx = mx - cx;
            double dy = my - cy;

            if (dx * dx + dy * dy <= 42 * 42) {
                sun += s.amount;
                play("sun-pick.wav");
                removeSun(s);
                updateInterface();
                return true;
            }
        }
        return false;
    }

    private void tryPlant(double mx, double my) {
        var ground = BoardProjection.world(mx, my);
        mx = ground.getX();
        my = ground.getY();
        int col = (int) Math.floor((mx - GRID_X) / CELL_W);
        int row = (int) Math.floor((my - GRID_Y) / CELL_H);

        if (row < 0 || row >= ROWS || col < 0 || col >= COLS) {
            return;
        }

        Planta def = plantaSelecionada;
        if (hasPlant[row][col] || sun < def.getCustoSol()) {
            return;
        }

        plantAt(row, col, def);
        sun -= def.getCustoSol();
        play("seed-plant.wav");
        updateInterface();
    }

    private void showMenu() {
        if (musicPlaylist != null) musicPlaylist.resumePlaylist();
        if (gardenTransition != null) gardenTransition.cancel();
        ui.root.setDisable(false);
        state = State.MENU;
        clearWorld();

        hoverHighlight.setVisible(false);
        drawLawn();
        ui.showMenu();
    }

    private void togglePause() {
        if (state == State.PLAYING) pauseGame();
        else if (state == State.PAUSED) resumeGame();
    }

    private void pauseGame() {
        if (state != State.PLAYING) return;
        if (portalSelected) selectPortal(false);
        state = State.PAUSED;
        hoverHighlight.setVisible(false);
        ui.showPause();
    }

    private void resumeGame() {
        if (state != State.PAUSED) return;
        ui.hidePause();
        state = State.PLAYING;
    }

    private void startGame() {
        if (ui == null || (state != State.MENU && state != State.GAME_OVER)) return;
        if (musicPlaylist != null) musicPlaylist.resumePlaylist();
        state = State.ENTERING_GARDEN;
        hoverHighlight.setVisible(false);
        ui.root.setDisable(true);
        gardenTransition.play(this::prepareGame, () -> {
            ui.root.setDisable(false);
            state = State.PLAYING;
            if (!getPrimaryStage().isFocused()) pauseGame();
        });
    }

    private void prepareGame() {
        clearWorld();

        sun = 150;
        score = 0;
        lives = 3;
        elapsed = 0;
        spawnProgress = 0;
        sunTimer = 0;

        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                hasPlant[row][col] = false;
                plantGrid[row][col] = null;
                shootTimers[row][col] = 0;
            }
        }

        ui.showGame();
        selectPlant(plantaPadrao);

        drawLawn();
        updateInterface();
    }

    private void drawLawn() {
        entityBuilder()
                .view(new LawnView(false))
                .zIndex(-100)
                .buildAndAttach();
    }

    private void clearWorld() {
        if (portalSelected) selectPortal(false);
        for (Entity e : new ArrayList<>(getGameWorld().getEntities())) {
            getGameWorld().removeEntity(e);
        }
        zombies.clear();
        spawnsAteMichaelJackson = LIMITE_PRIMEIRA_APARICAO_MICHAEL_JACKSON;
        projeteis.clear();
        suns.clear();
        explosoes.clear();
        for (Node popup : popupsAbertos) getGameScene().removeUINode(popup);
        popupsAbertos.clear();
        grupoDeMemesAberto = null;
        pararEfeitosDosMemes();

        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                hasPlant[row][col] = false;
                plantGrid[row][col] = null;
            }
        }
    }

    private void tocarProximoSomDosMemes(Iterator<String> sons) {
        pararSomDosMemes();
        while (sons.hasNext()) {
            String ficheiro = sons.next();
            var recurso = GardenDefenseApp.class.getResource("/assets/sounds/" + ficheiro);
            if (recurso == null) {
                LOG.warning("Som dos memes em falta: " + ficheiro);
                continue;
            }
            try {
                Media media = new Media(recurso.toExternalForm());
                MediaPlayer leitor = new MediaPlayer(media);
                somDosMemes = leitor;
                leitor.volumeProperty().bind(getSettings().globalSoundVolumeProperty());
                Runnable avancar = () -> {
                    if (somDosMemes != leitor) return;
                    tocarProximoSomDosMemes(sons);
                };
                leitor.setCycleCount(MediaPlayer.INDEFINITE);
                leitor.setOnError(avancar);
                media.setOnError(avancar);
                if (leitor.getError() != null) throw leitor.getError();
                if (media.getError() != null) throw media.getError();
                leitor.play();
                return;
            } catch (MediaException | IllegalArgumentException erro) {
                LOG.log(Level.WARNING, "Não foi possível tocar " + ficheiro, erro);
                pararSomDosMemes();
            }
        }
    }

    private void pararSomDosMemes() {
        if (somDosMemes == null) return;
        MediaPlayer leitor = somDosMemes;
        somDosMemes = null;
        leitor.volumeProperty().unbind();
        leitor.dispose();
    }

    private void pararEfeitosDosMemes() {
        movimentoDosMemes.stop();
        movimentoDosMemes.getKeyFrames().clear();
        pararSomDosMemes();
    }

    private void fecharPopup(Group caixa) {
        getGameScene().removeUINode(caixa);
        popupsAbertos.remove(caixa);
        if (grupoDeMemesAberto == caixa) {
            grupoDeMemesAberto = null;
            pararEfeitosDosMemes();
        }
    }

    private void plantAt(int row, int col, Planta def) {
        double x = GRID_X + col * CELL_W + CELL_W / 2 - def.getLargura() / 2;
        double y = GRID_Y + row * CELL_H + CELL_H / 2 - def.getAltura() / 2;

        var view = def.criarVista();
        Entity plant = entityBuilder()
                .at(x, y)
                .view(groundShadow(def.getLargura(), def.getAltura()))
                .view(view)
                .buildAndAttach();

        plantGrid[row][col] = new Plant(def, plant, row, col,
                view instanceof VistaAnimada animation ? animation : null);
        shootTimers[row][col] = 0;
        hasPlant[row][col] = true;
        BoardProjection.place(plant, def.getLargura(), def.getAltura(), row, 0);
    }

    private javafx.scene.shape.Ellipse groundShadow(double width, double height) {
        var shadow = new javafx.scene.shape.Ellipse(width / 2 + 5, height - 3, width * 0.48, 7);
        shadow.setFill(Color.rgb(34, 49, 24, 0.24));
        shadow.setMouseTransparent(true);
        return shadow;
    }

    @Override
    protected void onUpdate(double tpf) {
        if (ui == null) return;
        if (state != State.PLAYING) {
            return;
        }

        elapsed += tpf;
        updateInterface();

        updateHover();

        spawnProgress += tpf * zombieSpawnRate();
        if (spawnProgress >= 1) {
            spawnProgress %= 1;
            spawnZombie();
        }

        sunTimer += tpf;
        if (sunTimer >= 5.0) {
            sunTimer = 0;
            spawnSun();
        }

        updatePlants(tpf);
        updateProjeteis(tpf);
        updateExplosoes(tpf);
        updateZombies(tpf);
        if (state != State.PLAYING) return;
        updateSuns(tpf);
        checkProjeteis();
    }

    private double zombieSpawnRate() {
        double progress = Math.min(1, elapsed / SEGUNDOS_ATE_RITMO_MAX);
        return ZOMBIES_POR_SEGUNDO_INICIO
                + (ZOMBIES_POR_SEGUNDO_MAX - ZOMBIES_POR_SEGUNDO_INICIO) * progress * progress;
    }

    private double zombieSpeed(Zombie def) {
        return def.getVelocidade() + Math.min(25, elapsed * 0.3);
    }

    private int zombieHp(Zombie def) {
        return def.getVidaMax() + (int) (elapsed / 45);
    }

    private void updateHover() {
        if (portalSelected) {
            Plant target = portalTarget(getInput().getMouseXUI(), getInput().getMouseYUI());
            hoverHighlight.setVisible(target != null);
            if (target != null) {
                BoardProjection.cell(hoverHighlight, target.row, target.col);
                hoverHighlight.setStroke(Color.web("#53d9ff"));
                hoverHighlight.setFill(Color.web("#53d9ff30"));
            }
            return;
        }
        var ground = BoardProjection.world(getInput().getMouseXUI(), getInput().getMouseYUI());
        int col = (int) Math.floor((ground.getX() - GRID_X) / CELL_W);
        int row = (int) Math.floor((ground.getY() - GRID_Y) / CELL_H);
        if (row < 0 || row >= ROWS || col < 0 || col >= COLS) {
            hoverHighlight.setVisible(false);
            return;
        }
        BoardProjection.cell(hoverHighlight, row, col);
        boolean available = !hasPlant[row][col] && sun >= plantaSelecionada.getCustoSol();
        hoverHighlight.setStroke(Color.web(available ? "#f2e59b" : "#b86d4e"));
        hoverHighlight.setFill(Color.web(available ? "#f2e59b30" : "#b86d4e25"));
        hoverHighlight.setVisible(true);
    }

    private void updatePlants(double tpf) {
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                Plant plant = plantGrid[row][col];
                if (plant == null) {
                    continue;
                }
                if (plant.portal != null) {
                    if (plant.portal.advance(tpf)) {
                        getGameWorld().removeEntity(plant.portalEntity);
                        removePlant(plant);
                    }
                    continue;
                }
                boolean burstInProgress = plant.burstShotsRemaining > 0;
                if (plant.animation != null) {
                    plant.animation.advance(tpf);
                }
                updateSunProduction(plant, tpf);
                if (burstInProgress) {
                    updateBurst(plant, tpf);
                    continue;
                }
                if (plant.burstShotsRemaining > 0) {
                    continue;
                }
                if (plant.definicao.getAlcanceCorpoACorpo() > 0) {
                    updateMelee(plant, tpf);
                    continue;
                }
                if (!plant.definicao.podeDisparar()) {
                    continue;
                }

                shootTimers[row][col] += tpf;
                if (plant.shotWindup >= 0) {
                    plant.shotWindup -= tpf;
                    if (plant.shotWindup <= 0) {
                        startBurst(plant, Math.max(0, -plant.shotWindup));
                        plant.shotWindup = -1;
                    }
                }
                if (!plant.preparingShot && plant.shotWindup < 0 && plant.burstShotsRemaining == 0
                        && shootTimers[row][col] >= plant.definicao.getIntervaloTiro() + plant.extraShotCooldown
                        && hasShotTarget(plant)) {
                    shootTimers[row][col] = 0;
                    plant.extraShotCooldown = 0;
                    if (plant.animation != null && plant.animation.getMomentoDisparo() >= 0) {
                        plant.preparingShot = true;
                        plant.animation.atacar(age -> {
                            plant.preparingShot = false;
                            startBurst(plant, age);
                        });
                    } else {
                        if (plant.animation != null) plant.animation.atacar();
                        if (plant.definicao.getAtrasoDisparo() > 0) plant.shotWindup = plant.definicao.getAtrasoDisparo();
                        else startBurst(plant, 0);
                    }
                }
            }
        }
    }

    private void startBurst(Plant plant, double birthAge) {
        shoot(plant, birthAge);
        plant.burstShotsRemaining = Math.max(0, plant.definicao.getTirosPorRajada() - 1);
        if (plant.burstShotsRemaining > 0) {
            plant.burstShotTimer = Math.max(0, plant.definicao.getIntervaloEntreTiros());
            updateBurst(plant, birthAge);
        }
    }

    private void updateBurst(Plant plant, double seconds) {
        plant.burstShotTimer -= seconds;
        while (plant.burstShotsRemaining > 0 && plant.burstShotTimer <= 0) {
            shoot(plant, -plant.burstShotTimer);
            plant.burstShotsRemaining--;
            plant.burstShotTimer += Math.max(0, plant.definicao.getIntervaloEntreTiros());
        }
        if (plant.burstShotsRemaining == 0) {
            shootTimers[plant.row][plant.col] = 0;
        }
    }

    private void updateMelee(Plant plant, double tpf) {
        double interval = plant.definicao.getIntervaloTiro();
        shootTimers[plant.row][plant.col] = Math.min(interval, shootTimers[plant.row][plant.col] + tpf);
        if (plant.attackTarget != null) {
            plant.impactTimer -= tpf;
            if (plant.impactTimer <= 0) finishMelee(plant);
        }
        if (plant.attackTarget == null && shootTimers[plant.row][plant.col] >= interval) {
            ActiveZombie target = null;
            for (ActiveZombie zombie : zombies) {
                if (inMeleeRange(plant, zombie)
                        && (target == null || zombie.entity.getX() < target.entity.getX())) target = zombie;
            }
            if (target != null) {
                shootTimers[plant.row][plant.col] = 0;
                plant.attackTarget = target;
                plant.impactTimer = plant.definicao.getAtrasoImpacto();
                if (plant.animation != null) plant.animation.atacar();
                playAttackSound(plant);
                if (plant.impactTimer <= 0) finishMelee(plant);
            }
        }
    }

    private boolean inMeleeRange(Plant plant, ActiveZombie zombie) {
        if (zombie.row != plant.row) return false;
        double plantRight = plant.entity.getX() + plant.definicao.getLargura();
        double zombieCenter = zombie.entity.getX() + zombie.definicao.getLargura() / 2;
        return zombieCenter >= plant.entity.getX() + plant.definicao.getLargura() / 2
                && zombie.entity.getX() - plantRight <= plant.definicao.getAlcanceCorpoACorpo();
    }

    private void finishMelee(Plant plant) {
        ActiveZombie target = plant.attackTarget;
        plant.attackTarget = null;
        // A swing can miss if the target leaves reach or another plant defeats it.
        if (zombies.contains(target) && inMeleeRange(plant, target)) damageZombie(target, plant.definicao.getDano());
    }

    private boolean hasZombieInRow(int row) {
        for (ActiveZombie zombie : zombies) {
            if (zombie.row == row) {
                return true;
            }
        }
        return false;
    }

    private boolean hasShotTarget(Plant plant) {
        return plant.definicao.usaTrajetoriaEmArco() ? findArcTarget(plant) != null : hasZombieInRow(plant.row);
    }

    private ActiveZombie findArcTarget(Plant plant) {
        ActiveZombie nearest = null;
        double nearestX = Double.POSITIVE_INFINITY;
        double plantX = plant.entity.getX();
        for (ActiveZombie zombie : zombies) {
            double center = zombie.entity.getX() + zombie.definicao.getLargura() / 2;
            if (zombie.row == plant.row && center >= plantX && center < nearestX) {
                nearest = zombie;
                nearestX = center;
            }
        }
        return nearest;
    }

    private void shoot(Plant plant, double birthAge) {
        ActiveZombie target = plant.definicao.usaTrajetoriaEmArco() ? findArcTarget(plant) : null;
        if (plant.definicao.usaTrajetoriaEmArco() && target == null) return;
        Entity e = plant.entity;
        var muzzle = plant.animation == null ? null : plant.animation.getSaidaProjetil();
        double x = e.getX() + (muzzle == null ? plant.definicao.getSaidaProjetilX() : muzzle.getX()) - PROJECTILE_SIZE / 2.0;
        double y = GRID_Y + plant.row * CELL_H + CELL_H / 2 - PROJECTILE_SIZE / 2.0;
        var view = plant.definicao.criarVistaProjetil(PROJECTILE_SIZE);

        Entity bullet = entityBuilder()
                .at(x, y)
                .viewWithBBox(view)
                .buildAndAttach();

        double lift = muzzle == null ? plant.definicao.getAlturaProjetil()
                : plant.definicao.getAltura() - muzzle.getY() - PROJECTILE_SIZE / 2.0;
        int damage = target == null ? plant.definicao.getDano() : plant.definicao.getDanoProjetil(target.maxHp);
        Bullet shot = new Bullet(bullet, plant.row, plant.definicao.getVelocidadeProjetil(),
                damage, lift, view instanceof VistaAnimada animation ? animation : null, birthAge);
        if (target != null) {
            shot.arc = new ArcFlight(target, x, shot.velocidade, lift);
            plant.extraShotCooldown = shot.arc.extraCooldown();
            if (plant.animation != null) plant.animation.prolongarRecarga(plant.extraShotCooldown);
        }
        projeteis.add(shot);
        BoardProjection.place(bullet, PROJECTILE_SIZE, PROJECTILE_SIZE, plant.row, lift);
        playAttackSound(plant);
    }

    private void playAttackSound(Plant plant) {
        String sound = plant.definicao.getSomAtaque();
        if (sound != null) play(sound);
    }

    private void lancarProjetil(javafx.scene.Node view, int linha, double velocidade, int dano,
                                double lift, double tamanho, int direcao, double x, double y) {
        Entity entity = entityBuilder()
                .at(x, y)
                .viewWithBBox(view)
                .buildAndAttach();

        projeteis.add(new Projetil(entity, linha, dano, velocidade, lift, tamanho, direcao,
                view instanceof pt.escola.gardendefense.personagens.zombies.SpriteSheetView sprite
                        ? seconds -> sprite.advance(seconds) : null));
        BoardProjection.place(entity, tamanho, tamanho, linha, lift);
    }

    private void updateProjeteis(double tpf) {
        for (Projetil projetil : new ArrayList<>(projeteis)) {
            double step = tpf;
            if (projetil instanceof Bullet bullet && bullet.firstStep >= 0) {
                step = Math.min(tpf, bullet.firstStep);
                bullet.firstStep = -1;
            }
            projetil.animar(step);
            if (projetil instanceof Bullet bullet && bullet.arc != null) {
                updateArc(bullet, step);
                continue;
            }
            projetil.entity.setX(projetil.entity.getX() + projetil.direcao * projetil.velocidade * step);
            BoardProjection.place(projetil.entity, projetil.tamanho, projetil.tamanho,
                    projetil.linha, projetil.lift);
            if (projetil.entity.getX() > WIDTH || projetil.entity.getX() + projetil.tamanho < 0) {
                removerProjetil(projetil);
            }
        }
    }

    private void updateArc(Bullet bullet, double step) {
        ArcFlight arc = bullet.arc;
        arc.elapsed += step;
        double progress = Math.min(1, arc.elapsed / arc.duration);
        double landingLift = arc.target.definicao.getAltura() * 0.55;
        double lift = bullet.lift + (landingLift - bullet.lift) * progress
                + 92 * 4 * progress * (1 - progress);
        bullet.entity.setX(arc.startX + (arc.targetX() - arc.startX) * progress);
        arc.altura = lift;
        BoardProjection.place(bullet.entity, bullet.tamanho, bullet.tamanho, bullet.linha, lift);
    }

    private void spawnZombie() {
        Zombie molde = sortearZombie();
        if (molde == null) {
            return;
        }
        Zombie def = CatalogoZombies.novaInstancia(molde);
        double x = WIDTH - def.getLargura();

        Node view = def.criarVista();
        // Ajusta a silhueta à volta dos pés e preserva as dimensões da colisão.
        view.getTransforms().add(new Scale(ZOMBIE_SPRITE_SCALE_X, ZOMBIE_SPRITE_SCALE_Y,
                def.getLargura() / 2, def.getAltura()));
        Entity zombieEntity = entityBuilder()
                .at(x, 0)
                .viewWithBBox(view)
                .build();

        int primeiraFila = random.nextInt(ROWS);
        for (int i = 0; i < ROWS; i++) {
            int row = (primeiraFila + i) % ROWS;
            zombieEntity.setY(GRID_Y + row * CELL_H + CELL_H / 2 - def.getAltura() / 2);
            BoardProjection.place(zombieEntity, def.getLargura(), def.getAltura(), row, 0);
            Bounds entrada = zombieEntity.getViewComponent().getParent().getBoundsInParent();
            boolean ocupada = zombies.stream().anyMatch(zombie -> entrada.intersects(
                    zombie.entity.getViewComponent().getParent().getBoundsInParent()));
            if (ocupada) continue;

            getGameWorld().addEntity(zombieEntity);
            zombies.add(new ActiveZombie(def, zombieEntity, row, zombieHp(def), zombieSpeed(def), view));
            if (spawnsAteMichaelJackson > 0) {
                spawnsAteMichaelJackson = def instanceof ZombieMJackson ? 0 : spawnsAteMichaelJackson - 1;
            }
            return;
        }
    }

    /** Garante a primeira aparição do Michael Jackson e usa os pesos nos restantes sorteios. */
    private Zombie sortearZombie() {
        if (spawnsAteMichaelJackson == 1) {
            for (Zombie molde : moldesZombies) {
                if (molde instanceof ZombieMJackson && molde.getPesoSpawn() > 0) return molde;
            }
        }

        int total = 0;
        for (Zombie molde : moldesZombies) {
            total += Math.max(0, molde.getPesoSpawn());
        }
        if (total <= 0) {
            return null;
        }

        int sorteio = random.nextInt(total);
        for (Zombie molde : moldesZombies) {
            sorteio -= Math.max(0, molde.getPesoSpawn());
            if (sorteio < 0) {
                return molde;
            }
        }
        return moldesZombies.getLast();
    }

    private void updateZombies(double tpf) {
        for (ActiveZombie zombie : new ArrayList<>(zombies)) {
            if (!zombies.contains(zombie)) {
                continue;
            }
            zombie.tempoEsquivaAliada = Math.max(0, zombie.tempoEsquivaAliada - tpf);
            zombie.movimentoEspecial = false;
            zombie.alturaMovimento = 0;
            // Habilidade especial do tipo; pode mudar a linha, a vida, a velocidade, etc.
            zombie.definicao.atualizar(new ContextoDoZombie(zombie), tpf);
            if (!zombies.contains(zombie)) {
                continue;
            }

            Entity e = zombie.entity;
            Plant blocking = zombie.movimentoEspecial ? null : findBlockingPlant(zombie);
            if (zombie.animation != null) {
                zombie.animation.advance(tpf, blocking == null);
            }

            dispararSeTiverArma(zombie, tpf);

            if (blocking != null) {
                blocking.hp -= zombie.definicao.getDanoPorSegundo() * tpf;
                if (blocking.hp <= 0) {
                    removePlant(blocking);
                }
            } else if (!zombie.movimentoEspecial) {
                e.setX(e.getX() - zombie.speed * tpf);
            }

            BoardProjection.place(e, zombie.definicao.getLargura(), zombie.definicao.getAltura(),
                    zombie.row, zombie.alturaMovimento, zombie.inclinacaoAtual());
            if (e.getX() < GRID_X - 20) {
                lives--;
                removeZombie(zombie);
                updateInterface();

                if (lives <= 0) {
                    endGame();
                    return;
                }
            }
        }
    }

    private void updateExplosoes(double tpf) {
        var iterator = explosoes.iterator();
        while (iterator.hasNext()) {
            var explosao = iterator.next();
            if (!explosao.vista().avancar(tpf)) {
                getGameWorld().removeEntity(explosao.entidade());
                iterator.remove();
            }
        }
    }

    /** Dispara a arma declarada em Zombie.getArma() quando há planta na frente. */
    private void dispararSeTiverArma(ActiveZombie zombie, double tpf) {
        ProjetilConfig arma = zombie.definicao.getArma();
        if (arma == null) {
            return;
        }
        if (!plantaAFrente(zombie)) {
            zombie.shootTimer = 0;
            return;
        }

        zombie.shootTimer += tpf;
        if (zombie.shootTimer < arma.intervalo()) {
            return;
        }
        zombie.shootTimer = 0;

        disparar(zombie, arma, zombie.row);
    }

    private void disparar(ActiveZombie zombie, ProjetilConfig arma, int linha) {
        Entity e = zombie.entity;
        double y = e.getY() + (zombie.definicao.getAltura() - arma.tamanho()) / 2;
        lancarProjetil(zombie.definicao.criarVistaProjetil(arma.tamanho()), linha,
                arma.velocidade(), arma.dano(), arma.lift(), arma.tamanho(), -1, e.getX(), y);
        zombie.definicao.aoDisparar();
    }

    /** Verdadeiro se a linha do zombie tem uma planta ainda à sua esquerda. */
    private boolean plantaAFrente(ActiveZombie zombie) {
        for (int col = 0; col < COLS; col++) {
            Plant plant = plantGrid[zombie.row][col];
            if (plant != null && plant.portal == null && plant.entity.getX() < zombie.entity.getX()) {
                return true;
            }
        }
        return false;
    }

    /** Contexto entregue a Zombie.atualizar(): o mundo à volta do próprio zombie. */
    private final class ContextoDoZombie implements ContextoZombie {
        private final ActiveZombie zombie;

        private ContextoDoZombie(ActiveZombie zombie) {
            this.zombie = zombie;
        }

        @Override
        public Entity entidade() {
            return zombie.entity;
        }

        @Override
        public int linha() {
            return zombie.row;
        }

        @Override
        public boolean mudarLinha(int linha) {
            if (linha < 0 || linha >= ROWS) {
                return false;
            }
            if (linha == zombie.row) {
                return true;
            }
            zombie.row = linha;
            BoardProjection.place(zombie.entity, zombie.definicao.getLargura(),
                    zombie.definicao.getAltura(), linha, zombie.alturaMovimento, zombie.inclinacaoAtual());
            return true;
        }

        @Override
        public double velocidade() {
            return zombie.speed;
        }

        @Override
        public void velocidade(double pxPorSegundo) {
            zombie.speed = pxPorSegundo;
        }

        @Override
        public void moverPara(double x, double altura) {
            zombie.entity.setX(x);
            zombie.alturaMovimento = altura;
            zombie.movimentoEspecial = true;
        }

        @Override
        public double vida() {
            return zombie.hp;
        }

        @Override
        public void vida(double vida) {
            zombie.hp = (int) Math.ceil(vida);
            if (zombie.hp <= 0 && zombies.contains(zombie)) {
                removeZombie(zombie);
                score += 10;
                updateInterface();
            }
        }

        @Override
        public List<Projetil> projeteisInimigos() {
            List<Projetil> proximos = new ArrayList<>();
            double frenteDoZombie = zombie.entity.getX();
            for (Projetil projetil : projeteis) {
                if (projetil.paraDireita() && projetil.linha == zombie.row
                        && projetil.entity.getX() < frenteDoZombie) {
                    proximos.add(projetil);
                }
            }
            return List.copyOf(proximos);
        }

        @Override
        public void esquivarAliadosAtras(Projetil projetil, int raioLinhas, int colunas, double duracao, double angulo) {
            double centro = zombie.centroX();
            double alcance = colunas * CELL_W;
            for (ActiveZombie aliado : zombies) {
                double distanciaAtras = aliado.centroX() - centro;
                if (distanciaAtras <= 0 || distanciaAtras > alcance || Math.abs(aliado.row - zombie.row) > raioLinhas) {
                    continue;
                }

                aliado.tempoEsquivaAliada = duracao;
                aliado.duracaoEsquivaAliada = duracao;
                aliado.anguloEsquivaAliada = angulo;
                if (aliado.row == projetil.linha) {
                    // O tiro que ativou o especial pode demorar a chegar ao fim da formação.
                    projetil.registarDesvio(aliado.entity);
                }
            }
        }

        @Override
        public List<AlvoPlanta> plantasNaLinha() {
            List<AlvoPlanta> alvos = new ArrayList<>();
            for (int col = 0; col < COLS; col++) {
                Plant plant = plantGrid[zombie.row][col];
                if (plant != null && plant.portal == null) {
                    alvos.add(alvoDe(plant));
                }
            }
            return List.copyOf(alvos);
        }

        @Override
        public List<AlvoPlanta> plantasNaArea(int raioLinhas, int raioColunas) {
            List<AlvoPlanta> alvos = new ArrayList<>();
            int col = colunaDoZombie();
            int linhaInicial = Math.max(0, zombie.row - raioLinhas);
            int linhaFinal = Math.min(ROWS - 1, zombie.row + raioLinhas);
            int colInicial = Math.max(0, col - raioColunas);
            int colFinal = Math.min(COLS - 1, col + raioColunas);

            for (int linha = linhaInicial; linha <= linhaFinal; linha++) {
                for (int c = colInicial; c <= colFinal; c++) {
                    Plant plant = plantGrid[linha][c];
                    if (plant != null && plant.portal == null) {
                        alvos.add(alvoDe(plant));
                    }
                }
            }
            return List.copyOf(alvos);
        }

        /** Coluna lógica do tabuleiro onde o zombie está de pé. */
        private int colunaDoZombie() {
            double centro = zombie.entity.getX() + zombie.definicao.getLargura() / 2;
            int col = (int) Math.floor((centro - GRID_X) / CELL_W);
            return Math.max(0, Math.min(COLS - 1, col));
        }

        @Override
        public void ondaDeChoque(double raioMax, double duracao) {
            double groundY = BoardProjection.chao(zombie.row);
            double centroX = zombie.entity.getX() + zombie.definicao.getLargura() / 2;
            Point2D ecrã = BoardProjection.screen(centroX, groundY);
            double escala = BoardProjection.scaleAt(groundY);

            Circle anel = new Circle(0);
            anel.setFill(null);
            anel.setStroke(Color.web("#ffb347"));
            anel.setStrokeWidth(8);

            Entity efeito = entityBuilder()
                    .at(ecrã.getX(), ecrã.getY())
                    .view(anel)
                    .zIndex(1000)
                    .buildAndAttach();

            Timeline onda = new Timeline(
                    new KeyFrame(Duration.ZERO,
                            new KeyValue(anel.radiusProperty(), 0),
                            new KeyValue(anel.opacityProperty(), 1)),
                    new KeyFrame(Duration.seconds(Math.max(0.05, duracao)),
                            new KeyValue(anel.radiusProperty(), raioMax * escala),
                            new KeyValue(anel.opacityProperty(), 0)));
            onda.setOnFinished(ev -> getGameWorld().removeEntity(efeito));
            onda.play();
        }

        @Override
        public void explosao() {
            double groundY = BoardProjection.chao(zombie.row);
            Point2D impacto = BoardProjection.screen(zombie.centroX(), groundY);
            var vista = new ExplosaoRezeView(BoardProjection.scaleAt(groundY));
            var entidade = entityBuilder().at(impacto.getX(), impacto.getY()).view(vista)
                    .zIndex(1000).buildAndAttach();
            explosoes.add(new ExplosaoAtiva(entidade, vista));
        }

        @Override
        public int bloquearProjeteis(double raioMax) {
            int bloqueados = 0;
            double centroX = zombie.entity.getX() + zombie.definicao.getLargura() / 2;
            double raio2 = raioMax * raioMax;

            for (Projetil projetil : new ArrayList<>(projeteis)) {
                double dx = projetil.entity.getX() + projetil.tamanho / 2 - centroX;
                if (dx * dx <= raio2 && bloquearProjetil(projetil)) bloqueados++;
            }
            return bloqueados;
        }

        @Override
        public boolean bloquearProjetil(Projetil projetil) {
            if (!projetil.paraDireita() || projetil.linha != zombie.row || !projeteis.contains(projetil)) {
                return false;
            }
            removerProjetil(projetil);
            return true;
        }

        @Override
        public void popup(String textura, double largura, double altura) {
            // Posição aleatória, com margem para a moldura e o botão ✕ ficarem no ecrã.
            double margem = 28;
            double x = margem + random.nextDouble() * Math.max(1, WIDTH - largura - 2 * margem);
            double y = margem + random.nextDouble() * Math.max(1, HEIGHT - altura - 2 * margem);

            Rectangle fundo = new Rectangle(WIDTH, HEIGHT, Color.rgb(0, 0, 0, 0.55));
            Group caixa = new Group(fundo);
            Group janela = criarJanelaPopup(texture(textura, largura, altura), x, y, largura, altura);
            adicionarBotaoFechar(janela, x + largura + 2, y - 2, () -> fecharPopup(caixa));
            caixa.getChildren().add(janela);
            abrirPopup(caixa);
        }

        private Group criarJanelaPopup(Node img, double x, double y, double largura, double altura) {
            img.setTranslateX(x);
            img.setTranslateY(y);

            Rectangle moldura = new Rectangle(largura + 12, altura + 12, Color.web("#1d2c24"));
            moldura.setTranslateX(x - 6);
            moldura.setTranslateY(y - 6);
            moldura.setArcWidth(10);
            moldura.setArcHeight(10);
            moldura.setStroke(Color.web("#f2e59b"));
            moldura.setStrokeWidth(3);

            return new Group(moldura, img);
        }

        @Override
        public void popupsDeMemes(List<String> texturas, List<String> sons) {
            if (grupoDeMemesAberto != null) fecharPopup(grupoDeMemesAberto);
            Rectangle fundo = new Rectangle(WIDTH, HEIGHT, Color.rgb(0, 0, 0, 0.18));
            Group janelas = new Group();
            Group caixa = new Group(fundo, janelas);
            Iterator<String> filaDeSons = sons.iterator();
            List<KeyValue> destinos = new ArrayList<>();
            for (int i = 0; i < texturas.size(); i++) {
                boolean emCima = i < 3;
                double centroX = WIDTH * (emCima ? (i + 0.5) / 3 : (i - 2.5) / 2);
                double centroY = HEIGHT * (emCima ? 0.27 : 0.73);
                centroX += random.nextDouble() * 50 - 25;
                centroY += random.nextDouble() * 44 - 22;

                ImageView imagem = new ImageView(texture(texturas.get(i)).getImage());
                imagem.setPreserveRatio(true);
                imagem.setFitWidth(240);
                imagem.setFitHeight(195);
                double largura = imagem.getLayoutBounds().getWidth();
                double altura = imagem.getLayoutBounds().getHeight();
                double x = centroX - largura / 2;
                double y = centroY - altura / 2;

                Group janela = criarJanelaPopup(imagem, x, y, largura, altura);
                adicionarBotaoFechar(janela, x + largura + 2, y - 2, () -> {
                    janelas.getChildren().remove(janela);
                    if (janelas.getChildren().isEmpty()) fecharPopup(caixa);
                    else tocarProximoSomDosMemes(filaDeSons);
                });
                janelas.getChildren().add(janela);

                Bounds limites = janela.getLayoutBounds();
                double larguraZona = WIDTH / (emCima ? 3.0 : 2.0);
                double esquerdaZona = (emCima ? i : i - 3) * larguraZona;
                double topoZona = emCima ? 0 : HEIGHT / 2.0;
                double dx = i % 2 == 0 ? 56 : -56;
                double dy = emCima ? 38 : -38;
                destinos.add(new KeyValue(janela.translateXProperty(),
                        Math.clamp(dx, esquerdaZona - limites.getMinX(),
                                esquerdaZona + larguraZona - limites.getMaxX()), Interpolator.EASE_BOTH));
                destinos.add(new KeyValue(janela.translateYProperty(),
                        Math.clamp(dy, topoZona - limites.getMinY(),
                                topoZona + HEIGHT / 2.0 - limites.getMaxY()), Interpolator.EASE_BOTH));
            }
            abrirPopup(caixa);
            grupoDeMemesAberto = caixa;
            movimentoDosMemes.getKeyFrames().setAll(
                    new KeyFrame(Duration.seconds(1.6), destinos.toArray(KeyValue[]::new)));
            movimentoDosMemes.setAutoReverse(true);
            movimentoDosMemes.setCycleCount(Timeline.INDEFINITE);
            movimentoDosMemes.playFromStart();
            tocarProximoSomDosMemes(filaDeSons);
        }

        private void adicionarBotaoFechar(Group janela, double cx, double cy, Runnable fechar) {
            Circle fundoX = new Circle(cx, cy, 18, Color.web("#b86d4e"));
            Text letraX = new Text("✕");
            letraX.setFont(Font.font("Arial Black", FontWeight.BOLD, 20));
            letraX.setFill(Color.WHITE);
            letraX.setX(cx - letraX.getLayoutBounds().getWidth() / 2);
            letraX.setY(cy + letraX.getLayoutBounds().getHeight() / 2 - 3);

            Group botaoFechar = new Group(fundoX, letraX);
            botaoFechar.setCursor(Cursor.HAND);

            janela.getChildren().add(botaoFechar);
            botaoFechar.setOnMouseClicked(ev -> {
                fechar.run();
                play("ui-tap.wav");
                ev.consume();
            });
        }

        private void abrirPopup(Group caixa) {
            popupsAbertos.add(caixa);
            getGameScene().addUINode(caixa);
        }

        @Override
        public void tocarSom(String ficheiro) {
            play(ficheiro);
        }

        @Override
        public void danificar(AlvoPlanta alvo, int dano) {
            if (alvo == null || alvo.linha() < 0 || alvo.linha() >= ROWS
                    || alvo.coluna() < 0 || alvo.coluna() >= COLS) {
                return;
            }
            Plant plant = plantGrid[alvo.linha()][alvo.coluna()];
            if (plant == null || plant.portal != null) {
                return;
            }
            plant.hp -= dano;
            if (plant.hp <= 0) {
                removePlant(plant);
            }
        }

        @Override
        public void lancar(ProjetilConfig arma, int linha) {
            if (arma == null || linha < 0 || linha >= ROWS) {
                return;
            }
            disparar(zombie, arma, linha);
        }

        @Override
        public double tempoDecorrido() {
            return elapsed;
        }

        @Override
        public void inclinar(double graus) {
            zombie.inclinacao = graus;
        }
    }

    private AlvoPlanta alvoDe(Plant plant) {
        return new AlvoPlanta(plant.row, plant.col, plant.entity.getX(),
                plant.definicao.getLargura(), plant.definicao.getAltura(),
                plant.hp, plant.definicao.getVidaMax());
    }

    private Plant findBlockingPlant(ActiveZombie zombie) {
        Entity e = zombie.entity;
        double zLeft = e.getX();
        double zRight = e.getX() + zombie.definicao.getLargura();

        for (int col = 0; col < COLS; col++) {
            Plant plant = plantGrid[zombie.row][col];
            if (plant == null || plant.portal != null) {
                continue;
            }

            double pLeft = plant.entity.getX();
            double pRight = pLeft + plant.definicao.getLargura();

            if (zLeft < pRight && zRight > pLeft) {
                return plant;
            }
        }
        return null;
    }

    private void removePlant(Plant plant) {
        getGameWorld().removeEntity(plant.entity);
        plantGrid[plant.row][plant.col] = null;
        hasPlant[plant.row][plant.col] = false;
    }

    private void updateSunProduction(Plant plant, double seconds) {
        int amount = plant.definicao.getSolProduzido();
        if (amount <= 0) return;
        double interval = plant.definicao.getIntervaloProducaoSol();
        if (interval <= 0 || !Double.isFinite(interval)) return;

        plant.sunProductionTimer += seconds;
        if (plant.sunProductionTimer < interval) return;
        plant.sunProductionTimer %= interval;

        Runnable emit = () -> tossProducedSun(plant, amount);
        if (plant.animation == null) emit.run();
        else plant.animation.produzirSol(emit);
    }

    private void tossProducedSun(Plant plant, int amount) {
        double worldX = GRID_X + plant.col * CELL_W + CELL_W * 0.75;
        double worldY = GRID_Y + plant.row * CELL_H + CELL_H * 0.8;
        var landing = BoardProjection.screen(worldX, worldY);
        double x = landing.getX() - 27;
        double y = landing.getY() - 27;
        double startX = x - 12;
        double startY = y - plant.definicao.getAltura() * BoardProjection.scaleAt(worldY) * 0.8;
        Sun produced = createSun(startX, startY, y, amount);
        produced.toss = new SunToss(startX, startY, x);
        produced.entity.setZIndex(100);
    }

    private void spawnSun() {
        double x = GRID_X + random.nextDouble() * (COLS * CELL_W - 40);
        double y = -10;
        double groundY = GRID_Y + random.nextDouble() * (ROWS * CELL_H - 50);
        var landing = BoardProjection.screen(x + 27, groundY + 27);
        x = landing.getX() - 27;
        double targetY = landing.getY() - 27;

        createSun(x, y, targetY, SUN_AMOUNT);
    }

    private Sun createSun(double x, double y, double targetY, int amount) {
        Entity sunEntity = entityBuilder()
                .at(x, y)
                .viewWithBBox(texture("Sun.png", 54, 54))
                .buildAndAttach();

        Sun created = new Sun(sunEntity, targetY, amount);
        suns.add(created);
        return created;
    }

    private void updateSuns(double tpf) {
        for (Sun s : new ArrayList<>(suns)) {
            Entity e = s.entity;

            s.life -= tpf;
            if (s.toss != null) {
                var toss = s.toss;
                double progress = Math.min(1, (Sun.LIFETIME - s.life) / 0.46);
                e.setX(toss.x() + (toss.targetX() - toss.x()) * progress);
                e.setY(toss.y() + (s.targetY - toss.y()) * progress - 80 * progress * (1 - progress));
                if (progress >= 1) s.toss = null;
            } else if (e.getY() < s.targetY) {
                e.setY(Math.min(s.targetY, e.getY() + 45 * tpf));
            }

            if (s.life <= 0) {
                removeSun(s);
            }
        }
    }

    private void checkProjeteis() {
        colisaoProjeteis();
        for (Projetil projetil : new ArrayList<>(projeteis)) {
            if (!projeteis.contains(projetil)) {
                continue;
            }
            if (projetil instanceof Bullet bullet && bullet.arc != null) {
                atingirEmArco(bullet);
            } else if (projetil.paraDireita()) {
                atingirZombie(projetil);
            } else {
                atingirPlanta(projetil);
            }
        }
    }

    /**
     * Projéteis opostos na mesma linha (planta → e zombie ←) que se sobrepõem
     * anulam-se mutuamente: a magia negra do Dr. Doom colide com as ervilhas
     * das plantas e ambos desaparecem.
     */
    private void colisaoProjeteis() {
        for (Projetil a : new ArrayList<>(projeteis)) {
            if (!projeteis.contains(a)) {
                continue;
            }
            for (Projetil b : new ArrayList<>(projeteis)) {
                if (a == b || !projeteis.contains(b)) {
                    continue;
                }
                if (a.colideCom(b)) {
                    removerProjetil(a);
                    removerProjetil(b);
                    break;
                }
            }
        }
    }

    private void atingirZombie(Projetil projetil) {
        Entity b = projetil.entity;

        var alvos = new ArrayList<>(zombies);
        alvos.sort(Comparator.comparingDouble(ActiveZombie::centroX));
        for (ActiveZombie zombie : alvos) {
            if (zombie.row != projetil.linha) {
                continue;
            }

            Entity z = zombie.entity;
            boolean sameRow = Math.abs(b.getY() - (z.getY() + zombie.definicao.getAltura() / 2)) < 30;
            boolean touching = Math.abs(b.getX() - zombie.centroX()) < 32;

            if (sameRow && touching && !desviar(zombie, projetil)) {
                removerProjetil(projetil);
                damageZombie(zombie, projetil.dano);
                return;
            }
        }
    }

    private void atingirEmArco(Bullet bullet) {
        ArcFlight arc = bullet.arc;
        if (arc.elapsed < arc.duration) return;

        ActiveZombie alvo = arc.target;
        if (alvo.row == bullet.linha && zombies.contains(alvo) && !desviar(alvo, bullet)) {
            damageZombie(alvo, bullet.dano);
        }
        removerProjetil(bullet);
    }

    private boolean desviar(ActiveZombie zombie, Projetil projetil) {
        if (projetil.foiDesviadoPor(zombie.entity)) return true;
        if (zombie.tempoEsquivaAliada <= 0
                && !zombie.definicao.desviarProjetil(new ContextoDoZombie(zombie), projetil)) {
            return false;
        }
        projetil.registarDesvio(zombie.entity);
        return true;
    }

    private void atingirPlanta(Projetil projetil) {
        Entity b = projetil.entity;
        if (projetil.linha < 0 || projetil.linha >= ROWS) {
            return;
        }

        for (int col = 0; col < COLS; col++) {
            Plant plant = plantGrid[projetil.linha][col];
            if (plant == null || plant.portal != null) {
                continue;
            }

            Entity p = plant.entity;
            boolean touching = Math.abs(b.getX() - (p.getX() + plant.definicao.getLargura() / 2)) < 32;
            if (!touching) {
                continue;
            }

            removerProjetil(projetil);
            plant.hp -= projetil.dano;
            if (plant.hp <= 0) {
                removePlant(plant);
            }
            return;
        }
    }

    private void removerProjetil(Projetil projetil) {
        getGameWorld().removeEntity(projetil.entity);
        projeteis.remove(projetil);
    }

    private void removeZombie(ActiveZombie zombie) {
        if (zombie.hp <= 0 && zombies.contains(zombie)) {
            zombie.definicao.aoMorrer(new ContextoDoZombie(zombie));
        }
        getGameWorld().removeEntity(zombie.entity);
        zombies.remove(zombie);
    }

    private void damageZombie(ActiveZombie zombie, int damage) {
        if (!zombies.contains(zombie)) return;
        zombie.hp -= damage;
        if (zombie.hp <= 0) {
            removeZombie(zombie);
            score += 10;
            updateInterface();
        } else {
            double ratio = (double) zombie.hp / zombie.maxHp;
            zombie.entity.setOpacity(0.45 + 0.55 * ratio);
        }
    }

    private void removeSun(Sun s) {
        getGameWorld().removeEntity(s.entity);
        suns.remove(s);
    }

    private void updateInterface() {
        ui.update(sun, score, lives, elapsed);
    }

    private void endGame() {
        if (musicPlaylist != null) musicPlaylist.playDefeat();
        if (portalSelected) selectPortal(false);
        state = State.GAME_OVER;
        hoverHighlight.setVisible(false);

        ui.showResult(score);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
