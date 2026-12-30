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
import com.github.tommyettinger.digital.TrigTools;
import com.github.yellowstonegames.core.ISerializersNeeded;
import com.github.yellowstonegames.core.annotations.GwtIncompatible;
import static com.github.yellowstonegames.grid.INoise.*;

import java.util.Collections;
import java.util.List;

/**
 * Extends {@link NoiseWrapper} to allow setting lacunarity and gain for multiple-octave noise.
 * This feature isn't always needed, but can be useful.
 * See the docs on {@link #getLacunarity()} and {@link #getGain()} for more information on these two values.
 */
public class NoiseWrapperDetailed extends NoiseWrapper implements INoise, ISerializersNeeded {
    /**
     * Affects how frequency changes in later octaves; the default is 2.
     */
    protected float lacunarity = 2f;
    /**
     * Affects how much later octaves are weighted in the total result; the default is 0.5f .
     */
    protected float gain = 0.5f;
    /**
     * Calculated internally by {@link #calculateFractalBounding()} when {@link #octaves} or {@link #gain} changes.
     */
    protected float fractalBounding = 1f;

    public NoiseWrapperDetailed() {
        this(new SimplexNoise(123L), 0.03125f, FBM, 1, false);

    }

    public NoiseWrapperDetailed(INoise toWrap){
        this(toWrap, 0.03125f, FBM, 1, false);
    }

    public NoiseWrapperDetailed(INoise toWrap, float frequency, int mode, int octaves){
        this(toWrap, frequency, mode, octaves, false);
    }

    public NoiseWrapperDetailed(INoise toWrap, float frequency, int mode, int octaves, boolean fractalSpiral) {
        this(toWrap, frequency, mode, octaves, fractalSpiral, 2f, 0.5f);

    }
    public NoiseWrapperDetailed(INoise toWrap, float frequency, int mode, int octaves, boolean fractalSpiral, float lacunarity, float gain) {
        wrapped = toWrap;
        this.frequency = frequency;
        this.mode = mode;
        this.octaves = octaves;
        this.fractalSpiral = fractalSpiral;
        this.lacunarity = lacunarity;
        this.gain = gain;
        calculateFractalBounding();
    }

    public NoiseWrapperDetailed(INoise toWrap, long seed, float frequency, int mode, int octaves) {
        this(toWrap, seed, frequency, mode, octaves, false);
    }

    public NoiseWrapperDetailed(INoise toWrap, long seed, float frequency, int mode, int octaves, boolean fractalSpiral) {
        this(toWrap, seed, frequency, mode, octaves, fractalSpiral, 2f, 0.5f);
    }
    public NoiseWrapperDetailed(INoise toWrap, long seed, float frequency, int mode, int octaves, boolean fractalSpiral, float lacunarity, float gain) {
        wrapped = toWrap;
        setSeed(seed);
        this.frequency = frequency;
        this.mode = mode;
        this.octaves = octaves;
        this.fractalSpiral = fractalSpiral;
        this.lacunarity = lacunarity;
        this.gain = gain;
        calculateFractalBounding();
    }

    public NoiseWrapperDetailed(NoiseWrapperDetailed other) {
        setWrapped(other.getWrapped().copy());
        setFrequency(other.getFrequency());
        setMode(other.getMode());
        setFractalSpiral(other.isFractalSpiral());
        setLacunarity(other.getLacunarity());
        this.octaves = other.getOctaves();
        this.gain = other.getGain();
        calculateFractalBounding();
    }

    /**
     * Gets the INoise instance this uses for all its internal generation.
     *
     * @return the INoise instance this uses
     */
    public INoise getWrapped() {
        return wrapped;
    }

    /**
     * Sets the INoise instance this uses for all its internal generation.
     *
     * @param wrapped any non-null INoise; if null, it is ignored
     * @return this, for chaining
     */
    public NoiseWrapperDetailed setWrapped(INoise wrapped) {
        if(wrapped != null) this.wrapped = wrapped;
        return this;
    }

    /**
     * Gets the frequency of the noise's first octave; defaults to 0.03125f, or 1f/32f .
     * The frequency is a multiplier applied to every x, y, etc. component of noise.
     * Higher frequencies have more frequent changes and can change more abruptly.
     * Lower frequencies change slowly and have larger details.
     *
     * @return the current frequency
     */
    public float getFrequency() {
        return frequency;
    }

    /**
     * Sets the frequency of the noise's first octave; defaults to 0.03125f, or 1f/32f .
     * The frequency is a multiplier applied to every x, y, etc. component of noise.
     * Higher frequencies have more frequent changes and can change more abruptly.
     * Lower frequencies change slowly and have larger details.
     *
     * @param frequency the frequency to use
     * @return this, for chaining
     */
    public NoiseWrapperDetailed setFrequency(float frequency) {
        this.frequency = frequency;
        return this;
    }

    /**
     * Gets the noise mode (also called fractal type), which affects how multiple octaves are combined into one output.
     * The options are the ints 0 to 4, matching {@link #FBM}, {@link #BILLOW}, {@link #RIDGED_MULTI},
     * {@link #DOMAIN_WARP}, and {@link #EXO}. Any other int is treated as 0 (FBM).
     *
     * @return an int between 0 and 4, corresponding to {@link #FBM}, {@link #BILLOW}, {@link #RIDGED_MULTI}, {@link #DOMAIN_WARP}, or {@link #EXO}
     */
    public int getMode() {
        return mode;
    }

    /**
     * Sets the noise mode (also called fractal type), which affects how multiple octaves are combined into one output.
     * The options are the ints 0 to 4, matching {@link #FBM}, {@link #BILLOW}, {@link #RIDGED_MULTI},
     * {@link #DOMAIN_WARP}, and {@link #EXO}. Any other int is treated as 0 (FBM).
     *
     * @param mode an int between 0 and 4, corresponding to {@link #FBM}, {@link #BILLOW}, {@link #RIDGED_MULTI}, {@link #DOMAIN_WARP}, or {@link #EXO}
     * @return this, for chaining
     */
    public NoiseWrapperDetailed setMode(int mode) {
        this.mode = mode;
        return this;
    }

    /**
     * Gets the noise mode (also called fractal type), which affects how multiple octaves are combined into one output.
     * The options are the ints 0 to 4, matching {@link #FBM}, {@link #BILLOW}, {@link #RIDGED_MULTI},
     * {@link #DOMAIN_WARP}, and {@link #EXO}. Any other int is treated as 0 (FBM).
     * <br>
     * This overload is provided for compatibility with the earlier {@link Noise} class.
     *
     * @return an int between 0 and 4, corresponding to {@link #FBM}, {@link #BILLOW}, {@link #RIDGED_MULTI}, {@link #DOMAIN_WARP}, or {@link #EXO}
     */
    public int getFractalType() {
        return mode;
    }

    /**
     * Sets the noise mode (also called fractal type), which affects how multiple octaves are combined into one output.
     * The options are the ints 0 to 4, matching {@link #FBM}, {@link #BILLOW}, {@link #RIDGED_MULTI},
     * {@link #DOMAIN_WARP}, and {@link #EXO}. Any other int is treated as 0 (FBM).
     * <br>
     * This overload is provided for compatibility with the earlier {@link Noise} class.
     *
     * @param mode an int between 0 and 4, corresponding to {@link #FBM}, {@link #BILLOW}, {@link #RIDGED_MULTI}, {@link #DOMAIN_WARP}, or {@link #EXO}
     * @return this, for chaining
     */
    public NoiseWrapperDetailed setFractalType(int mode) {
        this.mode = mode;
        return this;
    }

    /**
     * Gets the number of octaves of noise this uses per call to a getNoise method.
     * Each octave typically has a different frequency and contributes a different amount to the resulting noise.
     * With the default mode ({@link #FBM}, 2 or more octaves start to change noise from looking like blobs to looking
     * like a cloudy, indistinct field of actual continuous noise.
     * <br>
     * The change in frequency is controlled by {@link #getLacunarity()} and the change in contribution is controlled by
     * {@link #getGain()}.
     *
     * @return how many octaves this uses to increase detail
     */
    public int getOctaves() {
        return octaves;
    }

