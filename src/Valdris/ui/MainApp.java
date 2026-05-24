package Valdris.ui;

import MisEstructurasDeDatos.ListasPilasYColas.ListaSimplementeEnlazada;
import Valdris.exceptions.GameStateException;
import Valdris.exceptions.InvalidAttackException;
import Valdris.exceptions.InvalidMoveException;
import Valdris.logic.bfs.BFSMovimiento;
import Valdris.logic.combat.CombatManager;
import Valdris.logic.generation.DungeonGenerator;
import Valdris.logic.generation.ItemGenerator;
import Valdris.logic.turn.TurnManager;
import Valdris.model.enums.CellType;
import Valdris.model.enums.CharacterType;
import Valdris.model.enums.GameResult;
import Valdris.model.enums.Phase;
import Valdris.model.items.Item;
import Valdris.model.map.Cell;
import Valdris.model.map.Dungeon;
import Valdris.model.map.Room;
import Valdris.model.units.Enemy;
import Valdris.model.units.MalacharAlly;
import Valdris.model.units.Player;
import Valdris.model.units.Unit;
import Valdris.persistence.LectorJSON;
import Valdris.persistence.LoadedGame;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;
import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextArea;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Interfaz JavaFX jugable para Valdris.
 */
public class MainApp extends Application {

    private static final int CELL_SIZE = 48;

    private Dungeon dungeon;
    private Player player;
    private TurnManager turnManager;

    private BorderPane root;
    private GridPane board;
    private StackPane boardLayer;
    private Label centerNoticeLabel;
    private Label roomLabel;
    private Label phaseLabel;
    private Label resultLabel;
    private Label hpLabel;
    private ProgressBar hpBar;
    private Label shieldLabel;
    private ProgressBar shieldBar;
    private Label statsLabel;
    private Label timerLabel;
    private Label selectedLabel;
    private Label enemySummaryLabel;
    private Label legendLabel;
    private Label messageLabel;
    private Label helpLabel;
    private TextArea logArea;
    private ListView<String> inventoryList;

    private Button skipMoveButton;
    private Button smartActionButton;
    private Button pickupButton;
    private Button skipPickupButton;
    private Button accessButton;
    private Button leverButton;
    private Button useItemButton;
    private Button miniShieldButton;
    private Button skipItemButton;
    private Button attackButton;
    private Button passTurnButton;
    private Button enemyTurnButton;
    private Button finalCombatButton;
    private Button saveButton;
    private Button loadButton;

    private Enemy selectedEnemy;
    private Item selectedItem;
    private CharacterType selectedCharacterType;
    private boolean defeatDialogShown;
    private int shieldPoints;
    private int miniShields;
    private final Set<String> highlightedOpenDoors = new HashSet<>();
    private static final int MAX_SHIELD = 30;
    private static final int MINI_SHIELD_VALUE = 10;

    @Override
    public void start(Stage stage) {
        root = new BorderPane();
        root.getStyleClass().add("app");

        Scene scene = new Scene(root, 1180, 780);
        scene.getStylesheets().add(resolveStylesheet());

        showStartScreen();
        stage.setTitle("Valdris - El Nucleo Profundo");
        stage.setScene(scene);
        stage.setMinWidth(1040);
        stage.setMinHeight(700);
        stage.show();
    }

    private void showStartScreen() {
        selectedEnemy = null;
        selectedItem = null;
        selectedCharacterType = CharacterType.KAEL;
        defeatDialogShown = false;

        VBox panel = new VBox(22);
        panel.setAlignment(Pos.CENTER);
        panel.getStyleClass().add("start-panel");

        Label title = new Label("Valdris");
        title.getStyleClass().add("title");
        Label subtitle = new Label("El Nucleo Profundo");
        subtitle.getStyleClass().add("subtitle");

        Label chooserTitle = new Label("Elige personaje");
        chooserTitle.getStyleClass().add("section-title");

        HBox cards = new HBox(16);
        cards.setAlignment(Pos.CENTER);
        Button kaelCard = characterCard(CharacterType.KAEL);
        Button syraCard = characterCard(CharacterType.SYRA);
        Button dorathCard = characterCard(CharacterType.DORATH);
        cards.getChildren().addAll(kaelCard, syraCard, dorathCard);

        Label selectedInfo = new Label(characterLongDescription(selectedCharacterType));
        selectedInfo.getStyleClass().add("character-summary");
        selectedInfo.setWrapText(true);
        selectedInfo.setMaxWidth(760);

        kaelCard.setOnAction(event -> {
            selectedCharacterType = CharacterType.KAEL;
            selectedInfo.setText(characterLongDescription(selectedCharacterType));
            markSelectedCard(cards);
        });
        syraCard.setOnAction(event -> {
            selectedCharacterType = CharacterType.SYRA;
            selectedInfo.setText(characterLongDescription(selectedCharacterType));
            markSelectedCard(cards);
        });
        dorathCard.setOnAction(event -> {
            selectedCharacterType = CharacterType.DORATH;
            selectedInfo.setText(characterLongDescription(selectedCharacterType));
            markSelectedCard(cards);
        });
        markSelectedCard(cards);

        Button startButton = new Button("Iniciar partida");
        startButton.getStyleClass().add("primary-button");
        startButton.setOnAction(event -> startGame(selectedCharacterType));

        panel.getChildren().addAll(title, subtitle, chooserTitle, cards, selectedInfo, startButton);
        root.setTop(null);
        root.setLeft(null);
        root.setRight(null);
        root.setBottom(null);
        root.setCenter(panel);
    }

    private Button characterCard(CharacterType type) {
        Button card = new Button();
        card.getStyleClass().add("character-card");
        card.setUserData(type);
        card.setMinWidth(220);
        card.setPrefWidth(240);
        card.setMinHeight(330);
        card.setGraphic(characterCardContent(type));
        return card;
    }

