package org.abstractica.smartcubes.baseline;

import org.abstractica.smartcubes.Generate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SmartCubes builds and tests with no OpenSCAD installed (PLAN.md, phase 6, "Done"). The first
 * test makes a part the way the other tests do ({@link Generate#make(Generate.Part, Path)}, the
 * Manifold backend) in a child JVM that cannot find OpenSCAD. The second is the proof that this
 * hiding works: the same part through the OpenSCAD backend, in the same kind of child, fails because
 * {@code openscad} is not found.
 * <p>
 * JavaCSG starts OpenSCAD as {@code sh -c "openscad ..."} (CmdLine v0.1.1), with the JVM's own
 * environment, which a running JVM cannot change. So each call runs in a child JVM whose PATH is
 * a folder holding only a link to {@code sh}: this hides OpenSCAD on any machine, wherever it is
 * installed. (Until 2026-12-11 the test pointed SmartCubes' own copy of CmdLine at a missing file;
 * that copy is gone by Tog's ruling, decisions/2026-12-10-should-smartcubes-move-to-cmdline-v0-1-1-the.md.)
 */
class NoOpenSCADTest
{
	private static final Path OUT = Path.of("target/test-parts/no-openscad");
	private static final int THREW = 3;
	private static final Pattern NOT_FOUND = Pattern.compile("sh: (line )?1: openscad: (command )?not found");

	/** Run in the child JVM: makes the clicker with the named backend into the given file. */
	public static void main(String[] args)
	{
		try
		{
			Generate.Part clicker = Generate.parts().stream().filter(p -> p.path().equals("Clickers/BaseClicker.stl")).findFirst()
					.orElseThrow();
			Generate.make(clicker, Path.of(args[1]), Generate.Backend.valueOf(args[0]));
			System.exit(0);
		}
		catch (Throwable t)
		{
			t.printStackTrace(System.out);
			System.exit(THREW);
		}
	}

	private record Run(int exit, String output)
	{
	}

	private static Run makeWithoutOpenSCAD(Generate.Backend backend, Path out) throws Exception
	{
		Path bin = Files.createDirectories(OUT.resolve("bin-" + backend));
		Path sh = bin.resolve("sh");
		if (!Files.exists(sh, java.nio.file.LinkOption.NOFOLLOW_LINKS))
		{
			Files.createSymbolicLink(sh, Path.of("/bin/sh"));
		}
		List<String> cmd = new ArrayList<>();
		cmd.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
		cmd.add("--enable-native-access=ALL-UNNAMED");
		cmd.add("-cp");
		cmd.add(System.getProperty("java.class.path"));
		cmd.add(NoOpenSCADTest.class.getName());
		cmd.add(backend.name());
		cmd.add(out.toAbsolutePath().toString());
		ProcessBuilder pb = new ProcessBuilder(cmd).redirectErrorStream(true);
		pb.environment().remove("OPENSCAD");
		pb.environment().put("PATH", bin.toAbsolutePath().toString());
		Process p = pb.start();
		String output = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
		assertTrue(p.waitFor(60, TimeUnit.SECONDS), "child JVM did not finish");
		return new Run(p.exitValue(), output);
	}

	@Test
	@Timeout(value = 90, unit = TimeUnit.SECONDS)
	void make_withoutOpenSCAD_writesThePart() throws Exception
	{
		Path out = OUT.resolve("manifold.stl");
		Files.deleteIfExists(out);
		Run r = makeWithoutOpenSCAD(Generate.Backend.MANIFOLD, out);
		assertEquals(0, r.exit(), r.output());
		assertTrue(Files.size(out) > 0, "empty STL at " + out);
		assertTrue(Measure.measure(out).closed(), "not a closed mesh: " + out);
	}

	@Test
	@Timeout(value = 90, unit = TimeUnit.SECONDS)
	void makeWithOpenSCADBackend_withoutOpenSCAD_fails() throws Exception
	{
		Path out = OUT.resolve("openscad.stl");
		Files.deleteIfExists(out);
		Run r = makeWithoutOpenSCAD(Generate.Backend.OPENSCAD, out);
		assertEquals(THREW, r.exit(), r.output());
		// The shell's own message (dash: "sh: 1: openscad: not found"; bash: "sh: line 1: openscad: command not found").
		assertTrue(NOT_FOUND.matcher(r.output()).find(), "failed, but not because sh could not find openscad:\n" + r.output());
		assertFalse(Files.exists(out), "a file was left at " + out);
	}
}