    /**
     * Sets the number of octaves of noise this uses per call to a getNoise method.
     * Each octave typically has a different frequency and contributes a different amount to the resulting noise.
     * With the default mode ({@link #FBM}, 2 or more octaves start to change noise from looking like blobs to looking
     * like a cloudy, indistinct field of actual continuous noise.
     * <br>
     * The change in frequency is controlled by {@link #getLacunarity()} and the change in contribution is controlled by
     * {@link #getGain()}.
     *
     * @param octaves how many octaves to use to increase detail; must be at least 1.
     */
    public NoiseWrapperDetailed setOctaves(int octaves) {
        if(this.octaves != (this.octaves = Math.max(1, octaves)))
            calculateFractalBounding();
        return this;
    }

    /**
     * The same as {@link #getOctaves()}.
     * <br>
     * This overload is provided for compatibility with the earlier {@link Noise} class.
     *
     * @return how many octaves this uses to increase detail
     */
    public int getFractalOctaves() {
        return octaves;
    }

    /**
     * The same as {@link #setOctaves(int)}.
     * <br>
     * This overload is provided for compatibility with the earlier {@link Noise} class.
     *
     * @param octaves how many octaves to use to increase detail; must be at least 1.
     */
    public NoiseWrapperDetailed setFractalOctaves(int octaves) {
        if(this.octaves != (this.octaves = Math.max(1, octaves)))
            calculateFractalBounding();
        return this;
    }

    /**
     * If set to true, then later octaves will each have their coordinates rotated to avoid axis artifacts.
     * The default is false. Some types of INoise don't benefit from this at all, but some do.
     *
     * @return true if fractal spiral mode is enabled
     */
    public boolean isFractalSpiral() {
        return fractalSpiral;
    }

    /**
     * If true, then later octaves will each have their coordinates rotated to avoid axis artifacts.
     * The default is false. Some types of INoise don't benefit from this at all, but some do.
     *
     * @param fractalSpiral true to enable fractal spiral mode
     * @return this, for chaining
     */
    public NoiseWrapperDetailed setFractalSpiral(boolean fractalSpiral) {
        this.fractalSpiral = fractalSpiral;
        return this;
    }

    /**
     * Gets the lacunarity of the noise, which affects it when it has multiple octaves; defaults to 2.
     * This is the amount the frequency is multiplied by at every octave after the first.
     * Higher lacunarity makes later octaves have smaller details; lower lacunarity makes later octaves have larger
     * details. Lacunarity typically isn't 1 or less very often, since that makes later octaves have larger details than
     * the first octave, and the later octaves usually contribute less (see {@link #getGain()}).
     *
     * @return the lacunarity
     */
    public float getLacunarity() {
        return lacunarity;
    }

    /**
     * Sets the lacunarity of the noise, which affects it when it has multiple octaves; defaults to 2.
     * This is the amount the frequency is multiplied by at every octave after the first.
     * Higher lacunarity makes later octaves have smaller details; lower lacunarity makes later octaves have larger
     * details. Lacunarity typically isn't 1 or less very often, since that makes later octaves have larger details than
     * the first octave, and the later octaves usually contribute less (see {@link #getGain()}).
     *
     * @param lacunarity the lacunarity to use
     * @return this, for chaining
     */
    public NoiseWrapperDetailed setLacunarity(float lacunarity) {
        this.lacunarity = lacunarity;
        return this;
    }

    /**
     * Gets the gain (also called persistence) of the noise, which affects it when it has multiple octaves; defaults to
     * 0.5f . This affects the weight of octaves after the first, making later octaves typically less significant.
     * This can also make later octaves more significant, for rare reasons, if you set gain to greater than 1.
     * Normally, gain is greater than 0 and less than 1, making later octaves contribute less than the first.
     *
     * @return the gain
     */
    public float getGain() {
        return gain;
    }

    /**
     * Sets the gain (also called persistence) of the noise, which affects it when it has multiple octaves; defaults to
     * 0.5f . This affects the weight of octaves after the first, making later octaves typically less significant.
     * This can also make later octaves more significant, for rare reasons, if you set gain to greater than 1.
     * Normally, gain is greater than 0 and less than 1, making later octaves contribute less than the first.
     *
     * @param gain the gain to use
     * @return this, for chaining
     */
    public NoiseWrapperDetailed setGain(float gain) {
        if(this.gain != (this.gain = gain))
            calculateFractalBounding();
        return this;
    }

