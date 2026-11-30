package menu.views;

import static menu.views.LobbyParts.COLUMN_WIDTH;
import static menu.views.LobbyParts.card;
import static menu.views.LobbyParts.fixHeight;
import static menu.views.LobbyParts.label;

import java.awt.GridBagConstraints;
import java.awt.Insets;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.util.List;
import java.util.function.IntConsumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

import network.RoomMember;
import ui.components.RoundedPanel;
import ui.components.SegmentedControl;
import ui.components.ThemedButton;
import ui.components.ThemedButton.Kind;
import ui.theme.Theme;

// 온라인 방 만들기 화면 레이아웃. 동작은 RoomHostScreen이 담당
public class P2PHostView extends JPanel {

    private final SegmentedControl modeControl;
    private final JPanel addressList = new JPanel();
    private final JPanel rosterList = new JPanel();
    private final JLabel status = label(" ", Theme.body(14, Font.PLAIN), Theme.TEXT_SOFT);
    private final JLabel modeDescription = label(" ", Theme.body(13, Font.PLAIN), Theme.TEXT_MUTED);
    private final ThemedButton primaryButton = new ThemedButton("방 열기", Kind.PRIMARY);
    private final ThemedButton addBotButton = new ThemedButton("봇 추가", Kind.SECONDARY);
    private final ThemedButton backButton = new ThemedButton("뒤로", Kind.SECONDARY);

