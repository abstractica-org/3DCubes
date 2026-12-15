package org.abstractica.smartcubes.editor;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/**
 * Writes one triangle mesh as binary glTF 2.0 (a {@code .glb} file): a 12-byte header, a JSON chunk and a binary chunk.
 * The binary chunk holds the positions (three floats a vertex, in mm) and then the indices (unsigned 32-bit, three a
 * triangle). There are no normals: a glTF viewer flat-shades a mesh that has none (three.js's GLTFLoader does), which is
 * what a printed part with flat faces wants. Each chunk is padded to a multiple of 4 bytes, the JSON with spaces and the
 * binary with zeros, as the format requires.
 */
public final class GlbWriter
{
	static final int MAGIC = 0x46546C67; // "glTF" read as a little-endian int
	static final int VERSION = 2;
	static final int CHUNK_JSON = 0x4E4F534A; // "JSON"
	static final int CHUNK_BIN = 0x004E4942; // "BIN\0"

	private GlbWriter()
	{
	}

	/** The mesh with {@code positions} (x, y, z per vertex) and {@code indices} (three per triangle) as a GLB file. */
	public static byte[] write(float[] positions, int[] indices)
	{
		if (positions.length % 3 != 0 || indices.length % 3 != 0)
		{
			throw new IllegalArgumentException("positions and indices must come in threes");
		}
		int vertexCount = positions.length / 3;
		float[] min = {Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY};
		float[] max = {Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY};
		for (int i = 0; i < positions.length; i++)
		{
			min[i % 3] = Math.min(min[i % 3], positions[i]);
			max[i % 3] = Math.max(max[i % 3], positions[i]);
		}
		for (int index : indices)
		{
			if (index < 0 || index >= vertexCount)
			{
				throw new IllegalArgumentException("index " + index + " outside 0.." + (vertexCount - 1));
			}
		}
		if (vertexCount == 0)
		{
			min = new float[3];
			max = new float[3];
		}

		int positionBytes = positions.length * 4; // a multiple of 4, so the indices start aligned
		int indexBytes = indices.length * 4;
		int binLength = positionBytes + indexBytes;

		String json = "{\"asset\":{\"version\":\"2.0\",\"generator\":\"SmartCubes editor\"},"
				+ "\"scene\":0,\"scenes\":[{\"nodes\":[0]}],\"nodes\":[{\"mesh\":0}],"
				+ "\"meshes\":[{\"primitives\":[{\"attributes\":{\"POSITION\":0},\"indices\":1,\"mode\":4}]}],"
				+ "\"buffers\":[{\"byteLength\":" + binLength + "}],"
				+ "\"bufferViews\":["
				+ "{\"buffer\":0,\"byteOffset\":0,\"byteLength\":" + positionBytes + ",\"target\":34962},"
				+ "{\"buffer\":0,\"byteOffset\":" + positionBytes + ",\"byteLength\":" + indexBytes + ",\"target\":34963}],"
				+ "\"accessors\":["
				+ "{\"bufferView\":0,\"componentType\":5126,\"count\":" + vertexCount + ",\"type\":\"VEC3\","
				+ "\"min\":" + triple(min) + ",\"max\":" + triple(max) + "},"
				+ "{\"bufferView\":1,\"componentType\":5125,\"count\":" + indices.length + ",\"type\":\"SCALAR\"}]}";
		byte[] jsonBytes = json.getBytes(StandardCharsets.UTF_8);
		int jsonChunkLength = padded(jsonBytes.length);
		int binChunkLength = padded(binLength);
		int total = 12 + 8 + jsonChunkLength + 8 + binChunkLength;

		ByteBuffer b = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN);
		b.putInt(MAGIC).putInt(VERSION).putInt(total);
		b.putInt(jsonChunkLength).putInt(CHUNK_JSON).put(jsonBytes);
		for (int i = jsonBytes.length; i < jsonChunkLength; i++)
		{
			b.put((byte) ' ');
		}
		b.putInt(binChunkLength).putInt(CHUNK_BIN);
		for (float f : positions)
		{
			b.putFloat(f);
		}
		for (int index : indices)
		{
			b.putInt(index);
		}
		// the rest of the binary chunk is already zero
		return b.array();
	}

	private static int padded(int n)
	{
		return (n + 3) & ~3;
	}

	private static String triple(float[] v)
	{
		return "[" + v[0] + "," + v[1] + "," + v[2] + "]";
	}
}
