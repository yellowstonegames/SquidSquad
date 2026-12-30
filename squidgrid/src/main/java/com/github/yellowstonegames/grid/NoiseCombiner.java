/*
 * Copyright (c) 2020-2026; see AUTHORS file.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.github.yellowstonegames.grid;

import com.github.tommyettinger.digital.Base;
import com.github.yellowstonegames.core.ISerializersNeeded;
import com.github.yellowstonegames.core.annotations.GwtIncompatible;
import com.github.yellowstonegames.grid.Combiners.Combiner;

import java.util.Arrays;
import java.util.List;

/**
 * Combines two {@link INoise} results in every call using the given {@link Combiner}.
 * This is not guaranteed to stay in the normal output range for noise unless the Combiner specifically limits its
 * outputs to the -1 to 1 range. Some do this by clamping, like {@link Combiners#addClamped}, which guarantees the
 * output will be in-range. Some use other ways, like {@link Combiners#average}, which only guarantees its output will
 * be in-range if both inputs are in-range. Some don't guarantee a range at all, like {@link Combiners#add}.
 */
public class NoiseCombiner implements INoise, ISerializersNeeded {
    public INoise noiseA;
    public INoise noiseB;
    public Combiner combiner;

    /**
     * The same as calling {@code new NoiseCombiner(new SimplexNoise(123), new PerlinNoise(1234), Combiners.average)}.
     */
    public NoiseCombiner(){
        this(new SimplexNoise(123), new PerlinNoise(1234), Combiners.average);
    }

    /**
     * Creates a NoiseCombiner that combines {@code noiseA} and {@code noiseB} using {@code combiner}.
     *
     * @param noiseA an INoise, such as a {@link Noise} or {@link SimplexNoise}, that will produce the first argument to combiner
     * @param noiseB an INoise, such as a {@link Noise} or {@link SimplexNoise}, that will produce the second argument to combiner
     * @param combiner a Combiner functor, often from {@link Combiners}, that determines how to combine the two noises
     */
    public NoiseCombiner(INoise noiseA, INoise noiseB, Combiner combiner) {
        this.noiseA = noiseA;
        this.noiseB = noiseB;
        this.combiner = combiner;
    }

    /**
     * Copies the given NoiseCombiner, using {@link INoise#copy()} to deep-copy the wrapped INoise values.
     * @param other another NoiseCombiner to copy
     */
    public NoiseCombiner(NoiseCombiner other) {
        this.noiseA = other.noiseA.copy();
        this.noiseB = other.noiseB.copy();
        this.combiner = other.combiner;
    }

    public INoise getNoiseA() {
        return noiseA;
    }

    public NoiseCombiner setNoiseA(INoise noiseA) {
        this.noiseA = noiseA;
        return this;
    }

    public INoise getNoiseB() {
        return noiseB;
    }

    public NoiseCombiner setNoiseB(INoise noiseB) {
        this.noiseB = noiseB;
        return this;
    }

    public Combiner getCombiner() {
        return combiner;
    }

    public NoiseCombiner setCombiner(Combiner combiner) {
        this.combiner = combiner;
        return this;
    }

    @Override
    public int getMinDimension() {
        return Math.max(noiseA.getMinDimension(), noiseB.getMinDimension());
    }

    @Override
    public int getMaxDimension() {
        return Math.min(noiseA.getMaxDimension(), noiseB.getMaxDimension());
    }

    @Override
    public boolean hasEfficientSetSeed() {
        return noiseA.hasEfficientSetSeed() && noiseB.hasEfficientSetSeed();
    }

    @Override
    public NoiseCombiner copy() {
        return new NoiseCombiner(this);
    }

    @Override
    public float getNoise(float x, float y) {
        return combiner.applyAsFloat(
            noiseA.getNoise(x, y),
            noiseB.getNoise (x, y));
    }

    @Override
    public float getNoise(float x, float y, float z) {
        return combiner.applyAsFloat(
            noiseA.getNoise(x, y, z),
            noiseB.getNoise (x, y, z));
    }

    @Override
    public float getNoise(float x, float y, float z, float w) {
        return combiner.applyAsFloat(
            noiseA.getNoise(x, y, z, w),
            noiseB.getNoise (x, y, z, w));
    }

    @Override
    public float getNoise(float x, float y, float z, float w, float u) {
        return combiner.applyAsFloat(
            noiseA.getNoise(x, y, z, w, u),
            noiseB.getNoise (x, y, z, w, u));
    }