    private VBox characterCardContent(CharacterType type) {
        VBox content = new VBox(8);
        content.setAlignment(Pos.TOP_CENTER);

        ImageView portrait = new ImageView(characterImage(type));
        portrait.setFitHeight(150);
        portrait.setFitWidth(205);
        portrait.setPreserveRatio(true);
        portrait.getStyleClass().add("character-portrait");

        Label name = new Label(characterName(type));
        name.getStyleClass().add("character-name");
        Label role = new Label(characterRole(type));
        role.getStyleClass().add("character-role");
        Label stats = new Label(characterStatsText(type));
        stats.getStyleClass().add("character-stats");
        stats.setWrapText(true);

        content.getChildren().addAll(portrait, name, role, stats);
        return content;
    }

    private Image characterImage(CharacterType type) {
        String filename = "kael.png";
        if (type == CharacterType.SYRA) {
            filename = "syra.png";
        } else if (type == CharacterType.DORATH) {
            filename = "dorath.png";
        }
        String resourcePath = "/Valdris/ui/assets/" + filename;
        if (getClass().getResource(resourcePath) != null) {
            return new Image(getClass().getResource(resourcePath).toExternalForm());
        }
        return new Image(Paths.get("src", "Valdris", "ui", "assets", filename).toUri().toString());
    }

    private void markSelectedCard(HBox cards) {
        for (int i = 0; i < cards.getChildren().size(); i++) {
            Button card = (Button) cards.getChildren().get(i);
            card.getStyleClass().remove("character-card-selected");
            if (card.getUserData() == selectedCharacterType) {
                card.getStyleClass().add("character-card-selected");
            }
        }
    }

    private String characterStatsText(CharacterType type) {
        Player preview = new Player(type);
        return "Vida: " + preview.getHpMax() + System.lineSeparator()
            + "Ataque: " + preview.getAtaqueTotal() + System.lineSeparator()
            + "Defensa: " + preview.getDefensaTotal() + System.lineSeparator()
            + "Movimiento: " + preview.getMovEfectivo() + System.lineSeparator()
            + "Rango: " + preview.getRangoEfectivo();
    }

    private String characterLongDescription(CharacterType type) {
        if (type == CharacterType.SYRA) {
            return "Syra es la opcion agil: tiene menos vida, pero mucho movimiento y buen rango. Ideal para rodear enemigos, atacar a distancia y reposicionarse.";
        }
        if (type == CharacterType.DORATH) {
            return "Dorath juega a distancia: vida media, poco movimiento y el mayor rango inicial. Conviene mantener lineas de vision limpias contra arqueros y magos.";
        }
        return "Kael es la opcion resistente: mucha vida, ataque alto y corto alcance. Ideal para aguantar golpes y resolver combates cuerpo a cuerpo.";
    }

    private String characterName(CharacterType type) {
        if (type == CharacterType.SYRA) {
            return "Syra";
        }
        if (type == CharacterType.DORATH) {
            return "Dorath";
        }
        return "Kael";
    }

    private String characterRole(CharacterType type) {
        if (type == CharacterType.SYRA) {
            return "Exploradora";
        }
        if (type == CharacterType.DORATH) {
            return "Mago";
        }
        return "Guerrero";
    }

    private void startGame(CharacterType characterType) {
        dungeon = DungeonGenerator.generarMundo();
        player = new Player(characterType);
        defeatDialogShown = false;
        shieldPoints = 0;
        miniShields = 2;
        Room startRoom = dungeon.getRoomActual();
        player.setPosicion(startRoom.getFilaJugador(), startRoom.getColJugador());
        placePlayer(startRoom);
        applyBeginnerBalance();
        turnManager = new TurnManager(dungeon, player);

        buildGameScreen();
        runAction("Entrada", () -> turnManager.onRoomEnter());
        message("Partida iniciada en modo aprendiz: tienes escudo, pociones, mini escudos y primeras salas suavizadas.");
    }

    private void applyBeginnerBalance() {
        Item shield = ItemGenerator.crearItem("A1");
        if (shield != null) {
            player.addItem(shield);
            player.equip(shield);
        }
        player.addItem(ItemGenerator.crearItem("P1"));
        player.addItem(ItemGenerator.crearItem("P1"));

        softenRoom("S1-A", 1, 0.55);
        softenRoom("S1-B", 1, 0.60);
        softenRoom("S1-C", 1, 0.65);
        softenRoom("S1-D", 2, 0.75);
    }

    private void softenRoom(String roomId, int maxEnemies, double hpFactor) {
        Room room = dungeon.getRoomById(roomId);
        if (room == null) {
            return;
        }
        ListaSimplementeEnlazada<Enemy> enemies = room.getEnemigos();
        int kept = 0;
        int index = 0;
        while (index < enemies.getSize()) {
            Enemy enemy = enemies.get(index);
            if (kept >= maxEnemies) {
                room.removeEnemigo(enemy);
            } else {
                int softenedHp = Math.max(1, (int) Math.ceil(enemy.getHpMax() * hpFactor));
                enemy.setHp(Math.min(enemy.getHp(), softenedHp));
                kept++;
                index++;
            }
        }
    }

    private void buildGameScreen() {
        roomLabel = new Label();
        roomLabel.getStyleClass().add("room-title");
        phaseLabel = new Label();
        phaseLabel.getStyleClass().add("pill");
        resultLabel = new Label();
        resultLabel.getStyleClass().add("pill");

        HBox top = new HBox(12, roomLabel, spacer(), phaseLabel, resultLabel);
        top.setAlignment(Pos.CENTER_LEFT);
        top.getStyleClass().add("top-bar");
        root.setTop(top);

        board = new GridPane();
        board.setAlignment(Pos.CENTER);
        board.getStyleClass().add("board");
        centerNoticeLabel = new Label();
        centerNoticeLabel.getStyleClass().add("center-notice");
        centerNoticeLabel.setVisible(false);
        centerNoticeLabel.setManaged(false);
        StackPane.setAlignment(centerNoticeLabel, Pos.TOP_CENTER);
        boardLayer = new StackPane(board, centerNoticeLabel);
        StackPane boardWrap = new StackPane(boardLayer);
        boardWrap.getStyleClass().add("board-wrap");
        root.setCenter(boardWrap);

        root.setLeft(buildActionsPanel());
        root.setRight(buildInfoPanel());
        messageLabel = new Label();
        messageLabel.getStyleClass().add("message");
        root.setBottom(messageLabel);
    }

