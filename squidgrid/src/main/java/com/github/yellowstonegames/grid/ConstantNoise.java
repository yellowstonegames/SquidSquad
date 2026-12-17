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
import com.github.tommyettinger.digital.BitConversion;

/**
 * Makes 1D through 7D results that are always the same regardless of inputs. This is meant to be usable with
 * {@link NoiseSelector} as a potential selector or a flat-area generator, or {@link NoiseCombiner} to combine a
 * constant factor with some other noise.
 */
public class ConstantNoise implements INoise {
    public static final ConstantNoise instance = new ConstantNoise();
    public float result;

    public ConstantNoise() {
        this(0f);
    }

    public ConstantNoise(final float result) {
        this.result = result;
    }

    /**
     * Gets the minimum dimension supported by this generator, which is 2.
     *
     * @return the minimum supported dimension, 2
     */
    @Override
    public int getMinDimension() {
        return 1;
    }

    /**
     * Gets the maximum dimension supported by this generator, which is 7.
     *
     * @return the maximum supported dimension, 7
     */
    @Override
    public int getMaxDimension() {
        return 7;
    }

    /**
     * Returns true because this generator can be seeded with {@link #setSeed(long)} and retrieved with
     * {@link #getSeed()}.
     *
     * @return true
     */
    @Override
    public boolean hasEfficientSetSeed() {
        return true;
    }

    /**
     * Sets the seed to the given int representing the bits of the float {@link #result}, usually obtained by
     * {@link #getSeed()}. The upper 32 bits are not used. The float result you give this can be converted to a long
     * "seed" using {@code (long)BitConversion.floatToIntBits(result)}.
     * Consider using {@link #setResult(float)} instead.
     *
     * @param seed an int seed representing the float bits of {@link #result}
     * @see #setResult(float)
     */
    @Override
    public void setSeed(long seed) {
        this.result = BitConversion.intBitsToFloat((int)seed);
    }

    /**
     * Gets the current seed of the generator, as the int bits of {@link #result} that are cast to long.
     * Consider using {@link #getResult()} instead.
     *
     * @return an int seed, cast to long, storing the bits of {@link #result}
     * @see #getResult()
     */
    @Override
    public long getSeed() {
        return BitConversion.floatToIntBits(result);
    }

    /**
     * Gets the float {@link #result} directly, without converting to or from bits like {@link #getSeed()}.
     * @return the constant result this INoise returns
     */
    public float getResult() {
        return result;
    }

    /**
     * Sets the float {@link #result} directly, without converting to or from bits like {@link #setSeed(long)}.
     * @param result what constant result this INoise should return
     */
    public void setResult(float result) {
        this.result = result;
    }

    /**
     * Returns the constant String {@code "CnsN"} that identifies this in serialized Strings.
     *
     * @return a short String constant that identifies this INoise type, {@code "CnsN"}
     */
    @Override
    public String getTag() {
        return "CnsN";
    }

    public String stringSerialize() {
        return "`" + result + "`";
    }

    public ConstantNoise stringDeserialize(String data) {
        result = (Base.BASE10.readFloat(data, 1, data.length() - 1));
        return this;
    }

    public static ConstantNoise recreateFromString(String data) {
        return new ConstantNoise(Base.BASE10.readFloat(data, 1, data.length() - 1));
    }

    /**
     * Creates a copy of this ConstantNoise.
     * @return a copy of this ConstantNoise
     */
    @Override
    public ConstantNoise copy() {
        return new ConstantNoise(this.result);
    }

    @Override
    public float getNoise(final float x, final float y) {
        return result;
    }

    @Override
    public float getNoiseWithSeed(float x, float y, final long seed) {
        return result;
    }

    @Override
    public float getNoise(final float x, final float y, final float z) {
        return result;
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, final long seed) {
        return result;
    }

    @Override
    public float getNoise(final float x, final float y, final float z, final float w) {
        return result;
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, final long seed) {
        return result;
    }


    @Override
    public float getNoise(final float x, final float y, final float z, final float w, final float u) {
        return result;
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, float u, long seed) {
        return result;
    }

    @Override
    public float getNoise(final float x, final float y, final float z, final float w, final float u, final float v) {
        return result;
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, float u, float v, long seed) {
        return result;
    }


    @Override
    public float getNoise(final float x, final float y, final float z, final float w, final float u, final float v, final float m) {
        return result;
    }
    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, float u, float v, float m, long seed) {
        return result;
    }

    @Override
    public String toString() {
        return "ConstantNoise{" +
                "result=" + result +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        ConstantNoise that = (ConstantNoise) o;

        return BitConversion.floatToIntBits(result) == BitConversion.floatToIntBits(that.result);
    }

    @Override
    public int hashCode() {
        return BitConversion.floatToIntBits(result);
    }
}
