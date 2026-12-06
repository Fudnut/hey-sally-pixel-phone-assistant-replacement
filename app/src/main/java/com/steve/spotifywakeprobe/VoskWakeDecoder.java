/*
 * Copyright (c) 2026 Spotify Wake Probe contributors.
 * SPDX-License-Identifier: GPL-3.0-only
 * Additional permission under GPLv3 section 7: see LINKING_EXCEPTION.md.
 */
package com.steve.spotifywakeprobe;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.vosk.Model;
import org.vosk.Recognizer;
import java.io.IOException;
import java.util.Arrays;

/** One closed-vocabulary decoder for wake detection. */
final class VoskWakeDecoder implements WakeDetector.Decoder {
    private static final int OPEN_RMS = 30, HANGOVER_BLOCKS = 25;
    private final Recognizer recognizer;
    private short[] preRoll;
    private int quietBlocks = HANGOVER_BLOCKS + 1;
    private boolean pending;
    private VoskWakeDecoder(Recognizer recognizer) { this.recognizer = recognizer; }

    static WakeDetector create(Model model) throws IOException {
        return new WakeDetector(new VoskWakeDecoder(new Recognizer(model, 16000f,
                WakeGrammar.json())));
    }

    @Override public String accept(short[] samples, int count) throws IOException {
        if (loud(samples, count)) {
            if (quietBlocks > HANGOVER_BLOCKS && preRoll != null) recognizer.acceptWaveForm(preRoll, preRoll.length);
            quietBlocks = 0;
        } else if (++quietBlocks > HANGOVER_BLOCKS) {
            preRoll = Arrays.copyOf(samples, count);
            if (quietBlocks > HANGOVER_BLOCKS + 1 || !pending) return null;
            pending = false;
            return text(recognizer.getFinalResult());
        }
        // FinalResult also flushes feature state: each buffer is an independent segment.
        pending = !recognizer.acceptWaveForm(samples, count);
        return pending ? null : text(recognizer.getFinalResult());
    }

    private static boolean loud(short[] samples, int count) {
        long squares = 0;
        for (int i = 0; i < count; i++) squares += (long) samples[i] * samples[i];
        return squares >= (long) OPEN_RMS * OPEN_RMS * count;
    }
    @Override public void close() { recognizer.close(); }

    private static String text(String json) throws IOException {
        try {
            JsonElement value = JsonParser.parseString(json).getAsJsonObject().get("text");
            if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString())
                throw new IOException("Wake result unavailable");
            return value.getAsString();
        } catch (RuntimeException error) {
            // Do not attach provider JSON/recognized words to a logged exception.
            throw new IOException("Wake result unavailable");
        }
    }
}
