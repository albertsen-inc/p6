package com.albertsen.test;

import com.albertsen.core.utilFunctions.Huffman;

import org.junit.Test;

import static org.junit.Assert.*;

public class HuffmanTest {
    private static final String INPUT = "Compression string test";
    private static final String EXPECTED_COMPRESSED =
            "111100100011001000010111101101110010101001111010000011101010111110111001011110100";

    @Test
    public void testCompress() {
        String compressed = Huffman.compress(INPUT);
        assertEquals("Compressed output did not match expected bitstring", EXPECTED_COMPRESSED, compressed);
    }

    @Test
    public void testExpandRoundTrip() {
        String compressed = Huffman.compress(INPUT);
        int[] freq = Huffman.generateFreq(INPUT.toCharArray());
        String decompressed = Huffman.expand(compressed, freq);
        assertEquals("Decompressed output did not match original input", INPUT, decompressed);
    }
}