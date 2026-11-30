package menu.screens;

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutionException;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.KeyStroke;
import javax.swing.SwingWorker;

import game.BattleSettings;
import menu.BattleModes;
import menu.RoomGameController;
import menu.RoomGameRunner;
import menu.views.LobbyChatPanel;
import menu.views.P2PHostView;
import network.LocalAddresses;
import network.RoomMember;
import network.RoomProtocol;

public class RoomHostScreen extends JFrame {

    private static final long serialVersionUID = 1L;

    private static final int MIN_PLAYERS_TO_START = 2;
    private static final String OPEN_TEXT = "방 열기";
    private static final String START_TEXT = "게임 시작";
    private static final String CANCEL_READY_TEXT = "준비 해제";

    private final P2PHostView view;
    private final LobbyChatPanel chatPanel;

    private RoomGameController controller;
    private RoomGameRunner.HostHandle hostHandle;

    private int modeIndex;
    private int playerCount;
    private int roomGeneration;

    private boolean startRequested;
    private boolean left;

    public RoomHostScreen() {
        super("TFSE - 방 만들기");
        ui.AppIcon.apply(this);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);

        chatPanel = new LobbyChatPanel(
                RoomProtocol.MAX_CHAT_LENGTH,
                this::sendChat
        );

        view = new P2PHostView(
                BattleModes.labels(),
                RoomProtocol.DEFAULT_PORT,
                this::pickMode,
                this::togglePrimary,
                this::addBot,
                this::back
        );

        view.addChatPanel(chatPanel);
        view.setAddresses(LocalAddresses.siteLocalIPv4());
        view.setModeIndex(modeIndex);
        view.setModeDescription(BattleModes.description(modeIndex));
        view.setPrimary(OPEN_TEXT, true);