    private VBox buildActionsPanel() {
        VBox panel = new VBox(10);
        panel.getStyleClass().add("side-panel");
        panel.setPrefWidth(260);

        Label title = new Label("Acciones");
        title.getStyleClass().add("section-title");

        smartActionButton = actionButton("Accion recomendada", "Hace la accion mas util para la fase actual.");
        smartActionButton.getStyleClass().add("smart-button");
        smartActionButton.setOnAction(event -> runRecommendedAction());

        skipMoveButton = actionButton("Esperar", "Resolver movimiento sin desplazarte.");
        skipMoveButton.setOnAction(event -> runAction("Esperar", () -> turnManager.saltarMovimiento()));

        pickupButton = actionButton("Recoger / abrir", "Abrir contenedores adyacentes.");
        pickupButton.setOnAction(event -> runAction("Recoger", () -> turnManager.ejecutarRecogida()));

        skipPickupButton = actionButton("No recoger", "Pasar de recogida a uso de item.");
        skipPickupButton.setOnAction(event -> runAction("No recoger", () -> turnManager.saltarRecogida()));

        accessButton = actionButton("Usar puerta / escalera", "Cruzar un acceso adyacente.");
        accessButton.setOnAction(event -> runAction("Usar acceso", () -> turnManager.usarAccesoAdyacente()));

        leverButton = actionButton("Activar palanca", "Activar una palanca adyacente.");
        leverButton.setOnAction(event -> runAction("Activar palanca", () -> turnManager.activarPalancaAdyacente()));

        useItemButton = actionButton("Usar item", "Usar o equipar el item seleccionado.");
        useItemButton.setOnAction(event -> useSelectedItem());

        miniShieldButton = actionButton("Tomar mini escudo", "Activa 10 puntos de escudo temporal azul.");
        miniShieldButton.setOnAction(event -> useMiniShield());

        skipItemButton = actionButton("No usar item", "Pasar a la fase de ataque.");
        skipItemButton.setOnAction(event -> runAction("No usar item", () -> turnManager.saltarUsoItem()));

        attackButton = actionButton("Atacar enemigo", "Atacar al enemigo seleccionado en el tablero.");
        attackButton.setOnAction(event -> attackSelectedEnemy());

        passTurnButton = actionButton("Terminar turno", "Terminar tus acciones y dejar que actuen los enemigos.");
        passTurnButton.setOnAction(event -> runAction("Terminar turno", () -> turnManager.cederTurno()));

        enemyTurnButton = actionButton("Resolver enemigos", "Ejecutar la IA enemiga.");
        enemyTurnButton.setOnAction(event -> runAction("Turno enemigo", () -> turnManager.ejecutarTurnoEnemigos()));

        finalCombatButton = actionButton("Combate final", "Hablar con Malachar e iniciar el final.");
        finalCombatButton.setOnAction(event -> runAction("Combate final", () -> turnManager.iniciarCombateFinal()));

        saveButton = actionButton("Guardar", "Guardar la partida en partida_valdris.json.");
        saveButton.setOnAction(event -> saveGame());

        loadButton = actionButton("Cargar", "Cargar la partida guardada.");
        loadButton.setOnAction(event -> loadGame());

        Button newGameButton = actionButton("Nueva partida", "Volver a elegir personaje.");
        newGameButton.setOnAction(event -> showStartScreen());

        panel.getChildren().addAll(title, smartActionButton, skipMoveButton, pickupButton, skipPickupButton, accessButton,
            leverButton, useItemButton, miniShieldButton, skipItemButton, attackButton, passTurnButton, enemyTurnButton,
            finalCombatButton, saveButton, loadButton, newGameButton);
        return panel;
    }

    private VBox buildInfoPanel() {
        VBox panel = new VBox(12);
        panel.getStyleClass().add("side-panel");
        panel.setPrefWidth(340);

        Label stateTitle = new Label("Estado");
        stateTitle.getStyleClass().add("section-title");
        hpLabel = new Label();
        hpBar = new ProgressBar(1.0);
        hpBar.setMinHeight(16);
        hpBar.setPrefHeight(16);
        hpBar.setMaxWidth(Double.MAX_VALUE);
        hpBar.getStyleClass().add("hp-bar");
        hpBar.setStyle("-fx-accent: #45c46f;");
        shieldLabel = new Label();
        shieldBar = new ProgressBar(0.0);
        shieldBar.setMinHeight(16);
        shieldBar.setPrefHeight(16);
        shieldBar.setMaxWidth(Double.MAX_VALUE);
        shieldBar.getStyleClass().add("shield-bar");
        shieldBar.setStyle("-fx-accent: #4aa3ff;");
        statsLabel = new Label();
        timerLabel = new Label();
        selectedLabel = new Label();
        selectedLabel.setWrapText(true);
        enemySummaryLabel = new Label();
        enemySummaryLabel.setWrapText(true);
        enemySummaryLabel.getStyleClass().add("enemy-summary");
        legendLabel = new Label(legendText());
        legendLabel.setWrapText(true);
        legendLabel.getStyleClass().add("legend-box");
        helpLabel = new Label();
        helpLabel.setWrapText(true);
        helpLabel.getStyleClass().add("hint");

        Label inventoryTitle = new Label("Inventario");
        inventoryTitle.getStyleClass().add("section-title");
        inventoryList = new ListView<>();
        inventoryList.setPrefHeight(145);
        inventoryList.getSelectionModel().selectedIndexProperty().addListener((obs, oldValue, newValue) -> {
            selectedItem = getItemAt(newValue == null ? -1 : newValue.intValue());
            refreshButtons();
        });

        Label logTitle = new Label("Registro");
        logTitle.getStyleClass().add("section-title");
        logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setWrapText(true);
        VBox.setVgrow(logArea, Priority.ALWAYS);

        panel.getChildren().addAll(stateTitle, hpLabel, hpBar, shieldLabel, shieldBar, statsLabel, timerLabel, selectedLabel,
            enemySummaryLabel, legendLabel, helpLabel,
            inventoryTitle, inventoryList, logTitle, logArea);
        return panel;
    }

