package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.check;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Mojang's 1.8.9 server in a process of its own, with a new flat creative world without mobs, which only this computer
 * can reach. The build downloads it for {@code -PviaFabricPlusRuntime=true}, and the tests run commands through its
 * console.
 */
final class LegacyServer implements AutoCloseable {
	/** The system property with the path of the server, which the build sets. */
	private static final String JAR_PROPERTY = "version.gametest.legacyServer";
	private static final String HOST = "127.0.0.1";
	/** What the server prints once players can join. */
	private static final String READY = "Done (";
	private static final long START_SECONDS = 120;
	private static final long STOP_SECONDS = 30;

	private final Process process;
	private final Writer console;
	private final List<String> output;
	private final int port;

	private LegacyServer(final Process process, final List<String> output, final int port) {
		this.process = process;
		this.console = process.outputWriter(StandardCharsets.UTF_8);
		this.output = output;
		this.port = port;
	}

	/** Starts the server and waits until players can join. */
	static LegacyServer start() {
		String jar = System.getProperty(JAR_PROPERTY);
		check(jar != null && Files.isRegularFile(Path.of(jar)), "the 1.8.9 server should be downloaded, but is " + jar);
		try {
			Path directory = FabricLoader.getInstance().getGameDir().resolve("legacy-server");
			deleteTree(directory);
			Files.createDirectories(directory);
			int port = freePort();
			Files.writeString(directory.resolve("eula.txt"), "eula=true\n");
			// Its Netty 4.0 cannot use Linux's native transport on current Java versions: it drops every connection.
			Files.writeString(directory.resolve("server.properties"), String.format(Locale.ROOT, """
					server-ip=%s
					server-port=%d
					online-mode=false
					level-type=FLAT
					generate-structures=false
					gamemode=1
					difficulty=0
					spawn-animals=false
					spawn-monsters=false
					spawn-npcs=false
					spawn-protection=0
					snooper-enabled=false
					use-native-transport=false
					""", HOST, port));
			Process process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-Xmx512M",
					"-jar", jar, "nogui")
					.directory(directory.toFile())
					.redirectErrorStream(true)
					.redirectInput(ProcessBuilder.Redirect.PIPE)
					.start();
			// The server must not outlive the game, also when a test fails.
			Runtime.getRuntime().addShutdownHook(new Thread(process::destroyForcibly));
			List<String> output = new CopyOnWriteArrayList<>();
			Thread reader = new Thread(() -> read(process, output), "1.8.9 server output");
			reader.setDaemon(true);
			reader.start();
			LegacyServer server = new LegacyServer(process, output, port);
			server.waitUntilReady();
			return server;
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** The address to connect to. */
	String address() {
		return HOST + ":" + this.port;
	}

	/** Runs a command in 1.8.9's syntax, as the console. The server runs it in its next tick. */
	void runCommand(final String command) {
		try {
			this.console.write(command + "\n");
			this.console.flush();
		} catch (IOException e) {
			throw new UncheckedIOException("running " + command + "; the server printed " + this.output, e);
		}
	}

	/** What the server has printed so far. */
	List<String> output() {
		return List.copyOf(this.output);
	}

	@Override
	public void close() {
		try {
			if (this.process.isAlive()) {
				this.runCommand("stop");
				this.process.waitFor(STOP_SECONDS, TimeUnit.SECONDS);
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		} finally {
			this.process.destroyForcibly();
		}
	}

	private void waitUntilReady() {
		long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(START_SECONDS);
		while (this.output.stream().noneMatch(line -> line.contains(READY))) {
			if (!this.process.isAlive() || System.nanoTime() > deadline) {
				this.process.destroyForcibly();
				throw new AssertionError("the 1.8.9 server should start, but printed " + this.output);
			}
			try {
				Thread.sleep(100);
			} catch (InterruptedException e) {
				this.process.destroyForcibly();
				throw new IllegalStateException(e);
			}
		}
	}

	private static void read(final Process process, final List<String> output) {
		try (BufferedReader lines = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
			lines.lines().forEach(output::add);
		} catch (IOException | UncheckedIOException e) {
			output.add("(output ended: " + e + ")");
		}
	}

	private static int freePort() throws IOException {
		try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName(HOST))) {
			return socket.getLocalPort();
		}
	}

	private static void deleteTree(final Path directory) throws IOException {
		if (Files.isDirectory(directory)) {
			try (Stream<Path> files = Files.walk(directory)) {
				files.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
			}
		}
	}
}
