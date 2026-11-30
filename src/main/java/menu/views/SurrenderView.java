package menu.views;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridBagLayout;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import ui.components.RoundedPanel;
import ui.components.ThemedButton;
import ui.components.ThemedButton.Kind;
import ui.theme.Theme;

// 네트워크 대전 중 ESC로 여는 항복 확인 화면. 게임 루프는 멈추지 않고 조작만 막는다.
public class SurrenderView extends JPanel {

    private static final Color DIM = new Color(0, 0, 0, 170);

    private final Runnable onContinue;
    private final Runnable onSurrender;
    private final ThemedButton[] buttons = new ThemedButton[2];
    private int selectedIndex;

    public SurrenderView(Runnable onContinue, Runnable onSurrender) {
        this.onContinue = onContinue;
        this.onSurrender = onSurrender;

        setOpaque(false);
        setLayout(new GridBagLayout());
        setFocusable(true);

        RoundedPanel card = new RoundedPanel(Theme.CARD, Theme.OUTLINE, Theme.RADIUS);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(28, 32, 28, 32));

        card.add(centered(label("항복하시겠습니까?", Theme.body(26, Font.BOLD), Theme.TEXT)));
        card.add(Box.createVerticalStrut(6));
        card.add(centered(label("항복하면 이 판에서 탈락하고 로비로 돌아갑니다", Theme.body(13, Font.PLAIN), Theme.TEXT_MUTED)));
        card.add(Box.createVerticalStrut(18));

        String[] labels = {"계속하기", "항복"};
        Kind[] kinds = {Kind.PRIMARY, Kind.SECONDARY};
        Runnable[] actions = {onContinue, onSurrender};
        for (int i = 0; i < labels.length; i++) {
            ThemedButton b = new ThemedButton(labels[i], kinds[i]);
            b.setFocusable(false);   // 키 입력은 이 화면이 받도록
            b.setAlignmentX(Component.CENTER_ALIGNMENT);
            Dimension d = new Dimension(296, i == 0 ? 50 : 46);
            b.setPreferredSize(d);
            b.setMaximumSize(d);
            Runnable action = actions[i];
            b.addActionListener(e -> action.run());
            buttons[i] = b;
            if (i > 0) card.add(Box.createVerticalStrut(10));
            card.add(b);
        }
        add(card);

        // 카드 바깥 클릭이 아래 게임 화면으로 전달되지 않도록 막음
        addMouseListener(new MouseAdapter() { });
        addKeyListener(new SurrenderKeyListener());
        updateSelection();
    }

    @Override
    protected void paintComponent(Graphics g) {
        g.setColor(DIM);
        g.fillRect(0, 0, getWidth(), getHeight());
        super.paintComponent(g);
    }

    private void updateSelection() {
        for (int i = 0; i < buttons.length; i++) {
            buttons[i].setSelected(i == selectedIndex);
        }
        repaint();
    }

    private static JComponent centered(JComponent c) {
        c.setAlignmentX(Component.CENTER_ALIGNMENT);
        return c;
    }

    private static JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(color);
        return l;
    }

    private class SurrenderKeyListener extends KeyAdapter {
        @Override
        public void keyPressed(KeyEvent event) {
            switch (event.getKeyCode()) {
                case KeyEvent.VK_UP, KeyEvent.VK_LEFT -> {
                    selectedIndex = (selectedIndex - 1 + buttons.length) % buttons.length;
                    updateSelection();
                }
                case KeyEvent.VK_DOWN, KeyEvent.VK_RIGHT -> {
                    selectedIndex = (selectedIndex + 1) % buttons.length;
                    updateSelection();
                }
                case KeyEvent.VK_ENTER -> {
                    if (selectedIndex == 0) {
                        onContinue.run();
                    } else {
                        onSurrender.run();
                    }
                }
                default -> { }
            }
        }

        // ESC는 떼는 순간에 닫는다. 누르는 순간 닫으면 같은 입력이 게임 조작으로 다시 해석될 수 있다.
        @Override
        public void keyReleased(KeyEvent event) {
            if (event.getKeyCode() == KeyEvent.VK_ESCAPE) {
                onContinue.run();
            }
        }
    }
}
