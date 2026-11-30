package menu.screens;

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.function.Supplier;

import javax.swing.JFrame;

import menu.BattleResult;
import menu.views.BattleResultView;

// 대전 결과 화면: 승패와 양쪽 기록을 보여주고 대전 메뉴/시작 메뉴로 이동
public class BattleResultScreen extends JFrame {

    private static final long serialVersionUID = 1L;

    static final int BATTLE_MENU_INDEX = 0;
    static final int START_MENU_INDEX = 1;
    private static final int REPLAY_INDEX = 2;
    private static final String[] MENU_ITEMS = {"대전 메뉴", "시작 메뉴"};
    private static final String[] COMPUTER_MENU_ITEMS = {"대전 메뉴", "시작 메뉴", "재경기"};
    private static final String[] ROOM_MENU_ITEMS = {"로비"};

    private final BattleResultView view;
    private final Supplier<JFrame> rematch;
    // 온라인 방 결과에서 로비로 돌아갈 때 실행한다. null이면 대전 메뉴로 이동한다.
    private final Runnable toLobby;
    private final String[] menuItems;
    private int selectedIndex = BATTLE_MENU_INDEX;

    public BattleResultScreen(BattleResult result) {
        this(result, null, null);
    }

    BattleResultScreen(BattleResult result, Supplier<JFrame> rematch) {
        this(result, rematch, null);
    }

    // 온라인 방 대전이 끝난 뒤 방 대기실로 돌아가는 결과 화면
    public static BattleResultScreen forRoom(BattleResult result, Runnable toLobby) {
        return new BattleResultScreen(result, null, toLobby);
    }

    private BattleResultScreen(BattleResult result, Supplier<JFrame> rematch, Runnable toLobby) {
        super("TFSE - 대전 결과");
        this.rematch = rematch;
        this.toLobby = toLobby;
        if (toLobby != null) {
            menuItems = ROOM_MENU_ITEMS;
        } else {
            menuItems = rematch == null ? MENU_ITEMS : COMPUTER_MENU_ITEMS;
        }
        ui.AppIcon.apply(this);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);

        view = new BattleResultView(result, menuItems, index -> {
            selectedIndex = index;
            select();
        });
        view.setSelectedIndex(selectedIndex);
        setContentPane(view);
        setResizable(false);
        pack();
        setLocationRelativeTo(null);

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_LEFT, KeyEvent.VK_UP -> move(-1);
                    case KeyEvent.VK_RIGHT, KeyEvent.VK_DOWN -> move(1);
                    case KeyEvent.VK_ENTER -> select();
                    case KeyEvent.VK_ESCAPE -> leaveResult();
                    default -> { }
                }
            }
        });
        setFocusable(true);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                requestFocusInWindow();
            }

            @Override
            public void windowClosing(WindowEvent e) {
                leaveResult();
            }
        });
    }

    // 버튼 선택 위치를 한 칸 옮긴다 (양 끝에서 순환)
    static int next(int from, int step) {
        return next(from, step, MENU_ITEMS.length);
    }

    private static int next(int from, int step, int itemCount) {
        return Math.floorMod(from + step, itemCount);
    }

    private void move(int step) {
        selectedIndex = next(selectedIndex, step, menuItems.length);
        view.setSelectedIndex(selectedIndex);
    }

    private void select() {
        if (toLobby != null) {
            leaveResult();
        } else if (selectedIndex == REPLAY_INDEX && rematch != null) {
            open(rematch.get());
        } else if (selectedIndex == START_MENU_INDEX) {
            open(new StartMenuScreen());
        } else {
            open(new BattleMenuScreen());
        }
    }

    // 방 결과에서는 로비로, 그 외에는 대전 메뉴로 나간다.
    private void leaveResult() {
        if (toLobby != null) {
            dispose();
            toLobby.run();
        } else {
            open(new BattleMenuScreen());
        }
    }

    private void open(JFrame next) {
        dispose();
        next.setVisible(true);
    }
}