    /**
     * Uses the current {@link #octaves} and {@link #gain} to calculate the limit of how far the noise can go from 0,
     * and assigns {@link #fractalBounding} to be the inverse of that value. This allows multiplying by fractalBounding
     * to bring multiple-octave noise results back to the -1 to 1 range.
     */
    protected void calculateFractalBounding() {
        float amp = gain;
        float ampFractal = 1;
        for (int i = 1; i < octaves; i++) {
            ampFractal += amp;
            amp *= gain;
        }
        fractalBounding = 1f / ampFractal;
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
    public String getTag() {
        return "WraD";
//        return "Wrap[" + wrapped.getTag() + "]";
    }

    @Override
    public String stringSerialize() {
        String w = Serializer.serialize(wrapped);
        return "`" +
            frequency + '~' +
            mode + '~' +
            octaves + '~' +
            (fractalSpiral ? '1' : '0') + "~" +
            lacunarity + '~' +
            gain + '~' +
            w.length() + '~' +
            w + '`';
    }

    @Override
    public NoiseWrapperDetailed stringDeserialize(String data) {
        int pos = data.indexOf('`');
        setFrequency(Base.BASE10.readFloat(data, pos+1, pos = data.indexOf('~', pos+2)));
        setMode(Base.BASE10.readInt(data, pos+1, pos = data.indexOf('~', pos+2)));
        octaves = (Base.BASE10.readInt(data, pos+1, pos = data.indexOf('~', pos+2)));
        // This will only read in 1 for on, or anything else for off, but...
        // ... subclasses might not use fractalSpiral. They can repurpose this to store any int.
        setFractalSpiral(Base.BASE10.readInt(data, pos+1, pos = data.indexOf('~', pos+2)) == 1);
        setLacunarity(Base.BASE10.readFloat(data, pos+1, pos = data.indexOf('~', pos+2)));
        gain = (Base.BASE10.readFloat(data, pos+1, pos = data.indexOf('~', pos+2)));
        int length = Base.BASE10.readInt(data, pos+1, pos = data.indexOf('~', pos+2));
        setWrapped(Serializer.deserialize(data.substring(pos+1, pos + 1 + length)));
        calculateFractalBounding();
        return this;
    }

    public static NoiseWrapperDetailed recreateFromString(String data) {
        int pos = data.indexOf('`');
        float frequency=(Base.BASE10.readFloat(data, pos+1, pos = data.indexOf('~', pos+2)));
        int mode=(Base.BASE10.readInt(data, pos+1, pos = data.indexOf('~', pos+2)));
        int octaves=(Base.BASE10.readInt(data, pos+1, pos = data.indexOf('~', pos+2)));
        // This will only read in 1 for on, or anything else for off, but...
        // ... subclasses might not use fractalSpiral. They can repurpose this to store any int.
        boolean fractalSpiral=(Base.BASE10.readInt(data, pos+1, pos = data.indexOf('~', pos+2)) == 1);
        float lacunarity=(Base.BASE10.readFloat(data, pos+1, pos = data.indexOf('~', pos+2)));
        float gain=(Base.BASE10.readFloat(data, pos+1, pos = data.indexOf('~', pos+2)));
        int length = Base.BASE10.readInt(data, pos+1, pos = data.indexOf('~', pos+2));
        INoise wrapped=(Serializer.deserialize(data.substring(pos+1, pos + 1 + length)));
        return new NoiseWrapperDetailed(wrapped, frequency, mode, octaves, fractalSpiral, lacunarity, gain);
    }

    @Override
    public NoiseWrapperDetailed copy() {
        return new NoiseWrapperDetailed(this);
    }

    @Override
    public String toString() {
        return "NoiseWrapperDetailed{" +
                "wrapped=" + wrapped +
                ", frequency=" + frequency +
                ", mode=" + mode +
                ", octaves=" + octaves +
                ", fractalSpiral=" + fractalSpiral +
                ", lacunarity=" + lacunarity +
                ", gain=" + gain +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        NoiseWrapperDetailed that = (NoiseWrapperDetailed) o;

        if (Float.compare(that.frequency, frequency) != 0) return false;
        if (mode != that.mode) return false;
        if (octaves != that.octaves) return false;
        if (fractalSpiral != that.fractalSpiral) return false;
        if (Float.compare(that.lacunarity, lacunarity) != 0) return false;
        if (Float.compare(that.gain, gain) != 0) return false;
        return wrapped.equals(that.wrapped);
    }

    @Override
    public int hashCode() {
        int result = wrapped.hashCode();
        result = 31 * result + (frequency != +0.0f ? BitConversion.floatToIntBits(frequency) : 0);
        result = 31 * result + mode;
        result = 31 * result + octaves;
        result = 31 * result + (fractalSpiral ? 1 : 0);
        result = 31 * result + (lacunarity != +0.0f ? BitConversion.floatToIntBits(lacunarity) : 0);
        result = 31 * result + (gain != +0.0f ? BitConversion.floatToIntBits(gain) : 0);
        return result;
    }

    // The big part.

    @Override
    public float getNoise(float x, float y) {
        switch (mode) {
            default:
            case 0: return fbm(x * frequency, y * frequency, getSeed());
            case 1: return billow(x * frequency, y * frequency, getSeed());
            case 2: return ridged(x * frequency, y * frequency, getSeed());
            case 3: return warp(x * frequency, y * frequency, getSeed());
            case 4: return exo(x * frequency, y * frequency, getSeed());
        }
    }

    @Override
    public float getNoise(float x, float y, float z) {
        switch (mode) {
            default:
            case 0: return fbm(x * frequency, y * frequency, z * frequency, getSeed());
            case 1: return billow(x * frequency, y * frequency, z * frequency, getSeed());
            case 2: return ridged(x * frequency, y * frequency, z * frequency, getSeed());
            case 3: return warp(x * frequency, y * frequency, z * frequency, getSeed());
            case 4: return exo(x * frequency, y * frequency, z * frequency, getSeed());
        }
    }

    @Override
    public float getNoise(float x, float y, float z, float w) {
        switch (mode) {
            default:
            case 0: return fbm(x * frequency, y * frequency, z * frequency, w * frequency, getSeed());
            case 1: return billow(x * frequency, y * frequency, z * frequency, w * frequency, getSeed());
            case 2: return ridged(x * frequency, y * frequency, z * frequency, w * frequency, getSeed());
            case 3: return warp(x * frequency, y * frequency, z * frequency, w * frequency, getSeed());
            case 4: return exo(x * frequency, y * frequency, z * frequency, w * frequency, getSeed());
        }
    }

    @Override
    public float getNoise(float x, float y, float z, float w, float u) {
        switch (mode) {
            default:
            case 0: return fbm(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, getSeed());
            case 1: return billow(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, getSeed());
            case 2: return ridged(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, getSeed());
            case 3: return warp(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, getSeed());
            case 4: return exo(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, getSeed());
        }
    }

    @Override
    public float getNoise(float x, float y, float z, float w, float u, float v) {
        switch (mode) {
            default:
            case 0: return fbm(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, v * frequency, getSeed());
            case 1: return billow(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, v * frequency, getSeed());
            case 2: return ridged(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, v * frequency, getSeed());
            case 3: return warp(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, v * frequency, getSeed());
            case 4: return exo(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, v * frequency, getSeed());
        }
    }

    @Override
    public float getNoise(float x, float y, float z, float w, float u, float v, float m) {
        switch (mode) {
            default:
            case 0: return fbm(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, v * frequency, m * frequency, getSeed());
            case 1: return billow(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, v * frequency, m * frequency, getSeed());
            case 2: return ridged(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, v * frequency, m * frequency, getSeed());
            case 3: return warp(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, v * frequency, m * frequency, getSeed());
            case 4: return exo(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, v * frequency, m * frequency, getSeed());
        }
    }

    @Override
    public float getNoiseWithSeed(float x, float y, long seed) {
        switch (mode) {
            default:
            case 0: return fbm(x * frequency, y * frequency, seed);
            case 1: return billow(x * frequency, y * frequency, seed);
            case 2: return ridged(x * frequency, y * frequency, seed);
            case 3: return warp(x * frequency, y * frequency, seed);
            case 4: return exo(x * frequency, y * frequency, seed);
        }
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, long seed) {
        switch (mode) {
            default:
            case 0: return fbm(x * frequency, y * frequency, z * frequency, seed);
            case 1: return billow(x * frequency, y * frequency, z * frequency, seed);
            case 2: return ridged(x * frequency, y * frequency, z * frequency, seed);
            case 3: return warp(x * frequency, y * frequency, z * frequency, seed);
            case 4: return exo(x * frequency, y * frequency, z * frequency, seed);
        }
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, long seed) {
        switch (mode) {
            default:
            case 0: return fbm(x * frequency, y * frequency, z * frequency, w * frequency, seed);
            case 1: return billow(x * frequency, y * frequency, z * frequency, w * frequency, seed);
            case 2: return ridged(x * frequency, y * frequency, z * frequency, w * frequency, seed);
            case 3: return warp(x * frequency, y * frequency, z * frequency, w * frequency, seed);
            case 4: return exo(x * frequency, y * frequency, z * frequency, w * frequency, seed);
        }
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, float u, long seed) {
        switch (mode) {
            default:
            case 0: return fbm(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, seed);
            case 1: return billow(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, seed);
            case 2: return ridged(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, seed);
            case 3: return warp(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, seed);
            case 4: return exo(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, seed);
        }
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, float u, float v, long seed) {
        switch (mode) {
            default:
            case 0: return fbm(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, v * frequency, seed);
            case 1: return billow(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, v * frequency, seed);
            case 2: return ridged(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, v * frequency, seed);
            case 3: return warp(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, v * frequency, seed);
            case 4: return exo(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, v * frequency, seed);
        }
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, float u, float v, float m, long seed) {
        switch (mode) {
            default:
            case 0: return fbm(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, v * frequency, m * frequency, seed);
            case 1: return billow(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, v * frequency, m * frequency, seed);
            case 2: return ridged(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, v * frequency, m * frequency, seed);
            case 3: return warp(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, v * frequency, m * frequency, seed);
            case 4: return exo(x * frequency, y * frequency, z * frequency, w * frequency, u * frequency, v * frequency, m * frequency, seed);
        }
    }

    // 2D

    /**
     * Fractal Brownian Motion noise in 2D; this starts fairly smooth, usually, and adds finer and finer detail with
     * each additional octave. This is often considered the primary or default type of continuous noise.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float fbm(float x, float y, long seed) {
        float sum = wrapped.getNoiseWithSeed(x, y, seed);
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX2D(x, y);
                final float y2 = rotateY2D(x, y);
                x = x2; y = y2;
            }
            x *= lacunarity;
            y *= lacunarity;

            amp *= gain;
            sum += wrapped.getNoiseWithSeed(x, y, seed + i) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Billow noise in 2D; this has large flat areas of fairly high values, with wiggly
     * lines of low values running like folds throughout.
     * Much like {@link #ridged(float, float, long)} if it was inverted high-to-low.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float billow(float x, float y, long seed) {
        float sum = Math.abs(wrapped.getNoiseWithSeed(x, y, seed)) * 2 - 1;
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX2D(x, y);
                final float y2 = rotateY2D(x, y);
                x = x2; y = y2;
            }
            x *= lacunarity;
            y *= lacunarity;

            amp *= gain;
            sum += (Math.abs(wrapped.getNoiseWithSeed(x, y, seed + i)) * 2 - 1) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Ridged noise in 2D (sometimes called Ridged Multi-Fractal); this has large flat areas of low values, with wiggly
     * lines of high values running like veins throughout.
     * Much like {@link #billow(float, float, long)} if it was inverted high-to-low.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float ridged(float x, float y, long seed) {
        float sum = 1 - Math.abs(wrapped.getNoiseWithSeed(x, y, seed)) * 2;
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX2D(x, y);
                final float y2 = rotateY2D(x, y);
                x = x2; y = y2;
            }
            x *= lacunarity;
            y *= lacunarity;

            amp *= gain;
            sum += (1 - Math.abs(wrapped.getNoiseWithSeed(x, y, seed + i)) * 2) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Domain-warped noise in 2D; this is identical to {@link #fbm(float, float, long)} with
     * one octave, but with more it looks rounded and bubbly.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float warp(float x, float y, long seed) {
        float latest = wrapped.getNoiseWithSeed(x, y, seed);
        float sum = latest;
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX2D(x, y);
                final float y2 = rotateY2D(x, y);
                x = x2; y = y2;
            }
            x = x * 2f;
            y = y * 2f;
            final int idx = (int) (latest * 8192) & TrigTools.TABLE_MASK;
            float a = TrigTools.SIN_TABLE[idx],
                    b = TrigTools.SIN_TABLE[idx + (8192 / 2) & TrigTools.TABLE_MASK];

            amp *= gain;
            sum += (latest = wrapped.getNoiseWithSeed(x + a, y + b, seed + i)) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Exoplanet noise in 2D, meant to loosely imitate the battered surface of an alien world.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float exo(float x, float y, long seed) {
        float power = 0.5f;

        float striation1 = wrapped.getNoiseWithSeed(x * 0.25f, y * 0.25f, seed + 1111);
        float distort1 = wrapped.getNoiseWithSeed(x * 0.3f, y * 0.3f, seed + 2222);
        float noise1 = wrapped.getNoiseWithSeed(x + striation1 - distort1, y + striation1 + distort1, seed) * power;
        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX2D(x, y);
                final float y2 = rotateY2D(x, y);
                x = x2; y = y2;
            }
            float striation2 = wrapped.getNoiseWithSeed(x * 0.125f, y * 0.125f, seed + i + 3333);
            float distort2 = wrapped.getNoiseWithSeed(x * 0.15f, y * 0.15f, seed + i + 4444);
            float noise2 = wrapped.getNoiseWithSeed(x * 0.5f + striation2 - distort2, y * 0.5f + striation2 + distort2, seed + i) * 1.5f;
//            float roughness = wrapped.getNoiseWithSeed(x * 0.166f, y * 0.166f, seed + i + 5555) - 0.3f;
//            float bumpDistort = wrapped.getNoiseWithSeed(x * 5f, y * 5f, seed + i + 6666);
//            float bumpNoise = wrapped.getNoiseWithSeed((bumpDistort + x) * 2f, y * 2f, seed + i + 7777);
            x *= lacunarity;
            y *= lacunarity;
            power *= gain;
            noise1 += (noise2 * noise2 * noise2) * power;
//            noise1 += (noise2 * noise2 * noise2 + roughness * bumpNoise) * power;
        }

        noise1 *= 3.3333333f * fractalBounding;
        // tanhRougher, from digital.
        // -1f + 2f / (1f + exp(-2f * noise1))
        return -1.0f + 2.0f / (1.0f + BitConversion.intBitsToFloat( (int)(0x800000 * (Math.max(-126.0f, -2.885390043258667f * noise1) + 126.94269504f))));
    }

    // 3D

    /**
     * Fractal Brownian Motion noise in 3D; this starts fairly smooth, usually, and adds finer and finer detail with
     * each additional octave. This is often considered the primary or default type of continuous noise.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float fbm(float x, float y, float z, long seed) {
        float sum = wrapped.getNoiseWithSeed(x, y, z, seed);
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX3D(x, y, z);
                final float y2 = rotateY3D(x, y, z);
                final float z2 = rotateZ3D(x, y, z);
                x = x2; y = y2; z = z2;
            }
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;

            amp *= gain;
            sum += wrapped.getNoiseWithSeed(x, y, z, seed + i) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Billow noise in 3D; this has large flat areas of fairly high values, with wiggly
     * lines of low values running like folds throughout.
     * Much like {@link #ridged(float, float, float, long)} if it was inverted high-to-low.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float billow(float x, float y, float z, long seed) {
        float sum = Math.abs(wrapped.getNoiseWithSeed(x, y, z, seed)) * 2 - 1;
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX3D(x, y, z);
                final float y2 = rotateY3D(x, y, z);
                final float z2 = rotateZ3D(x, y, z);
                x = x2; y = y2; z = z2;
            }
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;

            amp *= gain;
            sum += (Math.abs(wrapped.getNoiseWithSeed(x, y, z, seed + i)) * 2 - 1) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Ridged noise in 3D (sometimes called Ridged Multi-Fractal); this has large flat areas of low values, with wiggly
     * lines of high values running like veins throughout.
     * Much like {@link #billow(float, float, float, long)} if it was inverted high-to-low.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float ridged(float x, float y, float z, long seed) {
        float sum = 1 - Math.abs(wrapped.getNoiseWithSeed(x, y, z, seed)) * 2;
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX3D(x, y, z);
                final float y2 = rotateY3D(x, y, z);
                final float z2 = rotateZ3D(x, y, z);
                x = x2; y = y2; z = z2;
            }
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;

            amp *= gain;
            sum += (1 - Math.abs(wrapped.getNoiseWithSeed(x, y, z, seed + i)) * 2) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Domain-warped noise in 3D; this is identical to {@link #fbm(float, float, float, long)} with
     * one octave, but with more it looks rounded and bubbly.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float warp(float x, float y, float z, long seed) {
        float latest = wrapped.getNoiseWithSeed(x, y, z, seed);
        float sum = latest;
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX3D(x, y, z);
                final float y2 = rotateY3D(x, y, z);
                final float z2 = rotateZ3D(x, y, z);
                x = x2; y = y2; z = z2;
            }
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;

            final int idx = (int) (latest * 8192) & TrigTools.TABLE_MASK;
            float a = TrigTools.SIN_TABLE[idx];
            float b = TrigTools.SIN_TABLE[idx + (8192 / 3) & TrigTools.TABLE_MASK];
            float c = TrigTools.SIN_TABLE[idx + (8192 * 2 / 3) & TrigTools.TABLE_MASK];

            amp *= gain;
            sum += (latest = wrapped.getNoiseWithSeed(x + a, y + b, z + c, seed + i)) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Exoplanet noise in 3D, meant to loosely imitate the battered surface of an alien world.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float exo(float x, float y, float z, long seed) {
        float power = 0.5f;

        float striation1 = wrapped.getNoiseWithSeed(x * 0.25f, y * 0.25f, z * 0.25f, seed + 1111);
        float distort1 = wrapped.getNoiseWithSeed(x * 0.3f, y * 0.3f, z * 0.3f, seed + 2222);
        float noise1 = wrapped.getNoiseWithSeed(x + striation1 - distort1, y + striation1 + distort1, z, seed) * power;
        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX3D(x, y, z);
                final float y2 = rotateY3D(x, y, z);
                final float z2 = rotateZ3D(x, y, z);
                x = x2; y = y2; z = z2;
            }
            float striation2 = wrapped.getNoiseWithSeed(x * 0.125f, y * 0.125f, z * 0.125f, seed + i + 3333);
            float distort2 = wrapped.getNoiseWithSeed(x * 0.15f, y * 0.15f, z * 0.15f, seed + i + 4444);
            float noise2 = wrapped.getNoiseWithSeed(x * 0.5f + striation2 - distort2, y * 0.5f + striation2 + distort2, z * 0.5f, seed + i) * 1.5f;
//            float roughness = wrapped.getNoiseWithSeed(x * 0.166f, y * 0.166f, z * 0.166f, seed + i + 5555) - 0.3f;
//            float bumpDistort = wrapped.getNoiseWithSeed(x * 5f, y * 5f, z * 5f, seed + i + 6666);
//            float bumpNoise = wrapped.getNoiseWithSeed((bumpDistort + x) * 2f, y * 2f, z * 2f, seed + i + 7777);
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;
            power *= gain;
            noise1 += (noise2 * noise2 * noise2) * power;
//            noise1 += (noise2 * noise2 * noise2 + roughness * bumpNoise) * power;
        }

        noise1 *= 3.3333333f * fractalBounding;
        // tanhRougher, from digital.
        // -1f + 2f / (1f + exp(-2f * noise1))
        return -1.0f + 2.0f / (1.0f + BitConversion.intBitsToFloat( (int)(0x800000 * (Math.max(-126.0f, -2.885390043258667f * noise1) + 126.94269504f))));
    }

    // 4D

    /**
     * Fractal Brownian Motion noise in 4D; this starts fairly smooth, usually, and adds finer and finer detail with
     * each additional octave. This is often considered the primary or default type of continuous noise.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param w fourth dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float fbm(float x, float y, float z, float w, long seed) {
        float sum = wrapped.getNoiseWithSeed(x, y, z, w, seed);
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX4D(x, y, z, w);
                final float y2 = rotateY4D(x, y, z, w);
                final float z2 = rotateZ4D(x, y, z, w);
                final float w2 = rotateW4D(x, y, z, w);
                x = x2; y = y2; z = z2; w = w2;
            }
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;
            w *= lacunarity;

            amp *= gain;
            sum += wrapped.getNoiseWithSeed(x, y, z, w, seed + i) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Billow noise in 4D; this has large flat areas of fairly high values, with wiggly
     * lines of low values running like folds throughout.
     * Much like {@link #ridged(float, float, float, float, long)} if it was inverted high-to-low.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param w fourth dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float billow(float x, float y, float z, float w, long seed) {
        float sum = Math.abs(wrapped.getNoiseWithSeed(x, y, z, w, seed)) * 2 - 1;
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX4D(x, y, z, w);
                final float y2 = rotateY4D(x, y, z, w);
                final float z2 = rotateZ4D(x, y, z, w);
                final float w2 = rotateW4D(x, y, z, w);
                x = x2; y = y2; z = z2; w = w2;
            }
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;
            w *= lacunarity;

            amp *= gain;
            sum += (Math.abs(wrapped.getNoiseWithSeed(x, y, z, w, seed + i)) * 2 - 1) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Ridged noise in 4D (sometimes called Ridged Multi-Fractal); this has large flat areas of low values, with wiggly
     * lines of high values running like veins throughout.
     * Much like {@link #billow(float, float, float, float, long)} if it was inverted high-to-low.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param w fourth dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float ridged(float x, float y, float z, float w, long seed) {
        float sum = 1 - Math.abs(wrapped.getNoiseWithSeed(x, y, z, w, seed)) * 2;
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX4D(x, y, z, w);
                final float y2 = rotateY4D(x, y, z, w);
                final float z2 = rotateZ4D(x, y, z, w);
                final float w2 = rotateW4D(x, y, z, w);
                x = x2; y = y2; z = z2; w = w2;
            }
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;
            w *= lacunarity;

            amp *= gain;
            sum += (1 - Math.abs(wrapped.getNoiseWithSeed(x, y, z, w, seed + i)) * 2) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Domain-warped noise in 4D; this is identical to {@link #fbm(float, float, float, float, long)} with
     * one octave, but with more it looks rounded and bubbly.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param w fourth dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float warp(float x, float y, float z, float w, long seed) {
        float latest = wrapped.getNoiseWithSeed(x, y, z, w, seed);
        float sum = latest;
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX4D(x, y, z, w);
                final float y2 = rotateY4D(x, y, z, w);
                final float z2 = rotateZ4D(x, y, z, w);
                final float w2 = rotateW4D(x, y, z, w);
                x = x2; y = y2; z = z2; w = w2;
            }
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;
            w *= lacunarity;

            final int idx = (int) (latest * 8192) & TrigTools.TABLE_MASK;
            float a = TrigTools.SIN_TABLE[idx];
            float b = TrigTools.SIN_TABLE[idx + (8192 / 4) & TrigTools.TABLE_MASK];
            float c = TrigTools.SIN_TABLE[idx + (8192 * 2 / 4) & TrigTools.TABLE_MASK];
            float d = TrigTools.SIN_TABLE[idx + (8192 * 3 / 4) & TrigTools.TABLE_MASK];

            amp *= gain;
            sum += (latest = wrapped.getNoiseWithSeed(x + a, y + b, z + c, w + d, seed + i)) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Exoplanet noise in 4D, meant to loosely imitate the battered surface of an alien world.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param w fourth dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float exo(float x, float y, float z, float w, long seed) {
        float power = 0.5f;

        float striation1 = wrapped.getNoiseWithSeed(x * 0.25f, y * 0.25f, z * 0.25f, w * 0.25f, seed + 1111);
        float distort1 = wrapped.getNoiseWithSeed(x * 0.3f, y * 0.3f, z * 0.3f, w * 0.3f, seed + 2222);
        float noise1 = wrapped.getNoiseWithSeed(x + striation1 - distort1, y + striation1 + distort1, z, w, seed) * power;
        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX4D(x, y, z, w);
                final float y2 = rotateY4D(x, y, z, w);
                final float z2 = rotateZ4D(x, y, z, w);
                final float w2 = rotateW4D(x, y, z, w);
                x = x2; y = y2; z = z2; w = w2;
            }
            float striation2 = wrapped.getNoiseWithSeed(x * 0.125f, y * 0.125f, z * 0.125f, w * 0.125f, seed + i + 3333);
            float distort2 = wrapped.getNoiseWithSeed(x * 0.15f, y * 0.15f, z * 0.15f, w * 0.15f, seed + i + 4444);
            float noise2 = wrapped.getNoiseWithSeed(x * 0.5f + striation2 - distort2, y * 0.5f + striation2 + distort2, z * 0.5f, w * 0.5f, seed + i) * 1.5f;
//            float roughness = wrapped.getNoiseWithSeed(x * 0.166f, y * 0.166f, z * 0.166f, w * 0.166f, seed + i + 5555) - 0.3f;
//            float bumpDistort = wrapped.getNoiseWithSeed(x * 5f, y * 5f, z * 5f, w * 5f, seed + i + 6666);
//            float bumpNoise = wrapped.getNoiseWithSeed((bumpDistort + x) * 2f, y * 2f, z * 2f, w * 2f, seed + i + 7777);
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;
            w *= lacunarity;
            power *= gain;
            noise1 += (noise2 * noise2 * noise2) * power;
//            noise1 += (noise2 * noise2 * noise2 + roughness * bumpNoise) * power;
        }

        noise1 *= 3.3333333f * fractalBounding;
        // tanhRougher, from digital.
        // -1f + 2f / (1f + exp(-2f * noise1))
        return -1.0f + 2.0f / (1.0f + BitConversion.intBitsToFloat( (int)(0x800000 * (Math.max(-126.0f, -2.885390043258667f * noise1) + 126.94269504f))));
    }

    // 5D

    /**
     * Fractal Brownian Motion noise in 5D; this starts fairly smooth, usually, and adds finer and finer detail with
     * each additional octave. This is often considered the primary or default type of continuous noise.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param w fourth dimension parameter; not adjusted by frequency
     * @param u fifth dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float fbm(float x, float y, float z, float w, float u, long seed) {
        float sum = wrapped.getNoiseWithSeed(x, y, z, w, u, seed);
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX5D(x, y, z, w, u);
                final float y2 = rotateY5D(x, y, z, w, u);
                final float z2 = rotateZ5D(x, y, z, w, u);
                final float w2 = rotateW5D(x, y, z, w, u);
                final float u2 = rotateU5D(x, y, z, w, u);
                x = x2; y = y2; z = z2; w = w2; u = u2;
            }
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;
            w *= lacunarity;
            u *= lacunarity;

            amp *= gain;
            sum += wrapped.getNoiseWithSeed(x, y, z, w, u, seed + i) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Billow noise in 5D; this has large flat areas of fairly high values, with wiggly
     * lines of low values running like folds throughout.
     * Much like {@link #ridged(float, float, float, float, float, long)} if it was inverted high-to-low.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param w fourth dimension parameter; not adjusted by frequency
     * @param u fifth dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float billow(float x, float y, float z, float w, float u, long seed) {
        float sum = Math.abs(wrapped.getNoiseWithSeed(x, y, z, w, u, seed)) * 2 - 1;
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX5D(x, y, z, w, u);
                final float y2 = rotateY5D(x, y, z, w, u);
                final float z2 = rotateZ5D(x, y, z, w, u);
                final float w2 = rotateW5D(x, y, z, w, u);
                final float u2 = rotateU5D(x, y, z, w, u);
                x = x2; y = y2; z = z2; w = w2; u = u2;
            }
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;
            w *= lacunarity;
            u *= lacunarity;

            amp *= gain;
            sum += (Math.abs(wrapped.getNoiseWithSeed(x, y, z, w, u, seed + i)) * 2 - 1) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Ridged noise in 5D (sometimes called Ridged Multi-Fractal); this has large flat areas of low values, with wiggly
     * lines of high values running like veins throughout.
     * Much like {@link #billow(float, float, float, float, float, long)} if it was inverted high-to-low.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param w fourth dimension parameter; not adjusted by frequency
     * @param u fifth dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float ridged(float x, float y, float z, float w, float u, long seed) {
        float sum = 1 - Math.abs(wrapped.getNoiseWithSeed(x, y, z, w, u, seed)) * 2;
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX5D(x, y, z, w, u);
                final float y2 = rotateY5D(x, y, z, w, u);
                final float z2 = rotateZ5D(x, y, z, w, u);
                final float w2 = rotateW5D(x, y, z, w, u);
                final float u2 = rotateU5D(x, y, z, w, u);
                x = x2; y = y2; z = z2; w = w2; u = u2;
            }
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;
            w *= lacunarity;
            u *= lacunarity;

            amp *= gain;
            sum += (1 - Math.abs(wrapped.getNoiseWithSeed(x, y, z, w, u, seed + i)) * 2) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Domain-warped noise in 5D; this is identical to {@link #fbm(float, float, float, float, float, long)} with
     * one octave, but with more it looks rounded and bubbly.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param w fourth dimension parameter; not adjusted by frequency
     * @param u fifth dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float warp(float x, float y, float z, float w, float u, long seed) {
        float latest = wrapped.getNoiseWithSeed(x, y, z, w, u, seed);
        float sum = latest;
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX5D(x, y, z, w, u);
                final float y2 = rotateY5D(x, y, z, w, u);
                final float z2 = rotateZ5D(x, y, z, w, u);
                final float w2 = rotateW5D(x, y, z, w, u);
                final float u2 = rotateU5D(x, y, z, w, u);
                x = x2; y = y2; z = z2; w = w2; u = u2;
            }
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;
            w *= lacunarity;
            u *= lacunarity;

            final int idx = (int) (latest * 8192) & TrigTools.TABLE_MASK;
            float a = TrigTools.SIN_TABLE[idx];
            float b = TrigTools.SIN_TABLE[idx + (8192 / 5) & TrigTools.TABLE_MASK];
            float c = TrigTools.SIN_TABLE[idx + (8192 * 2 / 5) & TrigTools.TABLE_MASK];
            float d = TrigTools.SIN_TABLE[idx + (8192 * 3 / 5) & TrigTools.TABLE_MASK];
            float e = TrigTools.SIN_TABLE[idx + (8192 * 4 / 5) & TrigTools.TABLE_MASK];

            amp *= gain;
            sum += (latest = wrapped.getNoiseWithSeed(x + a, y + b, z + c, w + d, u + e, seed + i)) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Exoplanet noise in 5D, meant to loosely imitate the battered surface of an alien world.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param w fourth dimension parameter; not adjusted by frequency
     * @param u fifth dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float exo(float x, float y, float z, float w, float u, long seed) {
        float power = 0.5f;

        float striation1 = wrapped.getNoiseWithSeed(x * 0.25f, y * 0.25f, z * 0.25f, w * 0.25f, u * 0.25f, seed + 1111);
        float distort1 = wrapped.getNoiseWithSeed(x * 0.3f, y * 0.3f, z * 0.3f, w * 0.3f, u * 0.3f, seed + 2222);
        float noise1 = wrapped.getNoiseWithSeed(x + striation1 - distort1, y + striation1 + distort1, z, w, u, seed) * power;
        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX5D(x, y, z, w, u);
                final float y2 = rotateY5D(x, y, z, w, u);
                final float z2 = rotateZ5D(x, y, z, w, u);
                final float w2 = rotateW5D(x, y, z, w, u);
                final float u2 = rotateU5D(x, y, z, w, u);
                x = x2; y = y2; z = z2; w = w2; u = u2;
            }
            float striation2 = wrapped.getNoiseWithSeed(x * 0.125f, y * 0.125f, z * 0.125f, w * 0.125f, u * 0.125f, seed + i + 3333);
            float distort2 = wrapped.getNoiseWithSeed(x * 0.15f, y * 0.15f, z * 0.15f, w * 0.15f, u * 0.15f, seed + i + 4444);
            float noise2 = wrapped.getNoiseWithSeed(x * 0.5f + striation2 - distort2, y * 0.5f + striation2 + distort2, z * 0.5f, w * 0.5f, u * 0.5f, seed + i) * 1.5f;
//            float roughness = wrapped.getNoiseWithSeed(x * 0.166f, y * 0.166f, z * 0.166f, w * 0.166f, u * 0.166f, seed + i + 5555) - 0.3f;
//            float bumpDistort = wrapped.getNoiseWithSeed(x * 5f, y * 5f, z * 5f, w * 5f, u * 5f, seed + i + 6666);
//            float bumpNoise = wrapped.getNoiseWithSeed((bumpDistort + x) * 2f, y * 2f, z * 2f, w * 2f, u * 2f, seed + i + 7777);
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;
            w *= lacunarity;
            u *= lacunarity;
            power *= gain;
            noise1 += (noise2 * noise2 * noise2) * power;
//            noise1 += (noise2 * noise2 * noise2 + roughness * bumpNoise) * power;
        }

        noise1 *= 3.3333333f * fractalBounding;
        // tanhRougher, from digital.
        // -1f + 2f / (1f + exp(-2f * noise1))
        return -1.0f + 2.0f / (1.0f + BitConversion.intBitsToFloat( (int)(0x800000 * (Math.max(-126.0f, -2.885390043258667f * noise1) + 126.94269504f))));
    }

    // 6D

    /**
     * Fractal Brownian Motion noise in 6D; this starts fairly smooth, usually, and adds finer and finer detail with
     * each additional octave. This is often considered the primary or default type of continuous noise.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param w fourth dimension parameter; not adjusted by frequency
     * @param u fifth dimension parameter; not adjusted by frequency
     * @param v sixth dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float fbm(float x, float y, float z, float w, float u, float v, long seed) {
        float sum = wrapped.getNoiseWithSeed(x, y, z, w, u, v, seed);
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX6D(x, y, z, w, u, v);
                final float y2 = rotateY6D(x, y, z, w, u, v);
                final float z2 = rotateZ6D(x, y, z, w, u, v);
                final float w2 = rotateW6D(x, y, z, w, u, v);
                final float u2 = rotateU6D(x, y, z, w, u, v);
                final float v2 = rotateV6D(x, y, z, w, u, v);
                x = x2; y = y2; z = z2; w = w2; u = u2; v = v2;
            }
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;
            w *= lacunarity;
            u *= lacunarity;
            v *= lacunarity;

            amp *= gain;
            sum += wrapped.getNoiseWithSeed(x, y, z, w, u, v, seed + i) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Billow noise in 6D; this has large flat areas of fairly high values, with wiggly
     * lines of low values running like folds throughout.
     * Much like {@link #ridged(float, float, float, float, float, float, long)} if it was inverted high-to-low.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param w fourth dimension parameter; not adjusted by frequency
     * @param u fifth dimension parameter; not adjusted by frequency
     * @param v sixth dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float billow(float x, float y, float z, float w, float u, float v, long seed) {
        float sum = Math.abs(wrapped.getNoiseWithSeed(x, y, z, w, u, v, seed)) * 2 - 1;
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX6D(x, y, z, w, u, v);
                final float y2 = rotateY6D(x, y, z, w, u, v);
                final float z2 = rotateZ6D(x, y, z, w, u, v);
                final float w2 = rotateW6D(x, y, z, w, u, v);
                final float u2 = rotateU6D(x, y, z, w, u, v);
                final float v2 = rotateV6D(x, y, z, w, u, v);
                x = x2; y = y2; z = z2; w = w2; u = u2; v = v2;
            }
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;
            w *= lacunarity;
            u *= lacunarity;
            v *= lacunarity;

            amp *= gain;
            sum += (Math.abs(wrapped.getNoiseWithSeed(x, y, z, w, u, v, seed + i)) * 2 - 1) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Ridged noise in 6D (sometimes called Ridged Multi-Fractal); this has large flat areas of low values, with wiggly
     * lines of high values running like veins throughout.
     * Much like {@link #billow(float, float, float, float, float, float, long)} if it was inverted high-to-low.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param w fourth dimension parameter; not adjusted by frequency
     * @param u fifth dimension parameter; not adjusted by frequency
     * @param v sixth dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float ridged(float x, float y, float z, float w, float u, float v, long seed) {
        float sum = 1 - Math.abs(wrapped.getNoiseWithSeed(x, y, z, w, u, v, seed)) * 2;
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX6D(x, y, z, w, u, v);
                final float y2 = rotateY6D(x, y, z, w, u, v);
                final float z2 = rotateZ6D(x, y, z, w, u, v);
                final float w2 = rotateW6D(x, y, z, w, u, v);
                final float u2 = rotateU6D(x, y, z, w, u, v);
                final float v2 = rotateV6D(x, y, z, w, u, v);
                x = x2; y = y2; z = z2; w = w2; u = u2; v = v2;
            }
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;
            w *= lacunarity;
            u *= lacunarity;
            v *= lacunarity;

            amp *= gain;
            sum += (1 - Math.abs(wrapped.getNoiseWithSeed(x, y, z, w, u, v, seed + i)) * 2) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Domain-warped noise in 6D; this is identical to {@link #fbm(float, float, float, float, float, float, long)} with
     * one octave, but with more it looks rounded and bubbly.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param w fourth dimension parameter; not adjusted by frequency
     * @param u fifth dimension parameter; not adjusted by frequency
     * @param v sixth dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float warp(float x, float y, float z, float w, float u, float v, long seed) {
        float latest = wrapped.getNoiseWithSeed(x, y, z, w, u, v, seed);
        float sum = latest;
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX6D(x, y, z, w, u, v);
                final float y2 = rotateY6D(x, y, z, w, u, v);
                final float z2 = rotateZ6D(x, y, z, w, u, v);
                final float w2 = rotateW6D(x, y, z, w, u, v);
                final float u2 = rotateU6D(x, y, z, w, u, v);
                final float v2 = rotateV6D(x, y, z, w, u, v);
                x = x2; y = y2; z = z2; w = w2; u = u2; v = v2;
            }
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;
            w *= lacunarity;
            u *= lacunarity;
            v *= lacunarity;

            final int idx = (int) (latest * 8192) & TrigTools.TABLE_MASK;
            float a = TrigTools.SIN_TABLE[idx];
            float b = TrigTools.SIN_TABLE[idx + (8192 / 6) & TrigTools.TABLE_MASK];
            float c = TrigTools.SIN_TABLE[idx + (8192 * 2 / 6) & TrigTools.TABLE_MASK];
            float d = TrigTools.SIN_TABLE[idx + (8192 * 3 / 6) & TrigTools.TABLE_MASK];
            float e = TrigTools.SIN_TABLE[idx + (8192 * 4 / 6) & TrigTools.TABLE_MASK];
            float f = TrigTools.SIN_TABLE[idx + (8192 * 5 / 6) & TrigTools.TABLE_MASK];

            amp *= gain;
            sum += (latest = wrapped.getNoiseWithSeed(x + a, y + b, z + c, w + d, u + e, v + f, seed + i)) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Exoplanet noise in 6D, meant to loosely imitate the battered surface of an alien world.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param w fourth dimension parameter; not adjusted by frequency
     * @param u fifth dimension parameter; not adjusted by frequency
     * @param v sixth dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float exo(float x, float y, float z, float w, float u, float v, long seed) {
        float power = 0.5f;

        float striation1 = wrapped.getNoiseWithSeed(x * 0.25f, y * 0.25f, z * 0.25f, w * 0.25f, u * 0.25f, v * 0.25f, seed + 1111);
        float distort1 = wrapped.getNoiseWithSeed(x * 0.3f, y * 0.3f, z * 0.3f, w * 0.3f, u * 0.3f, v * 0.3f, seed + 2222);
        float noise1 = wrapped.getNoiseWithSeed(x + striation1 - distort1, y + striation1 + distort1, z, w, u, v, seed) * power;
        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX6D(x, y, z, w, u, v);
                final float y2 = rotateY6D(x, y, z, w, u, v);
                final float z2 = rotateZ6D(x, y, z, w, u, v);
                final float w2 = rotateW6D(x, y, z, w, u, v);
                final float u2 = rotateU6D(x, y, z, w, u, v);
                final float v2 = rotateV6D(x, y, z, w, u, v);
                x = x2; y = y2; z = z2; w = w2; u = u2; v = v2;
            }
            float striation2 = wrapped.getNoiseWithSeed(x * 0.125f, y * 0.125f, z * 0.125f, w * 0.125f, u * 0.125f, v * 0.125f, seed + i + 3333);
            float distort2 = wrapped.getNoiseWithSeed(x * 0.15f, y * 0.15f, z * 0.15f, w * 0.15f, u * 0.15f, v * 0.15f, seed + i + 4444);
            float noise2 = wrapped.getNoiseWithSeed(x * 0.5f + striation2 - distort2, y * 0.5f + striation2 + distort2, z * 0.5f, w * 0.5f, u * 0.5f, v * 0.5f, seed + i) * 1.5f;
//            float roughness = wrapped.getNoiseWithSeed(x * 0.166f, y * 0.166f, z * 0.166f, w * 0.166f, u * 0.166f, v * 0.166f, seed + i + 5555) - 0.3f;
//            float bumpDistort = wrapped.getNoiseWithSeed(x * 5f, y * 5f, z * 5f, w * 5f, u * 5f, v * 5f, seed + i + 6666);
//            float bumpNoise = wrapped.getNoiseWithSeed((bumpDistort + x) * 2f, y * 2f, z * 2f, w * 2f, u * 2f, v * 2f, seed + i + 7777);
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;
            w *= lacunarity;
            u *= lacunarity;
            v *= lacunarity;
            power *= gain;
            noise1 += (noise2 * noise2 * noise2) * power;
//            noise1 += (noise2 * noise2 * noise2 + roughness * bumpNoise) * power;
        }

        noise1 *= 3.3333333f * fractalBounding;
        // tanhRougher, from digital.
        // -1f + 2f / (1f + exp(-2f * noise1))
        return -1.0f + 2.0f / (1.0f + BitConversion.intBitsToFloat( (int)(0x800000 * (Math.max(-126.0f, -2.885390043258667f * noise1) + 126.94269504f))));
    }

    // 7D

    /**
     * Fractal Brownian Motion noise in 7D; this starts fairly smooth, usually, and adds finer and finer detail with
     * each additional octave. This is often considered the primary or default type of continuous noise.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param w fourth dimension parameter; not adjusted by frequency
     * @param u fifth dimension parameter; not adjusted by frequency
     * @param v sixth dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float fbm(float x, float y, float z, float w, float u, float v, float m, long seed) {
        float sum = wrapped.getNoiseWithSeed(x, y, z, w, u, v, m, seed);
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX7D(x, y, z, w, u, v, m);
                final float y2 = rotateY7D(x, y, z, w, u, v, m);
                final float z2 = rotateZ7D(x, y, z, w, u, v, m);
                final float w2 = rotateW7D(x, y, z, w, u, v, m);
                final float u2 = rotateU7D(x, y, z, w, u, v, m);
                final float v2 = rotateV7D(x, y, z, w, u, v, m);
                final float m2 = rotateM7D(x, y, z, w, u, v, m);
                x = x2; y = y2; z = z2; w = w2; u = u2; v = v2; m = m2;
            }
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;
            w *= lacunarity;
            u *= lacunarity;
            v *= lacunarity;
            m *= lacunarity;

            amp *= gain;
            sum += wrapped.getNoiseWithSeed(x, y, z, w, u, v, m, seed + i) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Billow noise in 7D; this has large flat areas of fairly high values, with wiggly
     * lines of low values running like folds throughout.
     * Much like {@link #ridged(float, float, float, float, float, float, long)} if it was inverted high-to-low.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param w fourth dimension parameter; not adjusted by frequency
     * @param u fifth dimension parameter; not adjusted by frequency
     * @param v sixth dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float billow(float x, float y, float z, float w, float u, float v, float m, long seed) {
        float sum = Math.abs(wrapped.getNoiseWithSeed(x, y, z, w, u, v, m, seed)) * 2 - 1;
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX7D(x, y, z, w, u, v, m);
                final float y2 = rotateY7D(x, y, z, w, u, v, m);
                final float z2 = rotateZ7D(x, y, z, w, u, v, m);
                final float w2 = rotateW7D(x, y, z, w, u, v, m);
                final float u2 = rotateU7D(x, y, z, w, u, v, m);
                final float v2 = rotateV7D(x, y, z, w, u, v, m);
                final float m2 = rotateM7D(x, y, z, w, u, v, m);
                x = x2; y = y2; z = z2; w = w2; u = u2; v = v2; m = m2;
            }
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;
            w *= lacunarity;
            u *= lacunarity;
            v *= lacunarity;
            m *= lacunarity;

            amp *= gain;
            sum += (Math.abs(wrapped.getNoiseWithSeed(x, y, z, w, u, v, m, seed + i)) * 2 - 1) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Ridged noise in 7D (sometimes called Ridged Multi-Fractal); this has large flat areas of low values, with wiggly
     * lines of high values running like veins throughout.
     * Much like {@link #billow(float, float, float, float, float, float, long)} if it was inverted high-to-low.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param w fourth dimension parameter; not adjusted by frequency
     * @param u fifth dimension parameter; not adjusted by frequency
     * @param v sixth dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float ridged(float x, float y, float z, float w, float u, float v, float m, long seed) {
        float sum = 1 - Math.abs(wrapped.getNoiseWithSeed(x, y, z, w, u, v, m, seed)) * 2;
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX7D(x, y, z, w, u, v, m);
                final float y2 = rotateY7D(x, y, z, w, u, v, m);
                final float z2 = rotateZ7D(x, y, z, w, u, v, m);
                final float w2 = rotateW7D(x, y, z, w, u, v, m);
                final float u2 = rotateU7D(x, y, z, w, u, v, m);
                final float v2 = rotateV7D(x, y, z, w, u, v, m);
                final float m2 = rotateM7D(x, y, z, w, u, v, m);
                x = x2; y = y2; z = z2; w = w2; u = u2; v = v2; m = m2;
            }
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;
            w *= lacunarity;
            u *= lacunarity;
            v *= lacunarity;
            m *= lacunarity;

            amp *= gain;
            sum += (1 - Math.abs(wrapped.getNoiseWithSeed(x, y, z, w, u, v, m, seed + i)) * 2) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Domain-warped noise in 7D; this is identical to {@link #fbm(float, float, float, float, float, float, long)} with
     * one octave, but with more it looks rounded and bubbly.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param w fourth dimension parameter; not adjusted by frequency
     * @param u fifth dimension parameter; not adjusted by frequency
     * @param v sixth dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float warp(float x, float y, float z, float w, float u, float v, float m, long seed) {
        float latest = wrapped.getNoiseWithSeed(x, y, z, w, u, v, m, seed);
        float sum = latest;
        float amp = 1;

        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX7D(x, y, z, w, u, v, m);
                final float y2 = rotateY7D(x, y, z, w, u, v, m);
                final float z2 = rotateZ7D(x, y, z, w, u, v, m);
                final float w2 = rotateW7D(x, y, z, w, u, v, m);
                final float u2 = rotateU7D(x, y, z, w, u, v, m);
                final float v2 = rotateV7D(x, y, z, w, u, v, m);
                final float m2 = rotateM7D(x, y, z, w, u, v, m);
                x = x2; y = y2; z = z2; w = w2; u = u2; v = v2; m = m2;
            }
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;
            w *= lacunarity;
            u *= lacunarity;
            v *= lacunarity;
            m *= lacunarity;

            final int idx = (int) (latest * 8192) & TrigTools.TABLE_MASK;
            float a = TrigTools.SIN_TABLE[idx];
            float b = TrigTools.SIN_TABLE[idx + (8192 / 7) & TrigTools.TABLE_MASK];
            float c = TrigTools.SIN_TABLE[idx + (8192 * 2 / 7) & TrigTools.TABLE_MASK];
            float d = TrigTools.SIN_TABLE[idx + (8192 * 3 / 7) & TrigTools.TABLE_MASK];
            float e = TrigTools.SIN_TABLE[idx + (8192 * 4 / 7) & TrigTools.TABLE_MASK];
            float f = TrigTools.SIN_TABLE[idx + (8192 * 5 / 7) & TrigTools.TABLE_MASK];
            float g = TrigTools.SIN_TABLE[idx + (8192 * 6 / 7) & TrigTools.TABLE_MASK];

            amp *= gain;
            sum += (latest = wrapped.getNoiseWithSeed(x + a, y + b, z + c, w + d, u + e, v + f, m + g, seed + i)) * amp;
        }

        return sum * fractalBounding;
    }

    /**
     * Exoplanet noise in 7D, meant to loosely imitate the battered surface of an alien world.
     * Does not adjust coordinate parameters by {@link #frequency}; you can do this yourself.
     * @param x first dimension parameter; not adjusted by frequency
     * @param y second dimension parameter; not adjusted by frequency
     * @param z third dimension parameter; not adjusted by frequency
     * @param w fourth dimension parameter; not adjusted by frequency
     * @param u fifth dimension parameter; not adjusted by frequency
     * @param v sixth dimension parameter; not adjusted by frequency
     * @param seed any long; should be the same for noise that should be continuous
     * @return a noise result between -1f and 1f
     */
    public float exo(float x, float y, float z, float w, float u, float v, float m, long seed) {
        float power = 0.5f;

        float striation1 = wrapped.getNoiseWithSeed(x * 0.25f, y * 0.25f, z * 0.25f, w * 0.25f, u * 0.25f, v * 0.25f, m * 0.25f, seed + 1111);
        float distort1 = wrapped.getNoiseWithSeed(x * 0.3f, y * 0.3f, z * 0.3f, w * 0.3f, u * 0.3f, v * 0.3f, m * 0.3f, seed + 2222);
        float noise1 = wrapped.getNoiseWithSeed(x + striation1 - distort1, y + striation1 + distort1, z, w, u, v, m, seed) * power;
        for (int i = 1; i < octaves; i++) {
            if(fractalSpiral){
                final float x2 = rotateX7D(x, y, z, w, u, v, m);
                final float y2 = rotateY7D(x, y, z, w, u, v, m);
                final float z2 = rotateZ7D(x, y, z, w, u, v, m);
                final float w2 = rotateW7D(x, y, z, w, u, v, m);
                final float u2 = rotateU7D(x, y, z, w, u, v, m);
                final float v2 = rotateV7D(x, y, z, w, u, v, m);
                final float m2 = rotateM7D(x, y, z, w, u, v, m);
                x = x2; y = y2; z = z2; w = w2; u = u2; v = v2; m = m2;
            }
            float striation2 = wrapped.getNoiseWithSeed(x * 0.125f, y * 0.125f, z * 0.125f, w * 0.125f, u * 0.125f, v * 0.125f, m * 0.125f, seed + i + 3333);
            float distort2 = wrapped.getNoiseWithSeed(x * 0.15f, y * 0.15f, z * 0.15f, w * 0.15f, u * 0.15f, v * 0.15f, m * 0.15f, seed + i + 4444);
            float noise2 = wrapped.getNoiseWithSeed(x * 0.5f + striation2 - distort2, y * 0.5f + striation2 + distort2, z * 0.5f, w * 0.5f, u * 0.5f, v * 0.5f, m * 0.5f, seed + i) * 1.5f;
//            float roughness = wrapped.getNoiseWithSeed(x * 0.166f, y * 0.166f, z * 0.166f, w * 0.166f, u * 0.166f, v * 0.166f, seed + i + 5555) - 0.3f;
//            float bumpDistort = wrapped.getNoiseWithSeed(x * 5f, y * 5f, z * 5f, w * 5f, u * 5f, v * 5f, seed + i + 6666);
//            float bumpNoise = wrapped.getNoiseWithSeed((bumpDistort + x) * 2f, y * 2f, z * 2f, w * 2f, u * 2f, v * 2f, seed + i + 7777);
            x *= lacunarity;
            y *= lacunarity;
            z *= lacunarity;
            w *= lacunarity;
            u *= lacunarity;
            v *= lacunarity;
            m *= lacunarity;
            power *= gain;
            noise1 += (noise2 * noise2 * noise2) * power;
//            noise1 += (noise2 * noise2 * noise2 + roughness * bumpNoise) * power;
        }

        noise1 *= 3.3333333f * fractalBounding;
        // tanhRougher, from digital.
        // -1f + 2f / (1f + exp(-2f * noise1))
        return -1.0f + 2.0f / (1.0f + BitConversion.intBitsToFloat( (int)(0x800000 * (Math.max(-126.0f, -2.885390043258667f * noise1) + 126.94269504f))));
    }

    @Override
    public long getSeed() {
        return wrapped.getSeed();
    }

    @Override
    public void setSeed(long seed) {
        wrapped.setSeed(seed);
    }

    @GwtIncompatible
    @Override
    public List<Class<?>> getSerializersNeeded() {
        return Collections.singletonList(wrapped.getClass());
    }
}
