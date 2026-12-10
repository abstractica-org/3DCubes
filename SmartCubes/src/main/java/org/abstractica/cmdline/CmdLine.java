package org.abstractica.cmdline;

import org.abstractica.base.io.textio.TextOutput;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * Shadow of {@code org.abstractica.cmdline.CmdLine} v0.1.0 (a dependency of
 * JavaOpenSCAD v0.6.0, used by JavaCSG v1.6.0 to run OpenSCAD).
 * <p>
 * Why it exists: CmdLine v0.1.0 runs {@code Runtime.exec("sh -c " + cmd)}, which
 * splits the string on spaces, so {@code sh} gets only the word "openscad" and
 * OpenSCAD runs with no arguments and aborts. {@code saveSTL} therefore cannot
 * work on Linux. This class has the same name and public API; classes in this
 * project come before the dependency jars on the classpath, so it replaces the
 * broken one without a change to the build.
 * <p>
 * What it does differently: runs {@code sh -c <cmd>} (on Windows
 * {@code cmd.exe /c <cmd>}, as v0.1.0 did) with the command as one argument, drains stdout and stderr, kills the command after
 * {@code -Dsmartcubes.cmd.timeout} seconds (default 3600), and if the
 * environment variable or system property {@code OPENSCAD} is set, replaces a
 * leading {@code openscad } with its value (OpenSCAD need not be on PATH).
 * <p>
 * Upstream already fixed the bug: CmdLine v0.1.1 passes the command as one
 * argument, but it has no OPENSCAD lookup, time limit or error output, which
 * Generate relies on. Moving to it is a pom change (Tog's call), put to him in
 * decisions/2026-12-10-should-smartcubes-move-to-cmdline-v0-1-1-the.md.
 * <p>
 * It goes away at the latest with PLAN.md phase 6, when SmartCubes moves to JavaCSG with the
 * Manifold backend and no longer runs OpenSCAD.
 */
public class CmdLine
{
	public static int runCommand(String cmd)
	{
		return runCommand(cmd, null);
	}

	public static int runCommand(String cmd, TextOutput processOut)
	{
		String openscad = openscadExecutable();
		if (openscad != null && cmd.startsWith("openscad "))
		{
			cmd = "\"" + openscad + "\" " + cmd.substring("openscad ".length());
		}
		long timeout = Long.parseLong(System.getProperty("smartcubes.cmd.timeout", "3600"));
		try
		{
			boolean isWindows = System.getProperty("os.name").toLowerCase().startsWith("windows");
			ProcessBuilder pb = isWindows
					? new ProcessBuilder("cmd.exe", "/c", cmd)
					: new ProcessBuilder("sh", "-c", cmd);
			pb.redirectErrorStream(true);
			pb.redirectInput(ProcessBuilder.Redirect.from(new java.io.File(isWindows ? "NUL" : "/dev/null")));
			Process process = pb.start();
			ByteArrayOutputStream buf = new ByteArrayOutputStream();
			Thread drain = new Thread(() -> copy(process.getInputStream(), buf));
			drain.setDaemon(true);
			drain.start();
			int exitCode;
			if (process.waitFor(timeout, TimeUnit.SECONDS))
			{
				exitCode = process.exitValue();
			}
			else
			{
				process.descendants().forEach(ProcessHandle::destroyForcibly);
				process.destroyForcibly();
				process.waitFor();
				exitCode = 124;
			}
			drain.join(5000);
			String text = buf.toString(StandardCharsets.UTF_8);
			if (processOut != null)
			{
				processOut.print(text);
			}
			else
			{
				System.out.print(text);
			}
			if (exitCode != 0)
			{
				System.err.println("Command failed (exit " + exitCode + (exitCode == 124 ? ", timeout " + timeout + " s" : "")
						+ "): " + cmd);
				System.err.println(text);
			}
			return exitCode;
		}
		catch (IOException | InterruptedException e)
		{
			throw new RuntimeException("Could not run command: " + cmd, e);
		}
	}

	private static String openscadExecutable()
	{
		String p = System.getProperty("OPENSCAD");
		if (p == null || p.isBlank())
		{
			p = System.getenv("OPENSCAD");
		}
		return (p == null || p.isBlank()) ? null : p;
	}

	private static void copy(InputStream in, ByteArrayOutputStream out)
	{
		try (in)
		{
			in.transferTo(out);
		}
		catch (IOException ignored)
		{
		}
	}
}
