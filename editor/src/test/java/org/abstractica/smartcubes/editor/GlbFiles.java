package org.abstractica.smartcubes.editor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Reads a GLB file back for the tests, checking its framing as it goes. */
record GlbFiles(JsonNode json, ByteBuffer bin)
{
	static GlbFiles read(byte[] glb) throws Exception
	{
		ByteBuffer b = ByteBuffer.wrap(glb).order(ByteOrder.LITTLE_ENDIAN);
		assertTrue(glb.length >= 28, "a header and two chunk headers");
		assertEquals('g', glb[0]);
		assertEquals('l', glb[1]);
		assertEquals('T', glb[2]);
		assertEquals('F', glb[3]);
		assertEquals(2, b.getInt(4), "version");
		assertEquals(glb.length, b.getInt(8), "the header's total length");
		assertEquals(0, glb.length % 4, "total length aligned");
		int jsonLength = b.getInt(12);
		assertEquals(0, jsonLength % 4, "JSON chunk aligned");
		assertEquals(0x4E4F534A, b.getInt(16), "first chunk is JSON");
		int binAt = 20 + jsonLength;
		int binLength = b.getInt(binAt);
		assertEquals(0, binLength % 4, "BIN chunk aligned");
		assertEquals(0x004E4942, b.getInt(binAt + 4), "second chunk is BIN");
		assertEquals(glb.length, binAt + 8 + binLength, "the two chunks fill the file");
		String text = new String(glb, 20, jsonLength, StandardCharsets.UTF_8);
		JsonNode json = new ObjectMapper().readTree(text);
		assertTrue(json.get("buffers").get(0).get("byteLength").asInt() <= binLength, "the buffer fits its chunk");
		ByteBuffer bin = ByteBuffer.wrap(glb, binAt + 8, binLength).slice().order(ByteOrder.LITTLE_ENDIAN);
		return new GlbFiles(json, bin);
	}

	JsonNode accessor(int i)
	{
		return json.get("accessors").get(i);
	}

	/** The positions, as stored (accessor 0, buffer view 0). */
	float[] positions()
	{
		int count = accessor(0).get("count").asInt();
		int offset = json.get("bufferViews").get(0).get("byteOffset").asInt();
		float[] p = new float[3 * count];
		for (int i = 0; i < p.length; i++)
		{
			p[i] = bin.getFloat(offset + 4 * i);
		}
		return p;
	}

	/** The indices, as stored (accessor 1, buffer view 1). */
	int[] indices()
	{
		int count = accessor(1).get("count").asInt();
		int offset = json.get("bufferViews").get(1).get("byteOffset").asInt();
		int[] ix = new int[count];
		for (int i = 0; i < count; i++)
		{
			ix[i] = bin.getInt(offset + 4 * i);
		}
		return ix;
	}
}