    private String legendText() {
        return "Leyenda\n"
            + "J: jugador\n"
            + "P1/P2/P3: palancas\n"
            + "C: cofre\n"
            + "I: item\n"
            + "PU: puerta\n"
            + "PC: puerta cerrada\n"
            + "ES/EB: escalera subir/bajar\n"
            + "A: arquero\n"
            + "G: guerrero / guardian\n"
            + "B: berserker\n"
            + "C: constructo\n"
            + "SA: sombra absorbida\n"
            + "EM: eco de magia";
    }

    private Button actionButton(String text, String tooltip) {
        Button button = new Button(text);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setTooltip(new Tooltip(tooltip));
        return button;
    }

    private Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    private void refresh() {
        if (turnManager == null || board == null) {
            return;
        }
        Room room = dungeon.getRoomActual();
        discardInvalidSelections(room);
        roomLabel.setText(room.getId() + " - " + room.getNombre());
        phaseLabel.setText("Fase: " + turnManager.getFaseActual());
        resultLabel.setText("Estado: " + turnManager.getGameResult());
        hpLabel.setText(characterName(player.getTipo()) + " | Vida: " + player.getHp() + "/" + player.getHpMax());
        hpBar.setProgress(player.getHp() / (double) player.getHpMax());
        shieldLabel.setText("Escudo temporal: " + shieldPoints + "/" + MAX_SHIELD
            + " | Mini escudos: " + miniShields);
        shieldBar.setProgress(shieldPoints / (double) MAX_SHIELD);
        statsLabel.setText("Ataque: " + player.getAtaqueTotal() + "  Defensa: " + player.getDefensaTotal()
            + "  Movimiento: " + player.getMovEfectivo() + "  Rango: " + player.getRangoEfectivo()
            + "  Posicion: (" + player.getFilaActual() + "," + player.getColActual() + ")");
        timerLabel.setText(room.hasRoomTimer() ? "Turnos de sala: " + room.getTurnosRestantes()
            : "Sin temporizador de sala");
        selectedLabel.setText(selectionText());
        enemySummaryLabel.setText(enemySummary(room));
        helpLabel.setText(helpText());

        refreshInventory();
        refreshBoard(room);
        refreshLog();
        refreshButtons();
        showDefeatDialogIfNeeded();
    }

    private void showDefeatDialogIfNeeded() {
        if (defeatDialogShown || turnManager == null || player == null) {
            return;
        }
        boolean defeated = turnManager.getGameResult() == GameResult.DEFEAT || player.getHp() <= 0;
        if (!defeated) {
            return;
        }
        defeatDialogShown = true;

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Partida terminada");
        alert.setHeaderText("Se te ha acabado la vida");
        String reason = turnManager.getDefeatReason();
        alert.setContentText(reason == null || reason.isEmpty()
            ? "Has caido en Valdris. Puedes volver al inicio para comenzar una nueva partida."
            : reason + "\n\nPuedes volver al inicio para comenzar una nueva partida.");

        ButtonType homeButton = new ButtonType("Ir al inicio");
        ButtonType stayButton = new ButtonType("Quedarse aqui");
        alert.getButtonTypes().setAll(homeButton, stayButton);
        alert.showAndWait().ifPresent(choice -> {
            if (choice == homeButton) {
                showStartScreen();
            }
        });
    }

    private String selectionText() {
        if (selectedEnemy == null) {
            return "Objetivo: ninguno";
        }
        return "Objetivo: " + enemyDisplayName(selectedEnemy) + " | Vida "
            + selectedEnemy.getHp() + "/" + selectedEnemy.getHpMax()
            + " | Ataque " + selectedEnemy.getAtaqueTotal()
            + " | Defensa " + selectedEnemy.getDefensaTotal()
            + " | Rango " + selectedEnemy.getRangoEfectivo();
    }

    private String helpText() {
        Phase phase = turnManager.getFaseActual();
        if (phase == Phase.MOVEMENT) {
            return puzzleHint() + "Celdas verdes: movimiento. Enemigos dorados: atacables cuando llegues a ataque.";
        }
        if (phase == Phase.PICKUP) {
            return puzzleHint() + "Activa las palancas en orden. Si se abre la puerta, veras PUERTA ABIERTA.";
        }
        if (phase == Phase.USE_ITEM) {
            return "Selecciona un item del inventario para usarlo o pasa sin usar nada.";
        }
        if (phase == Phase.ATTACK) {
            return "Haz clic en un enemigo dorado para seleccionarlo y pulsa Atacar enemigo.";
        }
        return "Resuelve enemigos para empezar el siguiente turno.";
    }

    private String enemySummary(Room room) {
        ListaSimplementeEnlazada<Enemy> enemies = room.getEnemigos();
        if (enemies.getSize() == 0) {
            return "Enemigos en sala: ninguno.";
        }
        String text = "Enemigos en sala: " + enemies.getSize();
        int attackables = 0;
        for (int i = 0; i < enemies.getSize(); i++) {
            if (isAttackable(enemies.get(i), room)) {
                attackables++;
            }
        }
        if (turnManager.getFaseActual() == Phase.ATTACK) {
            text += " | Atacables: " + attackables;
        }
        return text;
    }