        setContentPane(view);
        setResizable(false);
        pack();
        setLocationRelativeTo(null);

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent event) {
                switch (event.getKeyCode()) {
                    case KeyEvent.VK_LEFT ->
                            pickMode(Math.floorMod(
                                    modeIndex - 1,
                                    BattleModes.count()
                            ));

                    case KeyEvent.VK_RIGHT ->
                            pickMode(Math.floorMod(
                                    modeIndex + 1,
                                    BattleModes.count()
                            ));

                    case KeyEvent.VK_ENTER -> {
                        if (event.getModifiersEx() == 0) {
                            togglePrimary();
                            event.consume();
                        }
                    }

                    default -> {
                    }
                }
            }
        });

        setFocusable(true);

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(
                        KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                        "room.host.back"
                );

        getRootPane().getActionMap().put(
                "room.host.back",
                new AbstractAction() {
                    @Override
                    public void actionPerformed(
                            java.awt.event.ActionEvent event) {
                        back();
                    }
                }
        );

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(
                        KeyStroke.getKeyStroke(
                                KeyEvent.VK_ENTER,
                                KeyEvent.CTRL_DOWN_MASK
                        ),
                        "room.host.primary"
                );

        getRootPane().getActionMap().put(
                "room.host.primary",
                new AbstractAction() {
                    @Override
                    public void actionPerformed(
                            java.awt.event.ActionEvent event) {
                        togglePrimary();
                    }
                }
        );

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent event) {
                requestFocusInWindow();
            }

            @Override
            public void windowClosing(WindowEvent event) {
                back();
            }
        });
    }

    private RoomGameController createController(int generation) {
        return new RoomGameController(
                new RoomGameController.LobbyListener() {
                    @Override
                    public void onRoster(
                            List<RoomMember> members,
                            int mySlot) {

                        if (!isCurrentRoom(generation)) {
                            return;
                        }

                        boolean firstRoster = playerCount == 0;

                        playerCount = members.size();
                        view.setRoster(members, mySlot);

                        startRequested =
                                mySlot >= 0
                                && mySlot < members.size()
                                && members.get(mySlot).ready();

                        chatPanel.setChatEnabled(true);
                        refreshLobbyControls();

                        if (firstRoster) {
                            chatPanel.focusInput();
                        }
                    }

                    @Override
                    public void onChat(String message) {
                        if (isCurrentRoom(generation)) {
                            chatPanel.appendRemoteMessage(message);
                        }
                    }

                    @Override
                    public void onGameStarting() {
                        if (!isCurrentRoom(generation)) {
                            return;
                        }

                        // 게임 Controller와 서버는 계속 사용한다. 창은 숨겨 두고 대전 후 같은 방으로 돌아온다.
                        chatPanel.setChatEnabled(false);
                        setVisible(false);
                    }

                    @Override
                    public void onReturnToLobby() {
                        if (!isCurrentRoom(generation)) {
                            return;
                        }

                        chatPanel.setChatEnabled(true);
                        setVisible(true);
                        requestFocusInWindow();
                    }

                    @Override
                    public void onFailure(String message) {
                        if (!isCurrentRoom(generation)) {
                            return;
                        }

                        resetRoom();
                        view.setStatus(message, true);
                    }

                    @Override
                    public void onLobbyDisconnected(String message) {
                        if (!isCurrentRoom(generation)) {
                            return;
                        }

                        resetRoom();
                        view.setStatus(
                                "연결이 끊어졌어요. 다시 방을 열어 주세요.",
                                true
                        );
                    }
                }
        );
    }

    private boolean isCurrentRoom(int generation) {
        return !left
                && isDisplayable()
                && roomGeneration == generation;
    }

    private void pickMode(int index) {
        if (left || startRequested) {
            return;
        }

        modeIndex = index;
        view.setModeIndex(index);
        view.setModeDescription(BattleModes.description(index));
        requestFocusInWindow();
    }

    private void togglePrimary() {
        if (left) {
            return;
        }

        if (hostHandle == null) {
            openRoom();
        } else if (startRequested) {
            cancelReady();
        } else {
            startGame();
        }

        if (playerCount > 0) {
            chatPanel.focusInput();
        } else {
            requestFocusInWindow();
        }
    }

    private void openRoom() {
        chatPanel.resetChat();

        int generation = ++roomGeneration;
        controller = createController(generation);

        try {
            hostHandle = RoomGameRunner.openRoom(
                    RoomGameRunner.defaultPlayerName(),
                    controller
            );
        } catch (IOException exception) {
            resetRoom();
            view.setStatus(
                    RoomGameRunner.describeFailure(exception),
                    true
            );
            return;
        }

        refreshLobbyControls();
    }

    private void refreshLobbyControls() {
        view.setModeEnabled(!startRequested);

        if (hostHandle == null) {
            view.setPrimary(OPEN_TEXT, true);
            return;
        }

        view.setPrimary(
                startRequested ? CANCEL_READY_TEXT : START_TEXT,
                startRequested || playerCount >= MIN_PLAYERS_TO_START
        );

        if (startRequested) {
            view.setStatus(
                    "모든 참가자가 준비 완료하면 게임이 시작돼요.",
                    false
            );
        } else {
            view.setStatus(
                    playerCount >= MIN_PLAYERS_TO_START
                            ? "참가자가 모였어요. 게임 시작을 누르세요."
                            : "상대가 접속하기를 기다리는 중이에요.",
                    false
            );
        }
    }

    private void startGame() {
        if (hostHandle == null
                || startRequested
                || playerCount < MIN_PLAYERS_TO_START) {
            return;
        }

        BattleSettings settings = BattleModes.settings(modeIndex);

        if (!hostHandle.startGame(
                settings.getGameMode(),
                settings.getTimeLimitSeconds())) {

            view.setStatus(
                    "게임을 시작할 수 없어요. 다시 시도해 주세요.",
                    true
            );
            return;
        }

        startRequested = true;
        refreshLobbyControls();
    }

    private void cancelReady() {
        if (hostHandle == null || !startRequested) {
            return;
        }

        if (hostHandle.cancelReady()) {
            startRequested = false;
            refreshLobbyControls();
        }
    }

    // 게임 시작 전에만 봇을 추가한다. 실제 목록 갱신은 서버 roster 브로드캐스트로 반영된다.
    private void addBot() {
        if (hostHandle == null || startRequested) {
            return;
        }

        if (!hostHandle.addBot()) {
            view.setStatus("봇을 추가할 수 없어요. 방이 가득 찼거나 게임이 진행 중이에요.", true);
        }
    }

    private void sendChat(String message) {
        RoomGameController target = controller;
        int generation = roomGeneration;

        if (!isCurrentRoom(generation)
                || target == null
                || hostHandle == null
                || playerCount == 0) {

            chatPanel.sendFailed("방에 연결된 뒤 전송해 주세요.");
            return;
        }

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws IOException {
                target.sendChat(message);
                return null;
            }

            @Override
            protected void done() {
                if (!isCurrentRoom(generation)
                        || controller != target) {
                    return;
                }

                try {
                    get();
                    chatPanel.sendSucceeded(message);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    chatPanel.sendFailed(
                            "전송 결과를 확인하지 못했어요."
                    );
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    chatPanel.sendFailed(
                            cause == null ? null : cause.getMessage()
                    );
                }
            }
        }.execute();
    }

    private void resetRoom() {
        roomGeneration++;

        RoomGameController previousController = controller;
        RoomGameRunner.HostHandle previousHandle = hostHandle;

        controller = null;
        hostHandle = null;

        if (previousController != null) {
            previousController.close();
        }
        if (previousHandle != null) {
            previousHandle.cancel();
        }

        playerCount = 0;
        startRequested = false;

        // 마지막 수신 내용은 남겨 두고 입력만 비활성화한다.
        chatPanel.setChatEnabled(false);
        view.setRoster(List.of(), -1);
        refreshLobbyControls();
    }

    private void back() {
        if (left) {
            return;
        }

        left = true;
        resetRoom();
        dispose();
        new BattleMenuScreen().setVisible(true);
    }
}