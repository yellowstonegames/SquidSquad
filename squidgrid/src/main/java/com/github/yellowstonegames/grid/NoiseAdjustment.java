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
import com.github.tommyettinger.digital.Interpolations;
import com.github.tommyettinger.digital.Interpolations.InterpolationFunction;
import com.github.tommyettinger.digital.Interpolations.Interpolator;
import com.github.tommyettinger.digital.TrigTools;
import com.github.yellowstonegames.core.ISerializersNeeded;
import com.github.yellowstonegames.core.annotations.GwtIncompatible;

import java.util.Collections;
import java.util.List;

/**
 * Wraps another {@link INoise} and alters its output by running it through an {@link Interpolator}. The {@code [-1,1]}
 * range for noise is mapped to the {@code [0,1]} range that Interpolator uses, and mapped back afterward. This uses
 * Interpolator rather than the slightly-simpler {@link InterpolationFunction} because an Interpolator can be serialized
 * just by storing its {@link Interpolator#getTag()}, and loaded by looking up its tag.
 * <br>
 * Example usage:
 * <pre>
 *     Interpolator spline_06_03 = new Interpolator("spline_06_03", (f) -> MathTools.barronSpline(f, 0.6f, 0.3f));
 *     NoiseAdjustment centralizeLow = new NoiseAdjustment(new SimplexNoise(12345), spline_06_03);
 * </pre>
 * The Interpolator is created separately so that it can be created (and thus registered) before any saving or loading
 * step might happen. You may want to create Interpolators in their own file, much like how the Interpolations class
 * defines many Interpolators for later usage. The NoiseAdjustment can use any INoise, such as a {@link Noise} or here
 * a {@link SimplexNoise}.
 */
public class NoiseAdjustment implements INoise, ISerializersNeeded {
    public INoise wrapped;
    public Interpolator adjustment;

    /**
     * The same as calling {@code new NoiseAdjustment(new SimplexNoise(123), Interpolations.smooth)}.
     */
    public NoiseAdjustment(){
        this(new SimplexNoise(123), Interpolations.smooth);
    }

    /**
     * Creates a NoiseAdjustment wrapping the given INoise and modifying its output with the given Interpolator.
     * @param toWrap an INoise, such as a {@link Noise} or {@link SimplexNoise}
     * @param adjust an Interpolator, such as {@link Interpolations#exp5}, to apply to the output of the INoise
     */
    public NoiseAdjustment(INoise toWrap, Interpolator adjust) {
        this.wrapped = toWrap;
        this.adjustment = adjust;
    }

    /**
     * Copies the given NoiseAdjustment, using {@link INoise#copy()} to deep-copy the wrapped INoise, and just making
     * a shallow copy of the adjustment because it is immutable.
     * @param other another NoiseAdjustment to copy
     */
    public NoiseAdjustment(NoiseAdjustment other) {
        this.wrapped = other.getWrapped().copy();
        this.adjustment = other.getAdjustment();
    }

    public INoise getWrapped() {
        return wrapped;
    }

    public NoiseAdjustment setWrapped(INoise wrapped) {
        this.wrapped = wrapped;
        return this;
    }

    public Interpolator getAdjustment() {
        return adjustment;
    }

    public NoiseAdjustment setAdjustment(Interpolator adjustment) {
        this.adjustment = adjustment;
        return this;
    }

    @Override
    public int getMinDimension() {
        return wrapped.getMinDimension();
    }

    @Override
    public int getMaxDimension() {
        return wrapped.getMaxDimension();
    }

    @Override
    public boolean hasEfficientSetSeed() {
        return wrapped.hasEfficientSetSeed();
    }

    @Override
    public NoiseAdjustment copy() {
        return new NoiseAdjustment(wrapped.copy(), adjustment);
    }

    @Override
    public float getNoise(float x, float y) {
        return 2f * (-0.5f + adjustment.apply(0.5f + 0.5f * wrapped.getNoise(x, y)));
    }

    @Override
    public float getNoise(float x, float y, float z) {
        return 2f * (-0.5f + adjustment.apply(0.5f + 0.5f * wrapped.getNoise(x, y, z)));
    }

    @Override
    public float getNoise(float x, float y, float z, float w) {
        return 2f * (-0.5f + adjustment.apply(0.5f + 0.5f * wrapped.getNoise(x, y, z, w)));
    }

    @Override
    public float getNoise(float x, float y, float z, float w, float u) {
        return 2f * (-0.5f + adjustment.apply(0.5f + 0.5f * wrapped.getNoise(x, y, z, w, u)));
    }

    @Override
    public float getNoise(float x, float y, float z, float w, float u, float v) {
        return 2f * (-0.5f + adjustment.apply(0.5f + 0.5f * wrapped.getNoise(x, y, z, w, u, v)));
    }

    @Override
    public float getNoise(float x, float y, float z, float w, float u, float v, float m) {
        return 2f * (-0.5f + adjustment.apply(0.5f + 0.5f * wrapped.getNoise(x, y, z, w, u, v, m)));
    }

    @Override
    public void setSeed(long seed) {
        wrapped.setSeed(seed);
    }

    @Override
    public long getSeed() {
        return wrapped.getSeed();
    }

