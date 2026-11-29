package menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import network.RoomClient;
import network.RoomMember;
import network.RoomServer;
import network.RoomTestListener;

class RoomLobbyChatTest {

    private final LobbyEvents hostLobby = new LobbyEvents();
    private final LobbyEvents clientLobby = new LobbyEvents();

    private final RoomGameController hostController =
            new RoomGameController(hostLobby);

    private final RoomGameController clientController =
            new RoomGameController(clientLobby);

    private RoomServer server;
    private RoomClient hostConnection;
    private RoomClient clientConnection;

    @BeforeEach
    void setUp() throws Exception {
        server = RoomServer.open(0);

        hostConnection = RoomClient.connect(
                "127.0.0.1",
                server.getPort(),
                "방장",
                hostController
        );
        hostController.attach(hostConnection);

        RoomTestListener.Roster hostRoster =
                await(hostLobby.rosters);

        assertEquals(0, hostRoster.mySlot());

        clientConnection = RoomClient.connect(
                "127.0.0.1",
                server.getPort(),
                "참가자",
                clientController
        );
        clientController.attach(clientConnection);

        RoomTestListener.Roster clientRoster =
                await(clientLobby.rosters);

        assertEquals(1, clientRoster.mySlot());
        assertEquals(2, clientRoster.members().size());
    }

    @AfterEach
    void tearDown() throws Exception {
        try {
            SwingUtilities.invokeAndWait(() -> {
                hostController.close();
                clientController.close();
            });
        } finally {
            if (server != null) {
                server.close();
            }
            if (hostConnection != null) {
                hostConnection.close();
            }
            if (clientConnection != null) {
                clientConnection.close();
            }
        }
    }

    @Test
    void deliversChatInBothDirectionsOnEdt() throws Exception {
        hostController.sendChat("안녕하세요! 방장입니다.");
        clientController.sendChat("반갑습니다! 참가자입니다.");

        assertEquals(
                "1. 방장: 안녕하세요! 방장입니다.",
                await(clientLobby.messages)
        );
        assertEquals(
                "2. 참가자: 반갑습니다! 참가자입니다.",
                await(hostLobby.messages)
        );

        // 화면용 콜백은 Swing 화면 처리 스레드에서 호출돼야 한다.
        assertTrue(hostLobby.allCallbacksOnEdt.get());
        assertTrue(clientLobby.allCallbacksOnEdt.get());
    }

    @Test
    void preservesChatOrder() throws Exception {
        List<String> messages = List.of(
                "첫 번째 메시지",
                "두 번째 메시지",
                "세 번째 메시지"
        );

        for (String message : messages) {
            hostController.sendChat(message);
        }

        for (String expected : messages) {
            assertEquals(
                    "1. 방장: " + expected,
                    await(clientLobby.messages)
            );
        }
    }

    @Test
    void forwardsChatAfterOnlyOnePlayerIsReady() throws Exception {
        clientController.sendReady();

        RoomTestListener.Roster roster =
                await(clientLobby.rosters);

        assertFalse(roster.members().get(0).ready());
        assertTrue(roster.members().get(1).ready());

        clientController.sendChat("준비됐어요!");

        assertEquals(
                "2. 참가자: 준비됐어요!",
                await(hostLobby.messages)
        );

        hostController.sendChat("잠시만 기다려 주세요.");

        assertEquals(
                "1. 방장: 잠시만 기다려 주세요.",
                await(clientLobby.messages)
        );

        SwingUtilities.invokeAndWait(() -> {
            assertFalse(hostController.isRoundActive());
            assertFalse(clientController.isRoundActive());
        });

        assertEquals(1L, hostLobby.gameStarting.getCount());
        assertEquals(1L, clientLobby.gameStarting.getCount());
    }

    @Test
    void preservesQueuedChatBeforeDisconnect() throws Exception {
        CountDownLatch edtBlocked = new CountDownLatch(1);
        CountDownLatch releaseEdt = new CountDownLatch(1);
        AtomicBoolean edtWaitFailed = new AtomicBoolean();

        // 화면 처리를 잠시 멈춰 채팅과 연결 종료가 연달아 도착하는
        // 상황을 일정한 순서로 재현한다.
        SwingUtilities.invokeLater(() -> {
            edtBlocked.countDown();

            try {
                if (!releaseEdt.await(10, TimeUnit.SECONDS)) {
                    edtWaitFailed.set(true);
                }
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                edtWaitFailed.set(true);
            }
        });

        try {
            assertTrue(
                    edtBlocked.await(5, TimeUnit.SECONDS),
                    "화면 스레드 대기 상태를 만들지 못했습니다."
            );

            // 이미 수신한 메시지의 콜백을 직접 호출한다.
            // 실제 화면 반영은 아직 EDT 큐에서 기다리는 상태다.
            clientController.onChat(
                    0,
                    "방장",
                    "연결 종료 직전 메시지"
            );

            clientConnection.close();
            clientController.onDisconnected();
        } finally {
            releaseEdt.countDown();
        }

        // 마지막 채팅을 표시한 다음 연결 종료를 알려야 한다.
        assertEquals("chat", await(clientLobby.events));
        assertEquals("disconnect", await(clientLobby.events));

        assertEquals(
                "1. 방장: 연결 종료 직전 메시지",
                await(clientLobby.messages)
        );

        assertTrue(
                clientLobby.disconnected.await(5, TimeUnit.SECONDS)
        );
        assertFalse(edtWaitFailed.get());
        assertTrue(clientLobby.allCallbacksOnEdt.get());
    }

    private static <T> T await(BlockingQueue<T> events)
            throws InterruptedException {

        T event = events.poll(5, TimeUnit.SECONDS);
        assertNotNull(event, "5초 안에 콜백 결과를 받지 못했습니다.");
        return event;
    }

    // 실제 화면 대신 화면용 콜백을 받아 기록한다.
    private static final class LobbyEvents
            implements RoomGameController.LobbyListener {

        private final BlockingQueue<RoomTestListener.Roster> rosters =
                new LinkedBlockingQueue<>();

        private final BlockingQueue<String> messages =
                new LinkedBlockingQueue<>();

        private final BlockingQueue<String> events =
                new LinkedBlockingQueue<>();

        private final CountDownLatch gameStarting =
                new CountDownLatch(1);

        private final CountDownLatch disconnected =
                new CountDownLatch(1);

        private final AtomicBoolean allCallbacksOnEdt =
                new AtomicBoolean(true);

        @Override
        public void onRoster(List<RoomMember> members, int mySlot) {
            checkEdt();

            rosters.offer(
                    new RoomTestListener.Roster(
                            mySlot,
                            List.copyOf(members)
                    )
            );
        }

        @Override
        public void onChat(String message) {
            checkEdt();
            events.offer("chat");
            messages.offer(message);
        }

        @Override
        public void onGameStarting() {
            checkEdt();
            gameStarting.countDown();
        }

        @Override
        public void onFailure(String message) {
            checkEdt();
            events.offer("failure: " + message);
        }

        @Override
        public void onLobbyDisconnected(String message) {
            checkEdt();
            events.offer("disconnect");
            disconnected.countDown();
        }

        private void checkEdt() {
            if (!SwingUtilities.isEventDispatchThread()) {
                allCallbacksOnEdt.set(false);
            }
        }
    }
}