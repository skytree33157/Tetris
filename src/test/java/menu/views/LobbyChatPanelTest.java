package menu.views;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import network.RoomProtocol;

class LobbyChatPanelTest {

    private LobbyChatPanel panel;
    private JTextArea history;
    private JTextField input;

    private final List<String> sentMessages = new ArrayList<>();

    @BeforeEach
    void setUp() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            panel = new LobbyChatPanel(
                    RoomProtocol.MAX_CHAT_LENGTH,
                    sentMessages::add
            );

            history = findComponent(panel, JTextArea.class);
            input = findComponent(panel, JTextField.class);

            assertNotNull(history);
            assertNotNull(input);
        });
    }

    @Test
    void keepsLatestHundredRemoteMessages() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (int i = 1; i <= 100; i++) {
                panel.appendRemoteMessage("메시지 " + i);
            }

            assertEquals(100L, history.getText().lines().count());
            assertTrue(
                    history.getText().startsWith("[상대] 메시지 1\n")
            );

            panel.appendRemoteMessage("메시지 101");

            List<String> expected = new ArrayList<>();

            for (int i = 2; i <= 101; i++) {
                expected.add("[상대] 메시지 " + i);
            }

            assertEquals(
                    expected,
                    history.getText().lines().toList()
            );
        });
    }

    @Test
    void countsLocalAndRemoteMessagesTogether() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (int i = 1; i <= 100; i++) {
                panel.appendRemoteMessage("상대 메시지 " + i);
            }

            panel.setChatEnabled(true);
            input.setText("내 새 메시지");
            input.postActionEvent();

            assertEquals(List.of("내 새 메시지"), sentMessages);

            panel.sendSucceeded("내 새 메시지");

            List<String> displayed =
                    history.getText().lines().toList();

            assertEquals(100, displayed.size());
            assertEquals("[상대] 상대 메시지 2", displayed.get(0));
            assertEquals("[나] 내 새 메시지", displayed.get(99));
        });
    }

    @Test
    void resetClearsHistoryDraftAndPendingSend() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            panel.appendRemoteMessage("이전 방의 기록");
            panel.setChatEnabled(true);

            input.setText("전송 중인 메시지");
            input.postActionEvent();

            assertFalse(input.isEnabled());

            panel.resetChat();

            assertEquals("", history.getText());
            assertEquals("", input.getText());
            assertFalse(input.isEnabled());

            // 다시 활성화하면 새 메시지를 전송할 수 있어야 한다.
            panel.setChatEnabled(true);
            assertTrue(input.isEnabled());

            input.setText("새 방의 메시지");
            input.postActionEvent();

            assertEquals(
                    List.of("전송 중인 메시지", "새 방의 메시지"),
                    sentMessages
            );

            panel.sendSucceeded("새 방의 메시지");

            // 내부 기록까지 비웠다면 이전 메시지가 다시 나타나지 않는다.
            assertEquals(
                    "[나] 새 방의 메시지\n",
                    history.getText()
            );
            assertEquals("", input.getText());
            assertTrue(input.isEnabled());
        });
    }

    @Test
    void countsMultilineTextAsOneMessage() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            panel.appendRemoteMessage("첫 번째 줄\n두 번째 줄");

            for (int i = 1; i <= 99; i++) {
                panel.appendRemoteMessage("이후 메시지 " + i);
            }

            // 표시 줄 수가 100줄을 넘어도 메시지는 정확히 100개다.
            assertTrue(
                    history.getText().startsWith(
                            "[상대] 첫 번째 줄\n두 번째 줄\n"
                    )
            );

            panel.appendRemoteMessage("마지막 메시지");

            List<String> expected = new ArrayList<>();

            for (int i = 1; i <= 99; i++) {
                expected.add("[상대] 이후 메시지 " + i);
            }
            expected.add("[상대] 마지막 메시지");

            // 한도를 넘으면 가장    오래된 메시지 전체가 제거돼야 한다.
            assertEquals(
                    String.join("\n", expected) + "\n",
                    history.getText()
            );
        });
    }

    // 패널 안에서 검사할 화면 구성 요소를 찾는다.
    private static <T extends Component> T findComponent(
            Container parent,
            Class<T> type) {

        for (Component child : parent.getComponents()) {
            if (type.isInstance(child)) {
                return type.cast(child);
            }

            if (child instanceof Container container) {
                T found = findComponent(container, type);

                if (found != null) {
                    return found;
                }
            }
        }

        return null;
    }
}