    public P2PHostView(String[] modeLabels, int port, IntConsumer onModePick,
                       Runnable onPrimary, Runnable onAddBot, Runnable onBack) {
        setBackground(Theme.BG);
        setPreferredSize(new Dimension(960, 720));
        setLayout(new GridBagLayout());

        JPanel col = new JPanel() {
            @Override
            public Dimension getPreferredSize() {
                Dimension size = super.getPreferredSize();
                return new Dimension(COLUMN_WIDTH, size.height);
            }
        };

        col.setOpaque(false);
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));

        col.add(label("방 만들기", Theme.body(28, Font.BOLD), Theme.TEXT));
        col.add(label("방을 열고 상대에게 아래 주소를 알려 주세요", Theme.body(14, Font.PLAIN), Theme.TEXT_MUTED));
        col.add(Box.createVerticalStrut(20));

        // 게임 방식
        RoundedPanel modeCard = card();
        modeCard.add(label("게임 방식", Theme.body(15, Font.BOLD), Theme.TEXT));
        modeCard.add(Box.createVerticalStrut(10));
        modeControl = new SegmentedControl(modeLabels, onModePick);
        modeControl.setAlignmentX(Component.LEFT_ALIGNMENT);
        modeCard.add(modeControl);
        modeCard.add(Box.createVerticalStrut(8));
        modeCard.add(modeDescription);
        col.add(fixHeight(modeCard));
        col.add(Box.createVerticalStrut(14));

        // 내 주소 (게임 보드처럼 검은 상자)
        RoundedPanel addressCard = card();
        addressCard.add(label("내 주소", Theme.body(15, Font.BOLD), Theme.TEXT));
        addressCard.add(Box.createVerticalStrut(10));
        RoundedPanel lcd = new RoundedPanel(Theme.BOARD_BG, Theme.OUTLINE, Theme.RADIUS);
        lcd.setLayout(new BoxLayout(lcd, BoxLayout.Y_AXIS));
        lcd.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        lcd.setAlignmentX(Component.LEFT_ALIGNMENT);
        addressList.setOpaque(false);
        addressList.setLayout(new BoxLayout(addressList, BoxLayout.Y_AXIS));
        addressList.setAlignmentX(Component.LEFT_ALIGNMENT);
        lcd.add(addressList);
        lcd.add(Box.createVerticalStrut(6));
        lcd.add(label("PORT " + port, Theme.display(14), Theme.TEXT_MUTED));
        addressCard.add(lcd);
        addressCard.add(Box.createVerticalStrut(10));
        addressCard.add(label("상대는 '온라인 참여하기'에서 이 주소를 입력하면 돼요.",
                Theme.body(13, Font.PLAIN), Theme.TEXT_MUTED));
        addressCard.add(label("처음 방을 열 때 Windows 방화벽 허용 창이 뜨면 '허용'을 눌러 주세요.",
                Theme.body(13, Font.PLAIN), Theme.TEXT_MUTED));
        col.add(addressCard);
        col.add(Box.createVerticalStrut(16));

        // 참가자 목록 (호스트 포함)
        RoundedPanel rosterCard = card();
        rosterCard.add(label("참가자", Theme.body(15, Font.BOLD), Theme.TEXT));
        rosterCard.add(Box.createVerticalStrut(8));
        // 참가자가 많아도 버튼이 밀리지 않도록 목록 영역은 고정 높이 + 스크롤
        rosterCard.add(LobbyParts.rosterScroll(rosterList));
        col.add(fixHeight(rosterCard));
        col.add(Box.createVerticalStrut(16));

        col.add(status);
        col.add(Box.createVerticalStrut(12));

        primaryButton.addActionListener(e -> onPrimary.run());
        addBotButton.addActionListener(e -> onAddBot.run());
        backButton.addActionListener(e -> onBack.run());
        col.add(LobbyParts.buttonRow(primaryButton, addBotButton, backButton));
        col.add(Box.createVerticalStrut(16));
        col.add(label("← → 방식 선택   Ctrl+Enter 방 열기/시작/취소   Esc 뒤로", Theme.body(13, Font.PLAIN), Theme.TEXT_MUTED));
        for (Component c : col.getComponents()) {
            if (c instanceof javax.swing.JComponent jc) {
                jc.setAlignmentX(Component.LEFT_ALIGNMENT);
            }
        }
        GridBagConstraints columnConstraints = new GridBagConstraints();
        columnConstraints.gridx = 0;
        columnConstraints.gridy = 0;
        add(col, columnConstraints);
    }

    public void setAddresses(List<String> addresses) {
        addressList.removeAll();
        if (addresses.isEmpty()) {
            addressList.add(label("IP를 찾지 못했어요", Theme.body(18, Font.BOLD), Theme.TEXT));
            addressList.add(label("네트워크 연결을 확인해 주세요", Theme.body(13, Font.PLAIN), Theme.TEXT_MUTED));
        } else {
            // 첫 번째(실제 랜카드일 가능성이 높은) 주소를 크게, 나머지는 작게
            addressList.add(label(addresses.get(0), Theme.display(30), Theme.TEXT));
            for (int i = 1; i < Math.min(addresses.size(), 3); i++) {
                addressList.add(label(addresses.get(i), Theme.display(16), Theme.TEXT_MUTED));
            }
        }
        revalidate();
        repaint();
    }

    public void setModeIndex(int index) {
        modeControl.setSelectedIndex(index);
    }

    // 고른 방식의 규칙 한 줄 설명
    public void setModeDescription(String text) {
        modeDescription.setText(text);
    }

    // 참가자 목록을 갱신한다. mySlot 위치에는 "(나)"를 붙인다.
    public void setRoster(List<RoomMember> members, int mySlot) {
        LobbyParts.fillRoster(rosterList, members, mySlot);
    }

    public void setModeEnabled(boolean enabled) {
        modeControl.setEnabled(enabled);
    }

    public void setPrimary(String text, boolean enabled) {
        primaryButton.setText(text);
        primaryButton.setEnabled(enabled);
        repaint();
    }

    public void setStatus(String text, boolean warning) {
        LobbyParts.setStatus(status, text, warning);
    }

    public void addChatPanel(LobbyChatPanel chatPanel) {
        GridBagConstraints constraints = new GridBagConstraints();

        // 기존 방 설정 오른쪽에 배치
        constraints.gridx = 1;
        constraints.gridy = 0;

        // 왼쪽 설정과 채팅 사이에 24픽셀 간격
        constraints.insets = new Insets(0, 24, 0, 0);

        // 기존 설정 영역의 높이에 맞춰 채팅 패널을 늘림
        constraints.fill = GridBagConstraints.VERTICAL;

        add(chatPanel, constraints);
        revalidate();
        repaint();
    }
}