    @Override
    public float getNoise(float x, float y, float z, float w, float u, float v) {
        return combiner.applyAsFloat(
            noiseA.getNoise(x, y, z, w, u, v),
            noiseB.getNoise (x, y, z, w, u, v));
    }

    @Override
    public float getNoise(float x, float y, float z, float w, float u, float v, float m) {
        return combiner.applyAsFloat(
            noiseA.getNoise(x, y, z, w, u, v, m),
            noiseB.getNoise (x, y, z, w, u, v, m));
    }

    @Override
    public void setSeed(long seed) {
        noiseA.setSeed(seed);
    }

    @Override
    public long getSeed() {
        return noiseA.getSeed();
    }

    @Override
    public float getNoiseWithSeed(float x, float y, long seed) {
        return combiner.applyAsFloat(
            noiseA.getNoiseWithSeed(x, y, seed),
            noiseB.getNoiseWithSeed(x, y, seed));
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, long seed) {
        return combiner.applyAsFloat(
            noiseA.getNoiseWithSeed(x, y, z, seed),
            noiseB.getNoiseWithSeed(x, y, z, seed));
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, long seed) {
        return combiner.applyAsFloat(
            noiseA.getNoiseWithSeed(x, y, z, w, seed),
            noiseB.getNoiseWithSeed(x, y, z, w, seed));
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, float u, long seed) {
        return combiner.applyAsFloat(
            noiseA.getNoiseWithSeed(x, y, z, w, u, seed),
            noiseB.getNoiseWithSeed(x, y, z, w, u, seed));
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, float u, float v, long seed) {
        return combiner.applyAsFloat(
            noiseA.getNoiseWithSeed(x, y, z, w, u, v, seed),
            noiseB.getNoiseWithSeed(x, y, z, w, u, v, seed));
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, float u, float v, float m, long seed) {
        return combiner.applyAsFloat(
            noiseA.getNoiseWithSeed(x, y, z, w, u, v, m, seed),
            noiseB.getNoiseWithSeed(x, y, z, w, u, v, m, seed));
    }

    /**
     * @return "NCmb"
     */
    @Override
    public String getTag() {
        return "NCmb";
    }

    /**
     * Produces a String that describes everything needed to recreate this INoise in full. This String can be read back
     * in by {@link #stringDeserialize(String)} to reassign the described state to another INoise. The syntax here
     * should always start and end with the {@code `} character, which is used by
     * {@link Serializer#deserialize(String)} to identify the portion of a String that can be read back. The
     * {@code `} character should not be otherwise used unless to serialize another INoise that this uses.
     *
     * @return a String that describes this INoise for serialization
     */
    @Override
    public String stringSerialize() {
        String a = Serializer.serialize(noiseA);
        String b = Serializer.serialize(noiseB);
        return "`" + a.length() + '~' + a + '~' + b.length() + '~' + b + '~' + combiner.tag + "`";
    }

    /**
     * Given a serialized String produced by {@link #stringSerialize()}, reassigns this INoise to have the described
     * state from the given String. The serialized String must have been produced by the same class as this object is.
     *
     * @param data a serialized String, typically produced by {@link #stringSerialize()}
     * @return this INoise, after being modified (if possible)
     */
    @Override
    public NoiseCombiner stringDeserialize(String data) {
        int pos = data.indexOf('`');
        int len = Base.BASE10.readInt(data, pos+1, pos = data.indexOf('~', pos+2));
        setNoiseA(Serializer.deserialize(data.substring(pos+1, pos=pos+1+len)));
        len = Base.BASE10.readInt(data, pos+1, pos = data.indexOf('~', pos+2));
        setNoiseB(Serializer.deserialize(data.substring(pos+1, pos = pos+1+len)));
        setCombiner(Combiners.get(data.substring(pos+1, data.indexOf('`', pos + 1))));
        return this;
    }

    @Override
    public final boolean equals(Object o) {
        if (!(o instanceof NoiseCombiner)) return false;

        NoiseCombiner that = (NoiseCombiner) o;
        return noiseA.equals(that.noiseA) && noiseB.equals(that.noiseB) && combiner.equals(that.combiner);
    }

    @Override
    public int hashCode() {
        int result = noiseA.hashCode();
        result = 31 * result + noiseB.hashCode();
        result = 31 * result + combiner.hashCode();
        return result;
    }

    @Override
    @GwtIncompatible
    public List<Class<?>> getSerializersNeeded() {
        return Arrays.asList(noiseA.getClass(), noiseB.getClass());
    }
}