    private void refreshInventory() {
        int selectedIndex = inventoryList.getSelectionModel().getSelectedIndex();
        inventoryList.getItems().clear();
        ListaSimplementeEnlazada<Item> inventory = player.getInventario();
        for (int i = 0; i < inventory.getSize(); i++) {
            Item item = inventory.get(i);
            inventoryList.getItems().add(item.getId() + " - " + item.getNombre());
        }
        if (selectedIndex >= 0 && selectedIndex < inventoryList.getItems().size()) {
            inventoryList.getSelectionModel().select(selectedIndex);
        } else {
            selectedItem = null;
            inventoryList.getSelectionModel().clearSelection();
        }
    }

    private void refreshBoard(Room room) {
        board.getChildren().clear();
        ListaSimplementeEnlazada<Cell> reachable = reachableCells(room);
        for (int fila = 0; fila < room.getFilas(); fila++) {
            for (int col = 0; col < room.getCols(); col++) {
                board.add(createTile(room, fila, col, reachable), col, fila);
            }
        }
    }

    private StackPane createTile(Room room, int fila, int col, ListaSimplementeEnlazada<Cell> reachable) {
        StackPane tile = new StackPane();
        tile.setMinSize(CELL_SIZE, CELL_SIZE);
        tile.setPrefSize(CELL_SIZE, CELL_SIZE);
        tile.setMaxSize(CELL_SIZE, CELL_SIZE);

        Cell cell = getCell(room, fila, col);
        tile.getStyleClass().add("cell");
        tile.getStyleClass().add(styleFor(cell));
        if (cell != null && containsCell(reachable, cell)) {
            tile.getStyleClass().add("reachable");
        }
        if (cell != null && highlightedOpenDoors.contains(cellKey(room, fila, col))) {
            tile.getStyleClass().add("door-opened");
        }

        Label glyph = new Label(glyphFor(cell));
        glyph.getStyleClass().add("cell-glyph");
        tile.getChildren().add(glyph);

        if (cell != null && cell.getUnit() instanceof Enemy) {
            Enemy enemy = (Enemy) cell.getUnit();
            tile.getStyleClass().add(enemy == selectedEnemy ? "selected-enemy" : "enemy-cell");
            if (isAttackable(enemy, room)) {
                tile.getStyleClass().add("attackable");
            }
            Tooltip.install(tile, new Tooltip(enemyDisplayName(enemy) + "\nVida: " + enemy.getHp()
                + "/" + enemy.getHpMax() + "\nAtaque: " + enemy.getAtaqueTotal()
                + "\nDefensa: " + enemy.getDefensaTotal() + "\nRango: " + enemy.getRangoEfectivo()));
            tile.setOnMouseClicked(event -> {
                selectedEnemy = enemy;
                message("Objetivo seleccionado: " + enemyDisplayName(enemy) + " | Vida "
                    + enemy.getHp() + "/" + enemy.getHpMax());
                refresh();
            });
        } else if (player.getFilaActual() == fila && player.getColActual() == col) {
            tile.getStyleClass().add("player-cell");
        } else if (cell != null && containsCell(reachable, cell)) {
            Tooltip.install(tile, new Tooltip("Mover a (" + fila + "," + col + ")"));
            tile.setOnMouseClicked(event -> moveTo(fila, col));
        } else if (cell != null) {
            Tooltip.install(tile, new Tooltip(tileTooltip(cell)));
        }
        return tile;
    }

    private String tileTooltip(Cell cell) {
        if (cell.getContainer() != null) {
            return "Contenedor: ponte al lado y usa Recoger / abrir.";
        }
        if (cell.getItem() != null) {
            return "Item en el suelo: se recoge al moverte encima.";
        }
        if (cell.isInteractuableAccess()) {
            return "Acceso: ponte al lado y usa puerta/escalera.";
        }
        if (cell.getTipo() == CellType.LEVER) {
            return "Palanca: ponte al lado y activa la palanca.";
        }
        if (cell.getTipo() == CellType.WALL) {
            return "Pared.";
        }
        return "Celda de sala.";
    }

    private ListaSimplementeEnlazada<Cell> reachableCells(Room room) {
        if (turnManager.getFaseActual() != Phase.MOVEMENT || turnManager.getGameResult() != GameResult.IN_PROGRESS) {
            return new ListaSimplementeEnlazada<>();
        }
        return BFSMovimiento.getCellsInRange(room, player.getFilaActual(), player.getColActual(),
            player.getMovEfectivo());
    }

    private boolean containsCell(ListaSimplementeEnlazada<Cell> cells, Cell target) {
        for (int i = 0; i < cells.getSize(); i++) {
            if (cells.get(i) == target) {
                return true;
            }
        }
        return false;
    }

    private String styleFor(Cell cell) {
        if (cell == null) {
            return "floor";
        }
        CellType type = cell.getTipo();
        if (type == CellType.WALL || (type == CellType.DOOR_HIDDEN && !cell.isDescubierta())) {
            return "wall";
        }
        if (type == CellType.DOOR || type == CellType.DOOR_LOCKED || type == CellType.DOOR_HIDDEN) {
            return "door";
        }
        if (type == CellType.STAIRS_UP || type == CellType.STAIRS_DOWN) {
            return "stairs";
        }
        if (type == CellType.LEVER || type == CellType.RUNE) {
            return "mechanism";
        }
        if (type == CellType.TRAP) {
            return "trap";
        }
        return "floor";
    }