    @Override
    public float getNoiseWithSeed(float x, float y, long seed) {
        return 2f * (-0.5f + adjustment.apply(0.5f + 0.5f * wrapped.getNoiseWithSeed(x, y, seed)));
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, long seed) {
        return 2f * (-0.5f + adjustment.apply(0.5f + 0.5f * wrapped.getNoiseWithSeed(x, y, z, seed)));
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, long seed) {
        return 2f * (-0.5f + adjustment.apply(0.5f + 0.5f * wrapped.getNoiseWithSeed(x, y, z, w, seed)));
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, float u, long seed) {
        return 2f * (-0.5f + adjustment.apply(0.5f + 0.5f * wrapped.getNoiseWithSeed(x, y, z, w, u, seed)));
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, float u, float v, long seed) {
        return 2f * (-0.5f + adjustment.apply(0.5f + 0.5f * wrapped.getNoiseWithSeed(x, y, z, w, u, v, seed)));
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, float u, float v, float m, long seed) {
        return 2f * (-0.5f + adjustment.apply(0.5f + 0.5f * wrapped.getNoiseWithSeed(x, y, z, w, u, v, m, seed)));
    }

    /**
     * @return "NAdj"
     */
    @Override
    public String getTag() {
        return "NAdj";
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
        String w = Serializer.serialize(wrapped);
        return "`" + w.length() + '~' + w + '~' + adjustment.getTag() + "`";
    }

    /**
     * Given a serialized String produced by {@link #stringSerialize()}, reassigns this INoise to have the described
     * state from the given String. The serialized String must have been produced by the same class as this object is.
     *
     * @param data a serialized String, typically produced by {@link #stringSerialize()}
     * @return this INoise, after being modified (if possible)
     */
    @Override
    public NoiseAdjustment stringDeserialize(String data) {
        int pos = data.indexOf('`');
        int len = Base.BASE10.readInt(data, pos+1, pos = data.indexOf('~', pos+2));
        setWrapped(Serializer.deserialize(data.substring(pos+1, pos = pos+1+len)));
        setAdjustment(Interpolations.get(data.substring(pos+1, data.indexOf('`', pos+2))));
        return this;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        NoiseAdjustment that = (NoiseAdjustment) o;

        if (!wrapped.equals(that.wrapped)) return false;
        return adjustment.equals(that.adjustment);
    }

    @Override
    public int hashCode() {
        int result = wrapped.hashCode();
        result = 31 * result + adjustment.hashCode();
        return result;
    }

    @Override
    @GwtIncompatible
    public List<Class<?>> getSerializersNeeded() {
        return Collections.singletonList(wrapped.getClass());
    }

    /**
     * Defines some extra Interpolator instances that are mostly useful with NoiseAdjustment.
     * The middle for these refers to noise results that are 0 before adjusting, and the ends are
     * noise results that are either -1 or 1.
     */
    public static final class ExtraInterpolators {
        /**
         * An Interpolator that reaches its final value halfway through, then slowly drops back down to the start value.
         */
        public static final Interpolator middleHighEndsLow = new Interpolator("middleHighEndsLow", (a) -> TrigTools.sinSmootherTurns(a * 0.5f));
        /**
         * An Interpolator that starts and ends at its final value, dropping slowly to the start value in the middle.
         */
        public static final Interpolator middleLowEndsHigh= new Interpolator("middleLowEndsHigh", (a) -> 1f - TrigTools.sinSmootherTurns(a * 0.5f));
        /**
         * An Interpolator that suddenly reaches its final value halfway through, then rapidly drops back down to the start value.
         */
        public static final Interpolator middleSpike = new Interpolator("middleSpike", (a) -> {
            if(a > 0.5f) a = 1f - a;
            return 1f - TrigTools.cosSmootherTurns(a * 0.5f);
        });
        /**
         * An Interpolator that starts and ends at its final value, dropping rapidly to the start value in the middle.
         */
        public static final Interpolator middleDrop = new Interpolator("middleDrop", (a) -> {
            if(a > 0.5f) a = 1f - a;
            return TrigTools.cosSmootherTurns(a * 0.5f);
        });

        /**
         * Creates and registers a new Interpolator with the given {@code newTag}, based on an existing Interpolator
         * raised to the given power.
         * @param newTag the tag to register the new Interpolator with
         * @param existing an existing InterpolationFunction; this can be an Interpolator's {@link Interpolator#fn}
         * @param power the exponent to raise the output of {@code existing.fn.apply()} to.
         * @return a newly-registered Interpolator with the given newTag
         */
        public static Interpolator toPower(String newTag, InterpolationFunction existing, float power) {
            return new Interpolator(newTag, (a) -> (float)Math.pow(existing.apply(a), power));
        }

        /**
         * {@link #middleHighEndsLow} raised to the 2.0 power.
         */
        public static final Interpolator smoothMiddleHighEndsLow = toPower("smoothMiddleHighEndsLow", middleHighEndsLow.fn, 2f);
        /**
         * like {@link #smoothMiddleHighEndsLow}, but complemented so it starts high and drops smoothly.
         */
        public static final Interpolator smoothMiddleLowEndsHigh = new Interpolator("smoothMiddleLowEndsHigh",
            (a) -> {
                a = TrigTools.sinSmootherTurns(a * 0.5f);
                return 1 - a * a;
            });
        /**
         * {@link #middleSpike} raised to the 2.0 power.
         */
        public static final Interpolator thinMiddleSpike = toPower("thinMiddleSpike", middleSpike.fn, 2f);
        /**
         * Like {@link #thinMiddleSpike}, but complemented so it has a thin valley going down rather than a spike up.
         */
        public static final Interpolator thinMiddleDrop = new Interpolator("thinMiddleDrop", (a) -> {
            if(a > 0.5f) a = 1f - a;
            a = 1f - TrigTools.cosSmootherTurns(a * 0.5f);
            return 1 - a * a;
        });
    }
}
