package dev.utily.shield.smoketest;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.function.Consumer;

/**
 * A smoke test in the game, never part of a release jar: waits until the game has started and shows its first screen,
 * saves a screenshot and quits. smoketest/run.mjs starts it for each Minecraft version with a resource pack whose
 * TrueType font replaces Minecraft's default font, then checks the log and the screenshot.
 *
 * <p>Minecraft's classes are reached by name, so the same code runs from 1.21 to 26.4.</p>
 */
public final class SmokeTest implements ClientModInitializer {
	private static final Logger LOG = LoggerFactory.getLogger("Utily Shield smoke test");
	private static final long TIMEOUT_MS = 300_000;

	@Override
	public void onInitializeClient() {
		Thread thread = new Thread(SmokeTest::run, "Utily Shield smoke test");
		thread.setDaemon(true);
		thread.start();
	}

	private static void run() {
		long deadline = System.currentTimeMillis() + TIMEOUT_MS;
		try {
			Class<?> minecraft = Class.forName("net.minecraft.client.Minecraft");
			Method getInstance = minecraft.getMethod("getInstance");
			Object mc;
			while ((mc = getInstance.invoke(null)) == null) pause(deadline);
			// the first resource reload is over and the title screen is shown
			while (gui(mc, "overlay") != null || !String.valueOf(gui(mc, "screen")).contains("TitleScreen")) pause(deadline);
			Thread.sleep(6000); // a few frames, so every glyph on the screen is drawn
			Object shown = gui(mc, "screen");
			LOG.info("SMOKETEST screen {}", shown == null ? "none" : shown.getClass().getName());
			Object game = mc;
			execute(mc, () -> screenshot(game));
			Thread.sleep(4000);
			LOG.info("SMOKETEST done");
			execute(mc, () -> call(game, "stop"));
		} catch (Throwable t) {
			LOG.error("SMOKETEST failed", t);
			try {
				Thread.sleep(2000);
			} catch (InterruptedException ignored) {}
			Runtime.getRuntime().halt(1);
		}
	}

	private static void screenshot(Object mc) {
		try {
			File dir = (File) field(mc.getClass(), "gameDirectory").get(mc);
			Object target = renderTarget(mc);
			Class<?> screenshot = Class.forName("net.minecraft.client.Screenshot");
			for (Method m : screenshot.getMethods()) {
				if (!m.getName().equals("grab") || !Modifier.isStatic(m.getModifiers())) continue;
				Class<?>[] types = m.getParameterTypes();
				Object[] args = new Object[types.length];
				boolean ok = true;
				for (int i = 0; i < types.length; i++) {
					if (types[i] == File.class) args[i] = dir;
					else if (types[i] == String.class) args[i] = "utily-shield-smoketest.png";
					else if (types[i] == int.class) args[i] = 1;
					else if (types[i] == Consumer.class) args[i] = (Consumer<Object>) message -> LOG.info("SMOKETEST screenshot {}", message);
					else if (types[i].isInstance(target)) args[i] = target;
					else ok = false;
				}
				if (!ok) continue;
				m.invoke(null, args);
				LOG.info("SMOKETEST screenshot requested");
				return;
			}
			LOG.warn("SMOKETEST no screenshot method fits");
		} catch (ReflectiveOperationException | RuntimeException e) {
			LOG.warn("SMOKETEST screenshot failed", e);
		}
	}

	/** The game's main render target: Minecraft.getMainRenderTarget() up to 26.2, Minecraft.gameRenderer.mainRenderTarget() later. */
	private static Object renderTarget(Object mc) throws ReflectiveOperationException {
		try {
			return mc.getClass().getMethod("getMainRenderTarget").invoke(mc);
		} catch (NoSuchMethodException e) {
			Object renderer = field(mc.getClass(), "gameRenderer").get(mc);
			for (String name : new String[] {"mainRenderTarget", "getMainRenderTarget"}) {
				try {
					return renderer.getClass().getMethod(name).invoke(renderer);
				} catch (NoSuchMethodException ignored) {}
			}
			throw e;
		}
	}

	/** The screen or overlay shown: fields of Minecraft up to 26.1.x, of Minecraft.gui from 26.2. */
	private static Object gui(Object mc, String name) throws ReflectiveOperationException {
		Field direct = fieldOrNull(mc.getClass(), name);
		if (direct != null) return direct.get(mc);
		Object gui = field(mc.getClass(), "gui").get(mc);
		return gui == null ? null : field(gui.getClass(), name).get(gui);
	}

	private static void execute(Object mc, Runnable task) throws ReflectiveOperationException {
		mc.getClass().getMethod("execute", Runnable.class).invoke(mc, task);
	}

	private static void call(Object target, String method) {
		try {
			target.getClass().getMethod(method).invoke(target);
		} catch (ReflectiveOperationException e) {
			LOG.error("SMOKETEST {} failed", method, e);
			Runtime.getRuntime().halt(1);
		}
	}

	private static Field field(Class<?> type, String name) throws NoSuchFieldException {
		Field f = fieldOrNull(type, name);
		if (f == null) throw new NoSuchFieldException(type.getName() + "." + name);
		return f;
	}

	private static Field fieldOrNull(Class<?> type, String name) {
		for (Class<?> c = type; c != null; c = c.getSuperclass()) {
			try {
				Field f = c.getDeclaredField(name);
				f.setAccessible(true);
				return f;
			} catch (NoSuchFieldException ignored) {}
		}
		return null;
	}

	private static void pause(long deadline) throws InterruptedException {
		if (System.currentTimeMillis() > deadline) throw new IllegalStateException("the game did not reach a screen in time");
		Thread.sleep(500);
	}
}