    private String glyphFor(Cell cell) {
        if (cell == null) {
            return "";
        }
        Unit unit = cell.getUnit();
        if (unit == player) {
            return "J";
        }
        if (unit instanceof Enemy) {
            Enemy enemy = (Enemy) unit;
            return enemyShortName(enemy) + System.lineSeparator() + enemy.getHp() + "/" + enemy.getHpMax();
        }
        if (unit instanceof MalacharAlly) {
            return "M";
        }
        if (cell.getContainer() != null) {
            return "C";
        }
        if (cell.getItem() != null) {
            return "I";
        }
        if (cell.getTipo() == CellType.DOOR_LOCKED) {
            return "PC";
        }
        if (cell.getTipo() == CellType.DOOR || cell.getTipo() == CellType.DOOR_HIDDEN && cell.isDescubierta()) {
            return "PU";
        }
        if (cell.getTipo() == CellType.STAIRS_UP) {
            return "ES";
        }
        if (cell.getTipo() == CellType.STAIRS_DOWN) {
            return "EB";
        }
        if (cell.getTipo() == CellType.LEVER) {
            return leverLabel(cell);
        }
        if (cell.getTipo() == CellType.RUNE) {
            return "R";
        }
        return "";
    }

    private Cell getCell(Room room, int fila, int col) {
        try {
            return room.getCell(fila, col);
        } catch (InvalidMoveException e) {
            return null;
        }
    }

    private void refreshLog() {
        String[] entries = turnManager.getLogTextos();
        StringBuilder text = new StringBuilder();
        for (int i = Math.max(0, entries.length - 24); i < entries.length; i++) {
            text.append(entries[i]).append(System.lineSeparator());
        }
        logArea.setText(text.toString());
        logArea.positionCaret(logArea.getLength());
    }

    private void refreshButtons() {
        if (turnManager == null || skipMoveButton == null) {
            return;
        }
        Phase phase = turnManager.getFaseActual();
        boolean finished = turnManager.getGameResult() != GameResult.IN_PROGRESS;
        smartActionButton.setDisable(finished);
        smartActionButton.setText(recommendedActionText());
        skipMoveButton.setDisable(finished || phase != Phase.MOVEMENT);
        pickupButton.setDisable(finished || phase != Phase.PICKUP);
        skipPickupButton.setDisable(finished || phase != Phase.PICKUP);
        accessButton.setDisable(finished || phase != Phase.PICKUP || turnManager.buscarAccesoInteractuableAdyacente() == null);
        leverButton.setDisable(finished || phase != Phase.PICKUP);
        useItemButton.setDisable(finished || phase != Phase.USE_ITEM || selectedItem == null);
        miniShieldButton.setDisable(finished || phase != Phase.USE_ITEM || miniShields <= 0 || shieldPoints >= MAX_SHIELD);
        skipItemButton.setDisable(finished || phase != Phase.USE_ITEM);
        attackButton.setDisable(finished || phase != Phase.ATTACK || selectedEnemy == null
            || !isAttackable(selectedEnemy, dungeon.getRoomActual()));
        passTurnButton.setDisable(finished || phase == Phase.ENEMY_TURN);
        enemyTurnButton.setDisable(finished || phase != Phase.ENEMY_TURN);
        finalCombatButton.setDisable(finished || turnManager.isFinalCombatStarted());
        saveButton.setDisable(false);
        loadButton.setDisable(false);
    }

    private void moveTo(int fila, int col) {
        runAction("Movimiento", () -> turnManager.ejecutarMovimiento(fila, col));
        autoAdvanceSimplePhases();
    }

    private String recommendedActionText() {
        if (turnManager == null) {
            return "Accion recomendada";
        }
        Phase phase = turnManager.getFaseActual();
        if (phase == Phase.MOVEMENT) {
            return "Esperar / pasar movimiento";
        }
        if (phase == Phase.PICKUP) {
            if (turnManager.buscarAccesoInteractuableAdyacente() != null) {
                return "Usar acceso cercano";
            }
            if (hasAdjacentLever()) {
                return "Activar palanca cercana";
            }
            if (hasAdjacentContainer()) {
                return "Abrir contenedor cercano";
            }
            return "Continuar sin recoger";
        }
        if (phase == Phase.USE_ITEM) {
            if (miniShields > 0 && shieldPoints < MAX_SHIELD) {
                return "Tomar mini escudo";
            }
            return selectedItem == null ? "Continuar sin item" : "Usar item seleccionado";
        }
        if (phase == Phase.ATTACK) {
            return firstAttackableEnemy() == null ? "Terminar turno" : "Seleccionar objetivo en rango";
        }
        return "Resolver enemigos";
    }

    private void runRecommendedAction() {
        Phase phase = turnManager.getFaseActual();
        if (phase == Phase.MOVEMENT) {
            runAction("Esperar", () -> turnManager.saltarMovimiento());
            autoAdvanceSimplePhases();
            return;
        }
        if (phase == Phase.PICKUP) {
            if (turnManager.buscarAccesoInteractuableAdyacente() != null) {
                runAction("Usar acceso", () -> turnManager.usarAccesoAdyacente());
            } else if (hasAdjacentLever()) {
                runAction("Activar palanca", () -> turnManager.activarPalancaAdyacente());
            } else if (hasAdjacentContainer()) {
                runAction("Recoger", () -> turnManager.ejecutarRecogida());
            } else {
                runAction("No recoger", () -> turnManager.saltarRecogida());
            }
            autoAdvanceSimplePhases();
            return;
        }
        if (phase == Phase.USE_ITEM) {
            if (miniShields > 0 && shieldPoints < MAX_SHIELD) {
                useMiniShield();
            } else if (selectedItem != null) {
                useSelectedItem();
            } else {
                runAction("No usar item", () -> turnManager.saltarUsoItem());
            }
            return;
        }
        if (phase == Phase.ATTACK) {
            if (selectedEnemy != null && isAttackable(selectedEnemy, dungeon.getRoomActual())) {
                attackSelectedEnemy();
            } else {
                message("Selecciona primero un enemigo dorado y pulsa Atacar enemigo.");
            }
            return;
        }
        runAction("Turno enemigo", () -> turnManager.ejecutarTurnoEnemigos());
    }

