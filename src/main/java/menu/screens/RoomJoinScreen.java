package menu.screens;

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

import menu.RoomGameController;
import menu.RoomGameRunner;
import menu.views.LobbyChatPanel;
import menu.views.P2PJoinView;
import network.RecentPeerStore;
import network.RoomMember;
import network.RoomProtocol;

public class RoomJoinScreen extends JFrame {

    private static final long serialVersionUID = 1L;

    private final P2PJoinView view;
    private final LobbyChatPanel chatPanel;
    private final RecentPeerStore recentPeers = new RecentPeerStore();

    private RoomGameController controller;
    private int connectionGeneration;

    private boolean connecting;
    private boolean joined;
    private boolean ready;
    private boolean left;

    public RoomJoinScreen() {
        super("TFSE - 온라인 참여");
        ui.AppIcon.apply(this);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);

        chatPanel = new LobbyChatPanel(
                RoomProtocol.MAX_CHAT_LENGTH,
                this::sendChat
        );

        view = new P2PJoinView(
                this::connect,
                this::back,
                this::pickRecent,
                address -> {
                    if (left || connecting || joined) {
                        return;
                    }

                    pickRecent(address);
                    connect();
                }
        );

        view.addChatPanel(chatPanel);

        List<String> recent = loadRecent();
        view.setRecentAddresses(recent);

        if (!recent.isEmpty()) {
            view.getAddressField().setText(recent.get(0));
        }

        setContentPane(view);
        setResizable(false);
        pack();
        setLocationRelativeTo(null);

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(
                        KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                        "room.join.back"
                );

        getRootPane().getActionMap().put(
                "room.join.back",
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
                        "room.join.primary"
                );

        getRootPane().getActionMap().put(
                "room.join.primary",
                new AbstractAction() {
                    @Override
                    public void actionPerformed(
                            java.awt.event.ActionEvent event) {
                        connect();
                    }
                }
        );

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent event) {
                view.getAddressField().requestFocusInWindow();
                view.getAddressField().selectAll();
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

                        if (!isCurrentConnection(generation)) {
                            return;
                        }

                        boolean firstConnection = !joined;

                        connecting = false;
                        joined = true;
                        ready =
                                mySlot >= 0
                                && mySlot < members.size()
                                && members.get(mySlot).ready();

                        view.setJoined(ready);
                        view.setRoster(members, mySlot);
                        view.setStatus(
                                ready
                                        ? "준비 완료했어요. 해제하려면 준비 해제를 누르세요."
                                        : "방에 접속했어요. 준비 버튼을 눌러 주세요.",
                                false
                        );

                        chatPanel.setChatEnabled(true);

                        if (firstConnection) {
                            chatPanel.focusInput();
                        }
                    }

                    @Override
                    public void onChat(String message) {
                        if (isCurrentConnection(generation)) {
                            chatPanel.appendRemoteMessage(message);
                        }
                    }

                    @Override
                    public void onGameStarting() {
                        if (!isCurrentConnection(generation)) {
                            return;
                        }

                        // 게임에서도 같은 Controller와 연결을 사용한다. 창은 숨겨 두고 대전 후 같은 방으로 돌아온다.
                        chatPanel.setChatEnabled(false);
                        setVisible(false);
                    }

                    @Override
                    public void onReturnToLobby() {
                        if (!isCurrentConnection(generation)) {
                            return;
                        }

                        chatPanel.setChatEnabled(true);
                        setVisible(true);
                        requestFocusInWindow();
                    }

                    @Override
                    public void onFailure(String message) {
                        if (!isCurrentConnection(generation)) {
                            return;
                        }

                        resetConnecting(message);
                    }

                    @Override
                    public void onLobbyDisconnected(String message) {
                        if (!isCurrentConnection(generation)) {
                            return;
                        }

                        resetConnecting(
                                "방장과의 연결이 끊어졌어요. 다시 접속해 주세요."
                        );
                    }
                }
        );
    }

    private boolean isCurrentConnection(int generation) {
        return !left
                && isDisplayable()
                && connectionGeneration == generation;
    }

    private static List<String> loadRecent() {
        try {
            return new RecentPeerStore().load();
        } catch (IOException exception) {
            return List.of();
        }
    }

    private void pickRecent(String address) {
        if (!left && !connecting && !joined) {
            view.setAddress(address);
        }
    }

    private void connect() {
        if (connecting || left) {
            return;
        }

        if (joined) {
            toggleReady();
            return;
        }

        String address = view.getAddress();
        if (address.isEmpty()) {
            view.setStatus("주소를 입력해 주세요.", true);
            return;
        }

        chatPanel.resetChat();

        int generation = ++connectionGeneration;
        controller = createController(generation);

        connecting = true;
        joined = false;
        ready = false;

        view.setConnecting(true);
        view.setStatus("연결 중...", false);

        RoomGameRunner.join(
                address,
                RoomGameRunner.defaultPlayerName(),
                controller,
                recentPeers
        );
    }

    private void toggleReady() {
        RoomGameController target = controller;

        if (!joined || target == null || left) {
            return;
        }

        if (ready) {
            target.sendCancelReady();
            view.setStatus("준비 해제 요청 중...", false);
        } else {
            target.sendReady();
            view.setStatus("준비 요청 중...", false);
        }

        // 실제 준비 상태와 버튼은 onRoster()에서 갱신한다.
        chatPanel.focusInput();
    }

    private void sendChat(String message) {
        RoomGameController target = controller;
        int generation = connectionGeneration;

        if (!isCurrentConnection(generation)
                || !joined
                || target == null) {

            chatPanel.sendFailed("방에 접속한 뒤 전송해 주세요.");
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
                if (!isCurrentConnection(generation)
                        || controller != target
                        || !joined) {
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

    private void closeConnection() {
        connectionGeneration++;

        RoomGameController previous = controller;
        controller = null;

        if (previous != null) {
            previous.close();
        }

        connecting = false;
        joined = false;
        ready = false;
    }

    private void resetConnecting(String message) {
        closeConnection();

        // 마지막 수신 내용은 남겨 두고 입력만 비활성화한다.
        chatPanel.setChatEnabled(false);
        view.setRoster(List.of(), -1);
        view.setConnecting(false);
        view.setStatus(message, true);
        view.getAddressField().requestFocusInWindow();
    }

    private void back() {
        if (left) {
            return;
        }

        left = true;
        closeConnection();
        chatPanel.setChatEnabled(false);

        dispose();
        new BattleMenuScreen().setVisible(true);
    }
}