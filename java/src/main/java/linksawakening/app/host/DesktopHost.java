package linksawakening.app.host;

import static org.lwjgl.glfw.GLFW.GLFW_CONTEXT_VERSION_MAJOR;
import static org.lwjgl.glfw.GLFW.GLFW_CONTEXT_VERSION_MINOR;
import static org.lwjgl.glfw.GLFW.GLFW_FALSE;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_CORE_PROFILE;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_FORWARD_COMPAT;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_PROFILE;
import static org.lwjgl.glfw.GLFW.GLFW_PRESS;
import static org.lwjgl.glfw.GLFW.GLFW_RELEASE;
import static org.lwjgl.glfw.GLFW.GLFW_REPEAT;
import static org.lwjgl.glfw.GLFW.GLFW_RESIZABLE;
import static org.lwjgl.glfw.GLFW.GLFW_TRUE;
import static org.lwjgl.glfw.GLFW.GLFW_VISIBLE;
import static org.lwjgl.glfw.GLFW.glfwCreateWindow;
import static org.lwjgl.glfw.GLFW.glfwDefaultWindowHints;
import static org.lwjgl.glfw.GLFW.glfwDestroyWindow;
import static org.lwjgl.glfw.GLFW.glfwGetMonitorWorkarea;
import static org.lwjgl.glfw.GLFW.glfwGetPrimaryMonitor;
import static org.lwjgl.glfw.GLFW.glfwGetWindowSize;
import static org.lwjgl.glfw.GLFW.glfwInit;
import static org.lwjgl.glfw.GLFW.glfwMakeContextCurrent;
import static org.lwjgl.glfw.GLFW.glfwPollEvents;
import static org.lwjgl.glfw.GLFW.glfwSetErrorCallback;
import static org.lwjgl.glfw.GLFW.glfwSetKeyCallback;
import static org.lwjgl.glfw.GLFW.glfwSetWindowPos;
import static org.lwjgl.glfw.GLFW.glfwSetWindowTitle;
import static org.lwjgl.glfw.GLFW.glfwShowWindow;
import static org.lwjgl.glfw.GLFW.glfwSwapInterval;
import static org.lwjgl.glfw.GLFW.glfwTerminate;
import static org.lwjgl.glfw.GLFW.glfwWindowHint;
import static org.lwjgl.glfw.GLFW.glfwWindowShouldClose;

import java.util.function.BiConsumer;
import linksawakening.audio.openal.OpenAlPcmSoundOutput;
import linksawakening.diagnostics.DebugLog;
import linksawakening.gameplay.PcmSoundOutput;
import linksawakening.gpu.Framebuffer;
import linksawakening.input.KeyCodes;
import linksawakening.render.OpenGlFramePresenter;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.glfw.GLFWKeyCallback;
import org.lwjgl.system.MemoryStack;

/**
 * Owns native window, key callback and presentation resources. One instance is retained for the owning
 * session.
 */
public final class DesktopHost implements Host {

    private long window;
    private HostResources resources;

    private OpenGlFramePresenter framePresenter;
    private GLFWErrorCallback errorCallback;
    private GLFWKeyCallback keyCallback;

    @Override
    public PcmSoundOutput createPcmOutput() {
        return new OpenAlPcmSoundOutput();
    }

    @Override
    public void open(BiConsumer<Integer, Integer> keys) {
        if (resources != null) throw new IllegalStateException("Desktop host is already open");
        resources = new HostResources();
        try {
            resources.initialize(() -> openWindow(keys));
        } catch (RuntimeException | Error failure) {
            resources = null;
            throw failure;
        }
    }

    @Override
    public boolean shouldClose() {
        return glfwWindowShouldClose(window);
    }

    @Override
    public void pollEvents() {
        glfwPollEvents();
    }

    @Override
    public void present(byte[] pixels) {
        framePresenter.present(pixels);
    }

    @Override
    public void recordingStatus(boolean active) {
        if (window != 0) glfwSetWindowTitle(window, "Link's Awakening DX" + (active ? " [REC]" : ""));
    }

    @Override
    public void releasePresentation() {
        if (framePresenter != null) {
            var presenter = framePresenter;
            framePresenter = null;
            presenter.cleanup();
        }
    }

    @Override
    public void close() {
        var owned = resources;
        resources = null;
        if (owned != null) owned.close();
    }

    /** Native handle for the package-local viewport check. */
    long windowHandle() {
        return window;
    }

    private void openWindow(BiConsumer<Integer, Integer> keys) {
        errorCallback = GLFWErrorCallback.create((error, description) ->
                DebugLog.warning("GLFW error " + error + ": " + GLFWErrorCallback.getDescription(description)));
        resources.add(() -> {
            var callback = errorCallback;
            errorCallback = null;
            try {
                glfwSetErrorCallback(null);
            } finally {
                callback.free();
            }
        });
        errorCallback.set();
        resources.add(() -> glfwTerminate());

        if (!glfwInit()) {
            throw new IllegalStateException("Failed to initialize GLFW");
        }

        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        glfwWindowHint(GLFW_RESIZABLE, GLFW_FALSE);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
        glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);

        window = glfwCreateWindow(
                Framebuffer.WIDTH * Framebuffer.SCALE,
                Framebuffer.HEIGHT * Framebuffer.SCALE,
                "Link's Awakening DX",
                0,
                0);

        if (window == 0) {
            throw new IllegalStateException("Failed to create window");
        }

        resources.add(() -> {
            long handle = window;
            window = 0;
            glfwDestroyWindow(handle);
        });
        centerWindowOnPrimaryMonitor();
        glfwMakeContextCurrent(window);
        // FramePacer owns the rational 60 Hz simulation cadence, independent of display refresh.
        glfwSwapInterval(0);
        framePresenter = OpenGlFramePresenter.initialize(window);
        resources.add(this::releasePresentation);

        keyCallback = new GLFWKeyCallback() {
            @Override
            public void invoke(long handle, int key, int scancode, int action, int mods) {
                // Key codes intentionally share the engine's stable numeric namespace.
                int engineAction =
                        switch (action) {
                            case GLFW_PRESS -> KeyCodes.PRESS;
                            case GLFW_RELEASE -> KeyCodes.RELEASE;
                            case GLFW_REPEAT -> KeyCodes.REPEAT;
                            default -> action;
                        };
                keys.accept(key, engineAction);
            }
        };
        resources.add(() -> {
            var callback = keyCallback;
            keyCallback = null;
            callback.free();
        });
        glfwSetKeyCallback(window, keyCallback);
        glfwShowWindow(window);
        glfwPollEvents();
    }

    private void centerWindowOnPrimaryMonitor() {
        long monitor = glfwGetPrimaryMonitor();
        if (monitor == 0) return;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var x = stack.mallocInt(1);
            var y = stack.mallocInt(1);
            var width = stack.mallocInt(1);
            var height = stack.mallocInt(1);
            var windowWidth = stack.mallocInt(1);
            var windowHeight = stack.mallocInt(1);
            // Positions and work areas use screen coordinates, unlike the GL
            // viewport, which must use framebuffer pixels on HiDPI displays.
            glfwGetMonitorWorkarea(monitor, x, y, width, height);
            glfwGetWindowSize(window, windowWidth, windowHeight);
            glfwSetWindowPos(
                    window,
                    x.get(0) + (width.get(0) - windowWidth.get(0)) / 2,
                    y.get(0) + (height.get(0) - windowHeight.get(0)) / 2);
        }
    }
}