    private void autoAdvanceSimplePhases() {
        if (turnManager == null || turnManager.getGameResult() != GameResult.IN_PROGRESS) {
            return;
        }
        if (turnManager.getFaseActual() == Phase.PICKUP && !hasAdjacentContainer()
            && !hasAdjacentLever() && turnManager.buscarAccesoInteractuableAdyacente() == null) {
            runAction("Sin interaccion cercana", () -> turnManager.saltarRecogida());
        }
        if (turnManager.getFaseActual() == Phase.USE_ITEM && player.getInventario().getSize() == 0) {
            runAction("Sin item disponible", () -> turnManager.saltarUsoItem());
        }
    }

    private boolean hasAdjacentContainer() {
        Room room = dungeon.getRoomActual();
        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        for (int i = 0; i < directions.length; i++) {
            Cell cell = getCell(room, player.getFilaActual() + directions[i][0],
                player.getColActual() + directions[i][1]);
            if (cell != null && cell.getContainer() != null) {
                return true;
            }
        }
        return false;
    }

    private boolean hasAdjacentLever() {
        Room room = dungeon.getRoomActual();
        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        for (int i = 0; i < directions.length; i++) {
            Cell cell = getCell(room, player.getFilaActual() + directions[i][0],
                player.getColActual() + directions[i][1]);
            if (cell != null && cell.getTipo() == CellType.LEVER) {
                return true;
            }
        }
        return false;
    }

    private Enemy firstAttackableEnemy() {
        Room room = dungeon.getRoomActual();
        ListaSimplementeEnlazada<Enemy> enemies = room.getEnemigos();
        for (int i = 0; i < enemies.getSize(); i++) {
            Enemy enemy = enemies.get(i);
            if (isAttackable(enemy, room)) {
                return enemy;
            }
        }
        return null;
    }

    private void useSelectedItem() {
        if (selectedItem == null) {
            message("Selecciona un item del inventario.");
            return;
        }
        runAction("Usar item", () -> turnManager.ejecutarUsoItem(selectedItem));
    }

    private void useMiniShield() {
        if (miniShields <= 0) {
            message("No te quedan mini escudos.");
            return;
        }
        if (shieldPoints >= MAX_SHIELD) {
            message("El escudo temporal ya esta al maximo.");
            return;
        }
        miniShields--;
        shieldPoints = Math.min(MAX_SHIELD, shieldPoints + MINI_SHIELD_VALUE);
        message("Mini escudo activado. +" + MINI_SHIELD_VALUE + " de escudo temporal.");
        runAction("Mini escudo", () -> turnManager.saltarUsoItem());
    }

    private void attackSelectedEnemy() {
        if (selectedEnemy == null) {
            message("Selecciona un enemigo en el tablero.");
            return;
        }
        String enemyName = enemyDisplayName(selectedEnemy);
        int hpBefore = selectedEnemy.getHp();
        runAction("Atacar", () -> turnManager.ejecutarAtaque(selectedEnemy));
        int hpAfter = Math.max(0, selectedEnemy == null ? 0 : selectedEnemy.getHp());
        int damage = Math.max(0, hpBefore - hpAfter);
        if (damage > 0) {
            message("Has quitado " + damage + " de vida a " + enemyName + ". Le queda " + hpAfter + ".");
        } else if (turnManager.getFaseActual() == Phase.ENEMY_TURN || turnManager.getGameResult() != GameResult.IN_PROGRESS) {
            message("Ataque resuelto contra " + enemyName + ".");
        }
        if (selectedEnemy != null && !selectedEnemy.isVivo()) {
            selectedEnemy = null;
        }
    }

    private String enemyDisplayName(Enemy enemy) {
        String raw = enemy.getTipo().name().toLowerCase().replace('_', ' ');
        String[] parts = raw.split(" ");
        String result = "";
        for (int i = 0; i < parts.length; i++) {
            if (!parts[i].isEmpty()) {
                result += parts[i].substring(0, 1).toUpperCase() + parts[i].substring(1);
                if (i < parts.length - 1) {
                    result += " ";
                }
            }
        }
        return result;
    }

    private String puzzleHint() {
        Room room = dungeon == null ? null : dungeon.getRoomActual();
        if (room == null || room.getLeverCells().getSize() == 0 || room.isPuzzleResolved()) {
            return "";
        }
        int[] sequence = room.getCorrectSequence();
        if (sequence.length == 0) {
            return "";
        }
        String text = "Orden palancas: ";
        for (int i = 0; i < sequence.length; i++) {
            text += "P" + (sequence[i] + 1);
            if (i < sequence.length - 1) {
                text += " -> ";
            }
        }
        return text + ". ";
    }

    private String leverLabel(Cell cell) {
        String trigger = cell.getTriggerId();
        if (trigger == null || trigger.isEmpty()) {
            return "P";
        }
        int lastUnderscore = trigger.lastIndexOf('_');
        if (lastUnderscore < 0 || lastUnderscore >= trigger.length() - 1) {
            return "P";
        }
        try {
            int index = Integer.parseInt(trigger.substring(lastUnderscore + 1));
            return "P" + (index + 1);
        } catch (NumberFormatException e) {
            return "P";
        }
    }

    private String enemyShortName(Enemy enemy) {
        switch (enemy.getTipo()) {
            case ARCHER:
                return "A";
            case WARRIOR:
                return "G";
            case BERSERKER:
                return "B";
            case GUARDIAN:
                return "G";
            case SNIPER:
                return "F";
            case DESTRUCTOR:
                return "D";
            case CONTROLLER:
                return "CO";
            case SUMMONER:
                return "I";
            case CONSTRUCTO:
                return "C";
            case SOMBRA_ABSORBIDA:
                return "SA";
            case ECO_DE_MAGIA:
                return "EM";
            case PARASITO:
                return "P";
            default:
                return enemy.getTipo().name().substring(0, 1);
        }
    }

