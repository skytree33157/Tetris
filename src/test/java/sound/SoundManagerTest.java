package sound;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineUnavailableException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import menu.settings.AppSettings;

class SoundManagerTest {

    private final AppSettings settings = AppSettings.getInstance();
    private final List<TestClip> clips = new ArrayList<>();
    private SoundManager sound;
    private boolean originalSoundEnabled;
    private int originalBgmVolume;
    private int originalSfxVolume;

    @BeforeEach
    void setUp() {
        originalSoundEnabled = settings.isSoundEnabled();
        originalBgmVolume = settings.getBgmVolume();
        originalSfxVolume = settings.getSfxVolume();
        settings.setSoundEnabled(true);
        settings.setBgmVolume(0);
        settings.setSfxVolume(0);
        sound = new SoundManager(() -> {
            TestClip clip = new TestClip();
            clips.add(clip);
            return clip.proxy;
        });
    }

    @AfterEach
    void restoreSettings() {
        settings.setSoundEnabled(originalSoundEnabled);
        settings.setBgmVolume(originalBgmVolume);
        settings.setSfxVolume(originalSfxVolume);
    }

    @Test
    void unavailableDeviceKeepsPlaybackSilent() {
        TestClip opened = new TestClip();
        SoundManager silent = new SoundManager(() -> {
            if (!opened.open) {
                return opened.proxy;
            }
            throw new LineUnavailableException("No more audio lines");
        });

        assertTrue(opened.closed);
        assertFalse(silent.isAvailable());
        assertDoesNotThrow(() -> {
            for (SoundEvent event : SoundEvent.values()) {
                silent.play(event);
            }
            silent.startBgm();
            silent.setBgmPaused(true);
            silent.setBgmPaused(false);
            silent.ensureBgm();
            silent.applySettings();
            silent.stopBgm();
        });
        assertFalse(silent.isBgmPlaying());
    }

    @Test
    void startAndStopBgm() {
        sound.startBgm();

        assertTrue(sound.isBgmPlaying());
        assertTrue(bgm().running);
        assertEquals(Clip.LOOP_CONTINUOUSLY, bgm().loopCount);
        sound.stopBgm();
        assertFalse(sound.isBgmPlaying());
        assertFalse(bgm().running);
        assertEquals(0, bgm().framePosition);
    }

    @Test
    void ensureBgmStartsOnlyWhenStopped() {
        sound.ensureBgm();
        bgm().framePosition = 120;

        sound.ensureBgm();

        assertTrue(sound.isBgmPlaying());
        assertEquals(1, bgm().loopCalls);
        assertEquals(120, bgm().framePosition);
    }

    @Test
    void pausedBgmResumesAtTheSamePosition() {
        sound.startBgm();
        bgm().framePosition = 120;
        sound.setBgmPaused(true);
        sound.setBgmPaused(true);
        assertFalse(bgm().running);
        assertEquals(120, bgm().framePosition);

        sound.setBgmPaused(false);
        sound.setBgmPaused(false);

        assertTrue(bgm().running);
        assertEquals(2, bgm().loopCalls);
        assertEquals(120, bgm().framePosition);
    }

    @Test
    void effectsRotateThroughThePoolAndUseTheConfiguredVolume() {
        settings.setSfxVolume(50);
        SoundEvent event = SoundEvent.MOVE;
        int poolSize = (clips.size() - 1) / SoundEvent.values().length;
        List<TestClip> pool = clips.subList(event.ordinal() * poolSize, (event.ordinal() + 1) * poolSize);
        TestClip first = pool.getFirst();
        first.framePosition = 120;

        for (TestClip ignored : pool) {
            sound.play(event);
        }

        for (TestClip clip : pool) {
            assertEquals(1, clip.startCalls);
            assertEquals(-6.02f, clip.gain.getValue(), 0.01f);
        }
        assertEquals(0, first.framePosition);
        sound.play(event);
        assertEquals(2, first.startCalls);

        settings.setSoundEnabled(false);
        sound.play(event);
        assertEquals(poolSize + 1, pool.stream().mapToInt(clip -> clip.startCalls).sum());
    }

    @Test
    void disabledSoundDoesNotStartBgm() {
        settings.setSoundEnabled(false);
        sound.startBgm();
        sound.ensureBgm();
        assertFalse(sound.isBgmPlaying());
        assertEquals(0, bgm().loopCalls);
    }

    @Test
    void resumeWithoutStartDoesNothing() {
        sound.setBgmPaused(false);
        assertFalse(sound.isBgmPlaying());
        assertEquals(0, bgm().loopCalls);
    }

    @Test
    void volumeToDecibel() {
        assertEquals(-80f, SoundManager.toDecibel(0, -80f, 6f));
        assertEquals(0f, SoundManager.toDecibel(100, -80f, 6f), 1e-4);
        assertEquals(-6.02f, SoundManager.toDecibel(50, -80f, 6f), 0.01f);
        assertEquals(-10f, SoundManager.toDecibel(1, -10f, 6f));
    }

    @Test
    void applySettingsFollowsSoundToggle() {
        sound.startBgm();
        settings.setBgmVolume(50);
        sound.applySettings();
        assertEquals(-6.02f, bgm().gain.getValue(), 0.01f);
        assertEquals(1, bgm().loopCalls);

        settings.setSoundEnabled(false);
        sound.applySettings();
        assertFalse(sound.isBgmPlaying());
        assertFalse(bgm().running);

        settings.setSoundEnabled(true);
        sound.applySettings();
        assertTrue(sound.isBgmPlaying());
        assertEquals(2, bgm().loopCalls);
    }

    private TestClip bgm() {
        return clips.getLast();
    }

    private static final class TestClip {
        final FloatControl gain = new FloatControl(
                FloatControl.Type.MASTER_GAIN, -80f, 6f, 0.1f, 0, 0f, "dB") {};
        boolean open;
        boolean closed;
        boolean running;
        int framePosition;
        int startCalls;
        int loopCount;
        int loopCalls;

        final Clip proxy = (Clip) Proxy.newProxyInstance(Clip.class.getClassLoader(),
                new Class<?>[] {Clip.class}, (ignored, method, args) -> {
                    switch (method.getName()) {
                        case "open" -> open = true;
                        case "close" -> closed = true;
                        case "start" -> {
                            startCalls++;
                            running = true;
                        }
                        case "loop" -> {
                            loopCalls++;
                            loopCount = (int) args[0];
                            running = true;
                        }
                        case "stop" -> running = false;
                        case "setFramePosition" -> framePosition = (int) args[0];
                        case "isRunning" -> { return running; }
                        case "isControlSupported" -> { return args[0] == FloatControl.Type.MASTER_GAIN; }
                        case "getControl" -> { return gain; }
                        default -> throw new UnsupportedOperationException(method.getName());
                    }
                    return null;
                });
    }
}
