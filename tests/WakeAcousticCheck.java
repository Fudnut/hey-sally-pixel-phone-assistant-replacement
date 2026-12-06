/*
 * Copyright (c) 2026 Spotify Wake Probe contributors.
 * SPDX-License-Identifier: GPL-3.0-only
 * Additional permission under GPLv3 section 7: see LINKING_EXCEPTION.md.
 */
package com.steve.spotifywakeprobe;
import com.google.gson.*;
import org.vosk.*;
import javax.sound.sampled.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;

public final class WakeAcousticCheck {
    private record Condition(String name,double gain,double snrDb,boolean gating) { }
    private static final Condition[] CONDITIONS = {
            new Condition("clean",1.0,0,true),
            new Condition("20 dB",1.0,20,true),
            new Condition("10 dB",1.0,10,true),
            new Condition("5 dB",1.0,5,false),
            new Condition("quiet + 10 dB",0.25,10,false)
    };

    public static void main(String[] args) throws Exception {
        LibVosk.vosk_set_log_level(-1);
        Path corpus=Path.of(args[1]);
        JsonArray records=JsonParser.parseString(Files.readString(corpus).replace("\ufeff", "")).getAsJsonArray();
        int positives=0,negatives=0;
        for(JsonElement element:records)
            if(element.getAsJsonObject().get("expected").getAsBoolean()) positives++; else negatives++;
        if(positives!=4||negatives!=42) throw new IllegalArgumentException("Need 4 intentional and 42 unrelated clips");
        JsonArray conditions=new JsonArray(); boolean passed=true;
        try(Model model=new Model(args[0])) {
            for(Condition condition:CONDITIONS) {
                int detected=0,falseWakes=0;
                for(int index=0;index<records.size();index++) {
                    JsonObject row=records.get(index).getAsJsonObject();
                    boolean expected=row.get("expected").getAsBoolean();
                    short[] pcm=degrade(load(corpus,row.get("file").getAsString()),condition.gain(),condition.snrDb(),0x5a11L+index);
                    boolean accepted;
                    try(WakeDetector detector=VoskWakeDecoder.create(model)) { accepted=replay(detector,pcm); }
                    if(expected&&accepted) detected++;
                    if(!expected&&accepted) falseWakes++;
                }
                JsonObject result=new JsonObject();
                result.addProperty("condition",condition.name());
                result.addProperty("intentional_detected",detected);
                result.addProperty("intentional_total",positives);
                result.addProperty("unrelated_false_wakes",falseWakes);
                result.addProperty("unrelated_total",negatives);
                conditions.add(result);
                System.out.printf(Locale.ROOT,"%-14s intentional detected %d/%d, unrelated falsely woken %d/%d%n",
                        condition.name(),detected,positives,falseWakes,negatives);
                if(condition.gating()) passed&=detected==positives&&falseWakes==0;
                else passed&=falseWakes<=1;
            }
            passed&=quietChecks(model,corpus,records);
        }
        JsonObject report=new JsonObject();
        report.addProperty("strategy","closed vocabulary with decoy words");
        report.add("conditions",conditions);
        if(args.length>2)Files.writeString(Path.of(args[2]),new GsonBuilder().setPrettyPrinting().create().toJson(report)+"\n");
        if(!passed)System.exit(1);
    }

    private static short[] degrade(short[] input,double gain,double snrDb,long seed) {
        double squares=0;
        for(short sample:input) squares+=(double)sample*sample;
        double rms=Math.sqrt(squares/input.length);
        double noiseRms=snrDb==0?0:rms/Math.pow(10,snrDb/20.0);
        Random random=new Random(seed); short[] output=new short[input.length];
        for(int index=0;index<input.length;index++) {
            double sample=(input[index]+(noiseRms==0?0:random.nextGaussian()*noiseRms))*gain;
            output[index]=(short)Math.max(Short.MIN_VALUE,Math.min(Short.MAX_VALUE,Math.round(sample)));
        }
        return output;
    }

    private static boolean quietChecks(Model model,Path corpus,JsonArray records) throws Exception {
        var threads=java.lang.management.ManagementFactory.getThreadMXBean();
        int detected=0,falseWakes=0; long cpu=0; boolean passed=true;
        for(int index=0;index<records.size();index++) {
            JsonObject row=records.get(index).getAsJsonObject();
            boolean expected=row.get("expected").getAsBoolean(),accepted;
            short[] pcm=quiet(join(new short[16000*15],load(corpus,row.get("file").getAsString()),new short[16000*13]),index);
            long start=threads.getCurrentThreadCpuTime();
            try(WakeDetector detector=VoskWakeDecoder.create(model)) { accepted=replay(detector,pcm); }
            cpu+=threads.getCurrentThreadCpuTime()-start;
            if(expected&&accepted) detected++;
            if(!expected&&accepted) falseWakes++;
            if(!row.get("phrase").getAsString().equals("Sally")) continue;
            short[] hey=load(corpus,row.get("voice").getAsString().replace(' ','-')+"-hey.wav");
            for(int gap:new int[]{2,6}) {
                try(WakeDetector detector=VoskWakeDecoder.create(model)) {
                    accepted=replay(detector,quiet(join(hey,new short[16000*(gap-2)],load(corpus,row.get("file").getAsString())),gap));
                }
                System.out.printf(Locale.ROOT,"split %s: hey + %d s + sally %s%n",row.get("voice").getAsString(),gap,accepted?"woke":"did not wake");
                passed&=accepted==(gap==2);
            }
        }
        System.out.printf(Locale.ROOT,"%-14s intentional detected %d/4, unrelated falsely woken %d/42, decoder CPU %.1f s%n",
                "quiet 30 s",detected,falseWakes,cpu/1e9);
        return passed&&detected==4&&falseWakes==0;
    }

    private static short[] join(short[]... parts) {
        short[] output=new short[Arrays.stream(parts).mapToInt(part->part.length).sum()]; int offset=0;
        for(short[] part:parts) { System.arraycopy(part,0,output,offset,part.length); offset+=part.length; }
        return output;
    }

    private static short[] quiet(short[] input,long seed) {
        Random random=new Random(seed); short[] output=new short[input.length];
        for(int index=0;index<input.length;index++)
            output[index]=(short)Math.max(Short.MIN_VALUE,Math.min(Short.MAX_VALUE,Math.round(input[index]+random.nextGaussian()*8)));
        return output;
    }

    private static short[] load(Path corpus,String name) throws Exception {
        Path file=corpus.getParent().resolve(name); byte[] bytes;
        try(AudioInputStream audio=AudioSystem.getAudioInputStream(file.toFile())) {
            AudioFormat format=audio.getFormat();
            if(format.getSampleRate()!=16000f||format.getSampleSizeInBits()!=16||format.getChannels()!=1
                    ||format.isBigEndian()||!format.getEncoding().equals(AudioFormat.Encoding.PCM_SIGNED))
                throw new IllegalArgumentException("Invalid corpus format");
            bytes=audio.readAllBytes();
        }
        short[] pcm=new short[bytes.length/2+32000];
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(pcm,0,bytes.length/2);
        return pcm;
    }

    private static boolean replay(WakeDetector detector,short[] pcm) throws Exception {
        boolean accepted=false;
        for(int offset=0;offset<pcm.length;offset+=3200) {
            short[] block=Arrays.copyOfRange(pcm,offset,Math.min(pcm.length,offset+3200));
            if(WakePhrase.matches(detector.accept(block,block.length))) accepted=true;
        }
        return accepted;
    }
}