    private boolean isAttackable(Enemy enemy, Room room) {
        return enemy != null && room != null && enemy.isVivo() && CombatManager.estaEnRango(player, enemy, room);
    }

    private Item getItemAt(int index) {
        if (player == null || index < 0 || index >= player.getInventario().getSize()) {
            return null;
        }
        return player.getInventario().get(index);
    }

    private void runAction(String actionName, GameAction action) {
        int hpBefore = player == null ? 0 : player.getHp();
        Set<String> closedDoorsBefore = dungeon == null ? new HashSet<>() : closedDoorKeys();
        try {
            action.run();
            message(actionName + " resuelto.");
        } catch (InvalidMoveException | InvalidAttackException | GameStateException e) {
            message(e.getMessage());
        } catch (RuntimeException e) {
            message("No se pudo completar la accion: " + e.getMessage());
        }
        absorbDamageWithShield(hpBefore);
        if (dungeon != null) {
            Set<String> opened = openedDoorKeys(closedDoorsBefore);
            if (!opened.isEmpty()) {
                highlightedOpenDoors.clear();
                highlightedOpenDoors.addAll(opened);
                showCenterNotice("PUERTA ABIERTA");
                message("Has conseguido abrir la puerta. Acercate y usa el acceso.");
            }
        }
        if (turnManager != null) {
            refresh();
        }
    }

    private void absorbDamageWithShield(int hpBefore) {
        if (player == null || shieldPoints <= 0 || player.getHp() >= hpBefore) {
            return;
        }
        int damage = hpBefore - player.getHp();
        int absorbed = Math.min(damage, shieldPoints);
        shieldPoints -= absorbed;
        player.curar(absorbed);
        message("Tu escudo absorbe " + absorbed + " de dano.");
    }

    private Set<String> closedDoorKeys() {
        Set<String> keys = new HashSet<>();
        ListaSimplementeEnlazada<MisEstructurasDeDatos.Grafos.NodoGrafo<Room>> nodes = dungeon.getGrafo().getNodos();
        for (int i = 0; i < nodes.getSize(); i++) {
            Room room = nodes.get(i).getDatos();
            for (int fila = 0; fila < room.getFilas(); fila++) {
                for (int col = 0; col < room.getCols(); col++) {
                    Cell cell = getCell(room, fila, col);
                    if (cell != null && (cell.getTipo() == CellType.DOOR_LOCKED
                        || cell.getTipo() == CellType.DOOR_HIDDEN && !cell.isDescubierta())) {
                        keys.add(cellKey(room, fila, col));
                    }
                }
            }
        }
        return keys;
    }

    private Set<String> openedDoorKeys(Set<String> closedBefore) {
        Set<String> opened = new HashSet<>();
        for (String key : closedBefore) {
            Cell cell = cellFromKey(key);
            if (cell != null && cell.getTipo() == CellType.DOOR && cell.isDescubierta()) {
                opened.add(key);
            }
        }
        return opened;
    }

    private String cellKey(Room room, int fila, int col) {
        return room.getId() + ":" + fila + ":" + col;
    }

    private Cell cellFromKey(String key) {
        String[] parts = key.split(":");
        if (parts.length != 3) {
            return null;
        }
        Room room = dungeon.getRoomById(parts[0]);
        if (room == null) {
            return null;
        }
        try {
            return room.getCell(Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
        } catch (InvalidMoveException | NumberFormatException e) {
            return null;
        }
    }

    private void showCenterNotice(String text) {
        if (centerNoticeLabel == null) {
            return;
        }
        centerNoticeLabel.setText(text);
        centerNoticeLabel.setVisible(true);
    }

    private void saveGame() {
        runAction("Guardar", () -> LectorJSON.guardarPartida(dungeon, player, turnManager, "partida_valdris.json"));
    }

    private void loadGame() {
        try {
            LoadedGame loaded = LectorJSON.cargarPartida("partida_valdris.json");
            dungeon = loaded.getDungeon();
            player = loaded.getPlayer();
            turnManager = loaded.getTurnManager();
            selectedEnemy = null;
            selectedItem = null;
            if (board == null) {
                buildGameScreen();
            }
            message("Partida cargada.");
            refresh();
        } catch (GameStateException e) {
            message(e.getMessage());
            refresh();
        }
    }

    private void placePlayer(Room room) {
        try {
            room.getCell(player.getFilaActual(), player.getColActual()).setUnit(player);
        } catch (InvalidMoveException e) {
            player.setPosicion(1, 1);
            try {
                room.getCell(1, 1).setUnit(player);
            } catch (InvalidMoveException ignored) {
                // La sala generada siempre tiene zona interior.
            }
        }
    }

    private void discardInvalidSelections(Room room) {
        if (selectedEnemy != null && (!selectedEnemy.isVivo() || !room.getEnemigos().contains(selectedEnemy))) {
            selectedEnemy = null;
        }
    }

    private void message(String text) {
        if (messageLabel != null) {
            messageLabel.setText(text == null ? "" : text);
        }
    }

    private String resolveStylesheet() {
        if (getClass().getResource("/Valdris/ui/styles/valdris.css") != null) {
            return getClass().getResource("/Valdris/ui/styles/valdris.css").toExternalForm();
        }
        return Paths.get("src", "Valdris", "ui", "styles", "valdris.css").toUri().toString();
    }

    public static void main(String[] args) {
        launch(args);
    }

    @FunctionalInterface
    private interface GameAction {
        void run() throws InvalidMoveException, InvalidAttackException, GameStateException;
    }
}
