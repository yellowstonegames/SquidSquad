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

import static com.github.tommyettinger.digital.MathTools.fastFloor;

/**
 * Makes 2D through 5D value noise that interpolates very smoothly compared to other kinds of value noise.
 * It also preserves the behavior of an {@link IPointHash}, including intentional (or unintentional) artifacts that the
 * point hash produces. This is very useful with intentionally-flawed point hashes from {@link FlawedPointHash}, such as
 * {@link FlawedPointHash.FlowerHash}, but it also looks pretty good with any point hash.
 * <br>
 * This allows configuring its "sharpness" with {@link #setSharpness(float)}; this defaults to 1.0f and can go lower to
 * get more smooth/blurry noise or higher to get crisp lines between details.
 * <br>
 * This is called {@link Noise#CUBIC} in the older Noise class; in both, it uses
 * <a href="https://en.wikipedia.org/wiki/Cubic_Hermite_spline">Cubic Hermite Splines</a> to interpolate between point
 * hashes on a lattice. Importantly, where many other noise algorithms here sample {@code pow(2, dimension)} points to
 * get each position's value, this samples {@code pow(4, dimension)}. This makes it smoother, but also much slower in
 * higher dimensions than something like {@link BasicHashNoise} or {@link ValueNoise}.
 */
public class CubicNoise implements INoise {
    public static final CubicNoise instance = new CubicNoise();
    public int seed;
    public float sharpness = 1f;
    public IPointHash pointHash;
    public CubicNoise() {
        this(0xBEEFCAFE);
    }

    public CubicNoise(final int seed) {
        this(seed, new IntPointHash(seed));
    }
    public CubicNoise(final int seed, IPointHash hash) {
        this.seed = seed;
        pointHash = hash == null ? new IntPointHash(seed) : hash;
    }
    public CubicNoise(final int seed, IPointHash hash, float sharpness) {
        this.seed = seed;
        pointHash = hash == null ? new IntPointHash(seed) : hash;
        setSharpness(sharpness);
    }

    /**
     * Gets the minimum dimension supported by this generator, which is 1.
     *
     * @return the minimum supported dimension, 1
     */
    @Override
    public int getMinDimension() {
        return 1;
    }

    /**
     * Gets the maximum dimension supported by this generator, which is 5.
     *
     * @return the maximum supported dimension, 5
     */
    @Override
    public int getMaxDimension() {
        return 5;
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
     * Sets the seed to the given long, if long seeds are supported, or {@code (int)seed} if only int seeds are
     * supported. If {@link #hasEfficientSetSeed()} returns true, this must be implemented and must set the seed given a long
     * input. If this generator cannot be seeded, this is permitted to either do nothing or throw an
     * {@link UnsupportedOperationException}. If this operation allocates or is time-intensive, then that performance
     * cost will be passed along to {@link #getNoiseWithSeed}, since that calls this twice unless overridden. In the
     * case where seeding is expensive to perform, setSeed() can still be implemented while {@link #hasEfficientSetSeed()}
     * returns false. This makes the {@link #getNoiseWithSeed} methods avoid reseeding, and instead move their inputs
     * around in space.
     *
     * @param seed a long or int seed, with no restrictions unless otherwise documented
     */
    @Override
    public void setSeed(long seed) {
        this.seed = (int)seed;
    }

    /**
     * Gets the current seed of the generator, as a long.
     *
     * @return the current seed, as a long
     */
    @Override
    public long getSeed() {
        return seed;
    }

    public float getSharpness() {
        return sharpness;
    }

    /**
     * Sets the sharpness, which can only go as low as 0.0001f but can be arbitrarily high. It should be finite.
     * The default is 1.0f if this hasn't been set.
     *
     * @param sharpness a float (at least 0.0001f) that affects how sharp details will be
     */
    public void setSharpness(float sharpness) {
        this.sharpness = Math.max(0.0001f, sharpness);
    }

    public IPointHash getPointHash() {
        return pointHash;
    }

    /**
     * Sets the IPointHash this uses for its many points. This defaults to an {@link IntPointHash} if not set.
     *
     * @param pointHash if null, will be ignored; otherwise, used directly (without copying)
     */
    public void setPointHash(IPointHash pointHash) {
        if(pointHash != null)
            this.pointHash = pointHash;
    }

    /**
     * Returns the constant String {@code "CbcN"} that identifies this in serialized Strings.
     *
     * @return a short String constant that identifies this INoise type, {@code "CbcN"}
     */
    @Override
    public String getTag() {
        return "CbcN";
    }

    /**
     * Writes the seed and serialization info for the point hash this uses to a String.
     *
     * @return a String that can be read by {@link #stringDeserialize(String)}
     */
    @Override
    public String stringSerialize() {
        return "`" + seed + "~" + sharpness + "~" + IPointHash.Serializer.serialize(pointHash) + "`";
    }

    /**
     * Reads in a seed and serialization info for the point hash this uses, and sets this CubicNoise to use them.
     *
     * @param data a serialized String, typically produced by {@link #stringSerialize()}
     * @return this CubicNoise, after modifications
     */
    @Override
    public CubicNoise stringDeserialize(String data) {
        int tilde = data.indexOf('~');
        setSeed(Base.BASE10.readInt(data, 1, tilde));
        sharpness = Base.BASE10.readFloat(data, tilde + 1, tilde = data.indexOf('~', tilde + 1));
        pointHash = IPointHash.Serializer.deserialize(data.substring(tilde + 1, data.length() - 1));
        return this;
    }

    /**
     * Reads in the serialized {@code data}, which is usually produced by {@link #stringSerialize()}, and creates a new
     * CubicNoise using the described settings.
     * @param data typically created by {@link #stringSerialize()}
     * @return a new CubicNoise loaded from {@code data}
     */
    public static CubicNoise recreateFromString(String data) {
        return new CubicNoise().stringDeserialize(data);
    }

    /**
     * Creates a copy of this CubicNoise, which also deep-copies the {@link #pointHash}.
     *
     * @return a copy of this CubicNoise
     */
    @Override
    public CubicNoise copy() {
        return new CubicNoise(this.seed, pointHash.copy(), sharpness);
    }

    @Override
    public float getNoise(final float x, final float y) {
        return getNoiseWithSeed(x, y, seed);
    }

    @Override
    public float getNoiseWithSeed(float x, float y, final long s) {
        int seed = (int)s;

        int x1 = fastFloor(x);
        int y1 = fastFloor(y);

        int x0 = x1 - 1;
        int y0 = y1 - 1;
        int x2 = x1 + 1;
        int y2 = y1 + 1;
        int x3 = x1 + 2;
        int y3 = y1 + 2;

        float xs = x - (float) x1;
        float ys = y - (float) y1;

        float e =
            (sharpness *
                cubicLerp(
                    cubicLerp(phCoord2D(seed, x0, y0), phCoord2D(seed, x1, y0), phCoord2D(seed, x2, y0), phCoord2D(seed, x3, y0),
                        xs),
                    cubicLerp(phCoord2D(seed, x0, y1), phCoord2D(seed, x1, y1), phCoord2D(seed, x2, y1), phCoord2D(seed, x3, y1),
                        xs),
                    cubicLerp(phCoord2D(seed, x0, y2), phCoord2D(seed, x1, y2), phCoord2D(seed, x2, y2), phCoord2D(seed, x3, y2),
                        xs),
                    cubicLerp(phCoord2D(seed, x0, y3), phCoord2D(seed, x1, y3), phCoord2D(seed, x2, y3), phCoord2D(seed, x3, y3),
                        xs),
                    ys)
            );
        return e / (1f + Math.abs(e));
    }

    @Override
    public float getNoise(final float x, final float y, final float z) {
        return getNoiseWithSeed(x, y, z, seed);
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, final long s) {
        int seed = (int)s;

        int x1 = fastFloor(x);
        int y1 = fastFloor(y);
        int z1 = fastFloor(z);

        int x0 = x1 - 1;
        int y0 = y1 - 1;
        int z0 = z1 - 1;
        int x2 = x1 + 1;
        int y2 = y1 + 1;
        int z2 = z1 + 1;
        int x3 = x1 + 2;
        int y3 = y1 + 2;
        int z3 = z1 + 2;

        float xs = x - (float) x1;
        float ys = y - (float) y1;
        float zs = z - (float) z1;

        float e =
            (sharpness *
                cubicLerp(
                    cubicLerp(
                        cubicLerp(phCoord3D(seed, x0, y0, z0), phCoord3D(seed, x1, y0, z0), phCoord3D(seed, x2, y0, z0), phCoord3D(seed, x3, y0, z0), xs),
                        cubicLerp(phCoord3D(seed, x0, y1, z0), phCoord3D(seed, x1, y1, z0), phCoord3D(seed, x2, y1, z0), phCoord3D(seed, x3, y1, z0), xs),
                        cubicLerp(phCoord3D(seed, x0, y2, z0), phCoord3D(seed, x1, y2, z0), phCoord3D(seed, x2, y2, z0), phCoord3D(seed, x3, y2, z0), xs),
                        cubicLerp(phCoord3D(seed, x0, y3, z0), phCoord3D(seed, x1, y3, z0), phCoord3D(seed, x2, y3, z0), phCoord3D(seed, x3, y3, z0), xs),
                        ys),
                    cubicLerp(
                        cubicLerp(phCoord3D(seed, x0, y0, z1), phCoord3D(seed, x1, y0, z1), phCoord3D(seed, x2, y0, z1), phCoord3D(seed, x3, y0, z1), xs),
                        cubicLerp(phCoord3D(seed, x0, y1, z1), phCoord3D(seed, x1, y1, z1), phCoord3D(seed, x2, y1, z1), phCoord3D(seed, x3, y1, z1), xs),
                        cubicLerp(phCoord3D(seed, x0, y2, z1), phCoord3D(seed, x1, y2, z1), phCoord3D(seed, x2, y2, z1), phCoord3D(seed, x3, y2, z1), xs),
                        cubicLerp(phCoord3D(seed, x0, y3, z1), phCoord3D(seed, x1, y3, z1), phCoord3D(seed, x2, y3, z1), phCoord3D(seed, x3, y3, z1), xs),
                        ys),
                    cubicLerp(
                        cubicLerp(phCoord3D(seed, x0, y0, z2), phCoord3D(seed, x1, y0, z2), phCoord3D(seed, x2, y0, z2), phCoord3D(seed, x3, y0, z2), xs),
                        cubicLerp(phCoord3D(seed, x0, y1, z2), phCoord3D(seed, x1, y1, z2), phCoord3D(seed, x2, y1, z2), phCoord3D(seed, x3, y1, z2), xs),
                        cubicLerp(phCoord3D(seed, x0, y2, z2), phCoord3D(seed, x1, y2, z2), phCoord3D(seed, x2, y2, z2), phCoord3D(seed, x3, y2, z2), xs),
                        cubicLerp(phCoord3D(seed, x0, y3, z2), phCoord3D(seed, x1, y3, z2), phCoord3D(seed, x2, y3, z2), phCoord3D(seed, x3, y3, z2), xs),
                        ys),
                    cubicLerp(
                        cubicLerp(phCoord3D(seed, x0, y0, z3), phCoord3D(seed, x1, y0, z3), phCoord3D(seed, x2, y0, z3), phCoord3D(seed, x3, y0, z3), xs),
                        cubicLerp(phCoord3D(seed, x0, y1, z3), phCoord3D(seed, x1, y1, z3), phCoord3D(seed, x2, y1, z3), phCoord3D(seed, x3, y1, z3), xs),
                        cubicLerp(phCoord3D(seed, x0, y2, z3), phCoord3D(seed, x1, y2, z3), phCoord3D(seed, x2, y2, z3), phCoord3D(seed, x3, y2, z3), xs),
                        cubicLerp(phCoord3D(seed, x0, y3, z3), phCoord3D(seed, x1, y3, z3), phCoord3D(seed, x2, y3, z3), phCoord3D(seed, x3, y3, z3), xs),
                        ys),
                    zs)
            );
        return e / (1f + Math.abs(e));
    }

    @Override
    public float getNoise(final float x, final float y, final float z, final float w) {
        return getNoiseWithSeed(x, y, z, w, seed);
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, final long s) {
        int seed = (int)s;

        int x1 = fastFloor(x);
        int y1 = fastFloor(y);
        int z1 = fastFloor(z);
        int w1 = fastFloor(w);

        int x0 = x1 - 1;
        int y0 = y1 - 1;
        int z0 = z1 - 1;
        int w0 = w1 - 1;
        int x2 = x1 + 1;
        int y2 = y1 + 1;
        int z2 = z1 + 1;
        int w2 = w1 + 1;
        int x3 = x1 + 2;
        int y3 = y1 + 2;
        int z3 = z1 + 2;
        int w3 = w1 + 2;

        float xs = x - (float) x1;
        float ys = y - (float) y1;
        float zs = z - (float) z1;
        float ws = w - (float) w1;

        float e =
            (sharpness *
                cubicLerp(
                    cubicLerp(
                        cubicLerp(
                            cubicLerp(phCoord4D(seed, x0, y0, z0, w0), phCoord4D(seed, x1, y0, z0, w0), phCoord4D(seed, x2, y0, z0, w0), phCoord4D(seed, x3, y0, z0, w0), xs),
                            cubicLerp(phCoord4D(seed, x0, y1, z0, w0), phCoord4D(seed, x1, y1, z0, w0), phCoord4D(seed, x2, y1, z0, w0), phCoord4D(seed, x3, y1, z0, w0), xs),
                            cubicLerp(phCoord4D(seed, x0, y2, z0, w0), phCoord4D(seed, x1, y2, z0, w0), phCoord4D(seed, x2, y2, z0, w0), phCoord4D(seed, x3, y2, z0, w0), xs),
                            cubicLerp(phCoord4D(seed, x0, y3, z0, w0), phCoord4D(seed, x1, y3, z0, w0), phCoord4D(seed, x2, y3, z0, w0), phCoord4D(seed, x3, y3, z0, w0), xs),
                            ys),
                        cubicLerp(
                            cubicLerp(phCoord4D(seed, x0, y0, z1, w0), phCoord4D(seed, x1, y0, z1, w0), phCoord4D(seed, x2, y0, z1, w0), phCoord4D(seed, x3, y0, z1, w0), xs),
                            cubicLerp(phCoord4D(seed, x0, y1, z1, w0), phCoord4D(seed, x1, y1, z1, w0), phCoord4D(seed, x2, y1, z1, w0), phCoord4D(seed, x3, y1, z1, w0), xs),
                            cubicLerp(phCoord4D(seed, x0, y2, z1, w0), phCoord4D(seed, x1, y2, z1, w0), phCoord4D(seed, x2, y2, z1, w0), phCoord4D(seed, x3, y2, z1, w0), xs),
                            cubicLerp(phCoord4D(seed, x0, y3, z1, w0), phCoord4D(seed, x1, y3, z1, w0), phCoord4D(seed, x2, y3, z1, w0), phCoord4D(seed, x3, y3, z1, w0), xs),
                            ys),
                        cubicLerp(
                            cubicLerp(phCoord4D(seed, x0, y0, z2, w0), phCoord4D(seed, x1, y0, z2, w0), phCoord4D(seed, x2, y0, z2, w0), phCoord4D(seed, x3, y0, z2, w0), xs),
                            cubicLerp(phCoord4D(seed, x0, y1, z2, w0), phCoord4D(seed, x1, y1, z2, w0), phCoord4D(seed, x2, y1, z2, w0), phCoord4D(seed, x3, y1, z2, w0), xs),
                            cubicLerp(phCoord4D(seed, x0, y2, z2, w0), phCoord4D(seed, x1, y2, z2, w0), phCoord4D(seed, x2, y2, z2, w0), phCoord4D(seed, x3, y2, z2, w0), xs),
                            cubicLerp(phCoord4D(seed, x0, y3, z2, w0), phCoord4D(seed, x1, y3, z2, w0), phCoord4D(seed, x2, y3, z2, w0), phCoord4D(seed, x3, y3, z2, w0), xs),
                            ys),
                        cubicLerp(
                            cubicLerp(phCoord4D(seed, x0, y0, z3, w0), phCoord4D(seed, x1, y0, z3, w0), phCoord4D(seed, x2, y0, z3, w0), phCoord4D(seed, x3, y0, z3, w0), xs),
                            cubicLerp(phCoord4D(seed, x0, y1, z3, w0), phCoord4D(seed, x1, y1, z3, w0), phCoord4D(seed, x2, y1, z3, w0), phCoord4D(seed, x3, y1, z3, w0), xs),
                            cubicLerp(phCoord4D(seed, x0, y2, z3, w0), phCoord4D(seed, x1, y2, z3, w0), phCoord4D(seed, x2, y2, z3, w0), phCoord4D(seed, x3, y2, z3, w0), xs),
                            cubicLerp(phCoord4D(seed, x0, y3, z3, w0), phCoord4D(seed, x1, y3, z3, w0), phCoord4D(seed, x2, y3, z3, w0), phCoord4D(seed, x3, y3, z3, w0), xs),
                            ys),
                        zs),
                    cubicLerp(
                        cubicLerp(
                            cubicLerp(phCoord4D(seed, x0, y0, z0, w1), phCoord4D(seed, x1, y0, z0, w1), phCoord4D(seed, x2, y0, z0, w1), phCoord4D(seed, x3, y0, z0, w1), xs),
                            cubicLerp(phCoord4D(seed, x0, y1, z0, w1), phCoord4D(seed, x1, y1, z0, w1), phCoord4D(seed, x2, y1, z0, w1), phCoord4D(seed, x3, y1, z0, w1), xs),
                            cubicLerp(phCoord4D(seed, x0, y2, z0, w1), phCoord4D(seed, x1, y2, z0, w1), phCoord4D(seed, x2, y2, z0, w1), phCoord4D(seed, x3, y2, z0, w1), xs),
                            cubicLerp(phCoord4D(seed, x0, y3, z0, w1), phCoord4D(seed, x1, y3, z0, w1), phCoord4D(seed, x2, y3, z0, w1), phCoord4D(seed, x3, y3, z0, w1), xs),
                            ys),
                        cubicLerp(
                            cubicLerp(phCoord4D(seed, x0, y0, z1, w1), phCoord4D(seed, x1, y0, z1, w1), phCoord4D(seed, x2, y0, z1, w1), phCoord4D(seed, x3, y0, z1, w1), xs),
                            cubicLerp(phCoord4D(seed, x0, y1, z1, w1), phCoord4D(seed, x1, y1, z1, w1), phCoord4D(seed, x2, y1, z1, w1), phCoord4D(seed, x3, y1, z1, w1), xs),
                            cubicLerp(phCoord4D(seed, x0, y2, z1, w1), phCoord4D(seed, x1, y2, z1, w1), phCoord4D(seed, x2, y2, z1, w1), phCoord4D(seed, x3, y2, z1, w1), xs),
                            cubicLerp(phCoord4D(seed, x0, y3, z1, w1), phCoord4D(seed, x1, y3, z1, w1), phCoord4D(seed, x2, y3, z1, w1), phCoord4D(seed, x3, y3, z1, w1), xs),
                            ys),
                        cubicLerp(
                            cubicLerp(phCoord4D(seed, x0, y0, z2, w1), phCoord4D(seed, x1, y0, z2, w1), phCoord4D(seed, x2, y0, z2, w1), phCoord4D(seed, x3, y0, z2, w1), xs),
                            cubicLerp(phCoord4D(seed, x0, y1, z2, w1), phCoord4D(seed, x1, y1, z2, w1), phCoord4D(seed, x2, y1, z2, w1), phCoord4D(seed, x3, y1, z2, w1), xs),
                            cubicLerp(phCoord4D(seed, x0, y2, z2, w1), phCoord4D(seed, x1, y2, z2, w1), phCoord4D(seed, x2, y2, z2, w1), phCoord4D(seed, x3, y2, z2, w1), xs),
                            cubicLerp(phCoord4D(seed, x0, y3, z2, w1), phCoord4D(seed, x1, y3, z2, w1), phCoord4D(seed, x2, y3, z2, w1), phCoord4D(seed, x3, y3, z2, w1), xs),
                            ys),
                        cubicLerp(
                            cubicLerp(phCoord4D(seed, x0, y0, z3, w1), phCoord4D(seed, x1, y0, z3, w1), phCoord4D(seed, x2, y0, z3, w1), phCoord4D(seed, x3, y0, z3, w1), xs),
                            cubicLerp(phCoord4D(seed, x0, y1, z3, w1), phCoord4D(seed, x1, y1, z3, w1), phCoord4D(seed, x2, y1, z3, w1), phCoord4D(seed, x3, y1, z3, w1), xs),
                            cubicLerp(phCoord4D(seed, x0, y2, z3, w1), phCoord4D(seed, x1, y2, z3, w1), phCoord4D(seed, x2, y2, z3, w1), phCoord4D(seed, x3, y2, z3, w1), xs),
                            cubicLerp(phCoord4D(seed, x0, y3, z3, w1), phCoord4D(seed, x1, y3, z3, w1), phCoord4D(seed, x2, y3, z3, w1), phCoord4D(seed, x3, y3, z3, w1), xs),
                            ys),
                        zs),
                    cubicLerp(
                        cubicLerp(
                            cubicLerp(phCoord4D(seed, x0, y0, z0, w2), phCoord4D(seed, x1, y0, z0, w2), phCoord4D(seed, x2, y0, z0, w2), phCoord4D(seed, x3, y0, z0, w2), xs),
                            cubicLerp(phCoord4D(seed, x0, y1, z0, w2), phCoord4D(seed, x1, y1, z0, w2), phCoord4D(seed, x2, y1, z0, w2), phCoord4D(seed, x3, y1, z0, w2), xs),
                            cubicLerp(phCoord4D(seed, x0, y2, z0, w2), phCoord4D(seed, x1, y2, z0, w2), phCoord4D(seed, x2, y2, z0, w2), phCoord4D(seed, x3, y2, z0, w2), xs),
                            cubicLerp(phCoord4D(seed, x0, y3, z0, w2), phCoord4D(seed, x1, y3, z0, w2), phCoord4D(seed, x2, y3, z0, w2), phCoord4D(seed, x3, y3, z0, w2), xs),
                            ys),
                        cubicLerp(
                            cubicLerp(phCoord4D(seed, x0, y0, z1, w2), phCoord4D(seed, x1, y0, z1, w2), phCoord4D(seed, x2, y0, z1, w2), phCoord4D(seed, x3, y0, z1, w2), xs),
                            cubicLerp(phCoord4D(seed, x0, y1, z1, w2), phCoord4D(seed, x1, y1, z1, w2), phCoord4D(seed, x2, y1, z1, w2), phCoord4D(seed, x3, y1, z1, w2), xs),
                            cubicLerp(phCoord4D(seed, x0, y2, z1, w2), phCoord4D(seed, x1, y2, z1, w2), phCoord4D(seed, x2, y2, z1, w2), phCoord4D(seed, x3, y2, z1, w2), xs),
                            cubicLerp(phCoord4D(seed, x0, y3, z1, w2), phCoord4D(seed, x1, y3, z1, w2), phCoord4D(seed, x2, y3, z1, w2), phCoord4D(seed, x3, y3, z1, w2), xs),
                            ys),
                        cubicLerp(
                            cubicLerp(phCoord4D(seed, x0, y0, z2, w2), phCoord4D(seed, x1, y0, z2, w2), phCoord4D(seed, x2, y0, z2, w2), phCoord4D(seed, x3, y0, z2, w2), xs),
                            cubicLerp(phCoord4D(seed, x0, y1, z2, w2), phCoord4D(seed, x1, y1, z2, w2), phCoord4D(seed, x2, y1, z2, w2), phCoord4D(seed, x3, y1, z2, w2), xs),
                            cubicLerp(phCoord4D(seed, x0, y2, z2, w2), phCoord4D(seed, x1, y2, z2, w2), phCoord4D(seed, x2, y2, z2, w2), phCoord4D(seed, x3, y2, z2, w2), xs),
                            cubicLerp(phCoord4D(seed, x0, y3, z2, w2), phCoord4D(seed, x1, y3, z2, w2), phCoord4D(seed, x2, y3, z2, w2), phCoord4D(seed, x3, y3, z2, w2), xs),
                            ys),
                        cubicLerp(
                            cubicLerp(phCoord4D(seed, x0, y0, z3, w2), phCoord4D(seed, x1, y0, z3, w2), phCoord4D(seed, x2, y0, z3, w2), phCoord4D(seed, x3, y0, z3, w2), xs),
                            cubicLerp(phCoord4D(seed, x0, y1, z3, w2), phCoord4D(seed, x1, y1, z3, w2), phCoord4D(seed, x2, y1, z3, w2), phCoord4D(seed, x3, y1, z3, w2), xs),
                            cubicLerp(phCoord4D(seed, x0, y2, z3, w2), phCoord4D(seed, x1, y2, z3, w2), phCoord4D(seed, x2, y2, z3, w2), phCoord4D(seed, x3, y2, z3, w2), xs),
                            cubicLerp(phCoord4D(seed, x0, y3, z3, w2), phCoord4D(seed, x1, y3, z3, w2), phCoord4D(seed, x2, y3, z3, w2), phCoord4D(seed, x3, y3, z3, w2), xs),
                            ys),
                        zs),
                    cubicLerp(
                        cubicLerp(
                            cubicLerp(phCoord4D(seed, x0, y0, z0, w3), phCoord4D(seed, x1, y0, z0, w3), phCoord4D(seed, x2, y0, z0, w3), phCoord4D(seed, x3, y0, z0, w3), xs),
                            cubicLerp(phCoord4D(seed, x0, y1, z0, w3), phCoord4D(seed, x1, y1, z0, w3), phCoord4D(seed, x2, y1, z0, w3), phCoord4D(seed, x3, y1, z0, w3), xs),
                            cubicLerp(phCoord4D(seed, x0, y2, z0, w3), phCoord4D(seed, x1, y2, z0, w3), phCoord4D(seed, x2, y2, z0, w3), phCoord4D(seed, x3, y2, z0, w3), xs),
                            cubicLerp(phCoord4D(seed, x0, y3, z0, w3), phCoord4D(seed, x1, y3, z0, w3), phCoord4D(seed, x2, y3, z0, w3), phCoord4D(seed, x3, y3, z0, w3), xs),
                            ys),
                        cubicLerp(
                            cubicLerp(phCoord4D(seed, x0, y0, z1, w3), phCoord4D(seed, x1, y0, z1, w3), phCoord4D(seed, x2, y0, z1, w3), phCoord4D(seed, x3, y0, z1, w3), xs),
                            cubicLerp(phCoord4D(seed, x0, y1, z1, w3), phCoord4D(seed, x1, y1, z1, w3), phCoord4D(seed, x2, y1, z1, w3), phCoord4D(seed, x3, y1, z1, w3), xs),
                            cubicLerp(phCoord4D(seed, x0, y2, z1, w3), phCoord4D(seed, x1, y2, z1, w3), phCoord4D(seed, x2, y2, z1, w3), phCoord4D(seed, x3, y2, z1, w3), xs),
                            cubicLerp(phCoord4D(seed, x0, y3, z1, w3), phCoord4D(seed, x1, y3, z1, w3), phCoord4D(seed, x2, y3, z1, w3), phCoord4D(seed, x3, y3, z1, w3), xs),
                            ys),
                        cubicLerp(
                            cubicLerp(phCoord4D(seed, x0, y0, z2, w3), phCoord4D(seed, x1, y0, z2, w3), phCoord4D(seed, x2, y0, z2, w3), phCoord4D(seed, x3, y0, z2, w3), xs),
                            cubicLerp(phCoord4D(seed, x0, y1, z2, w3), phCoord4D(seed, x1, y1, z2, w3), phCoord4D(seed, x2, y1, z2, w3), phCoord4D(seed, x3, y1, z2, w3), xs),
                            cubicLerp(phCoord4D(seed, x0, y2, z2, w3), phCoord4D(seed, x1, y2, z2, w3), phCoord4D(seed, x2, y2, z2, w3), phCoord4D(seed, x3, y2, z2, w3), xs),
                            cubicLerp(phCoord4D(seed, x0, y3, z2, w3), phCoord4D(seed, x1, y3, z2, w3), phCoord4D(seed, x2, y3, z2, w3), phCoord4D(seed, x3, y3, z2, w3), xs),
                            ys),
                        cubicLerp(
                            cubicLerp(phCoord4D(seed, x0, y0, z3, w3), phCoord4D(seed, x1, y0, z3, w3), phCoord4D(seed, x2, y0, z3, w3), phCoord4D(seed, x3, y0, z3, w3), xs),
                            cubicLerp(phCoord4D(seed, x0, y1, z3, w3), phCoord4D(seed, x1, y1, z3, w3), phCoord4D(seed, x2, y1, z3, w3), phCoord4D(seed, x3, y1, z3, w3), xs),
                            cubicLerp(phCoord4D(seed, x0, y2, z3, w3), phCoord4D(seed, x1, y2, z3, w3), phCoord4D(seed, x2, y2, z3, w3), phCoord4D(seed, x3, y2, z3, w3), xs),
                            cubicLerp(phCoord4D(seed, x0, y3, z3, w3), phCoord4D(seed, x1, y3, z3, w3), phCoord4D(seed, x2, y3, z3, w3), phCoord4D(seed, x3, y3, z3, w3), xs),
                            ys),
                        zs),
                    ws)
            );
        return e / (1f + Math.abs(e));
    }


    @Override
    public float getNoise(final float x, final float y, final float z, final float w, final float u) {
        return getNoiseWithSeed(x, y, z, w, u, seed);
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, float u, long s) {
        int seed = (int)s;

        int x1 = fastFloor(x);
        int y1 = fastFloor(y);
        int z1 = fastFloor(z);
        int w1 = fastFloor(w);
        int u1 = fastFloor(u);

        int x0 = x1 - 1;
        int y0 = y1 - 1;
        int z0 = z1 - 1;
        int w0 = w1 - 1;
        int u0 = u1 - 1;
        int x2 = x1 + 1;
        int y2 = y1 + 1;
        int z2 = z1 + 1;
        int w2 = w1 + 1;
        int u2 = u1 + 1;
        int x3 = x1 + 2;
        int y3 = y1 + 2;
        int z3 = z1 + 2;
        int w3 = w1 + 2;
        int u3 = u1 + 2;

        float xs = x - (float) x1;
        float ys = y - (float) y1;
        float zs = z - (float) z1;
        float ws = w - (float) w1;
        float us = u - (float) u1;

        float e =
            (sharpness *
                cubicLerp(
                    cubicLerp(
                        cubicLerp(
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z0, w0, u0), phCoord5D(seed, x1, y0, z0, w0, u0), phCoord5D(seed, x2, y0, z0, w0, u0), phCoord5D(seed, x3, y0, z0, w0, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z0, w0, u0), phCoord5D(seed, x1, y1, z0, w0, u0), phCoord5D(seed, x2, y1, z0, w0, u0), phCoord5D(seed, x3, y1, z0, w0, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z0, w0, u0), phCoord5D(seed, x1, y2, z0, w0, u0), phCoord5D(seed, x2, y2, z0, w0, u0), phCoord5D(seed, x3, y2, z0, w0, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z0, w0, u0), phCoord5D(seed, x1, y3, z0, w0, u0), phCoord5D(seed, x2, y3, z0, w0, u0), phCoord5D(seed, x3, y3, z0, w0, u0), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z1, w0, u0), phCoord5D(seed, x1, y0, z1, w0, u0), phCoord5D(seed, x2, y0, z1, w0, u0), phCoord5D(seed, x3, y0, z1, w0, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z1, w0, u0), phCoord5D(seed, x1, y1, z1, w0, u0), phCoord5D(seed, x2, y1, z1, w0, u0), phCoord5D(seed, x3, y1, z1, w0, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z1, w0, u0), phCoord5D(seed, x1, y2, z1, w0, u0), phCoord5D(seed, x2, y2, z1, w0, u0), phCoord5D(seed, x3, y2, z1, w0, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z1, w0, u0), phCoord5D(seed, x1, y3, z1, w0, u0), phCoord5D(seed, x2, y3, z1, w0, u0), phCoord5D(seed, x3, y3, z1, w0, u0), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z2, w0, u0), phCoord5D(seed, x1, y0, z2, w0, u0), phCoord5D(seed, x2, y0, z2, w0, u0), phCoord5D(seed, x3, y0, z2, w0, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z2, w0, u0), phCoord5D(seed, x1, y1, z2, w0, u0), phCoord5D(seed, x2, y1, z2, w0, u0), phCoord5D(seed, x3, y1, z2, w0, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z2, w0, u0), phCoord5D(seed, x1, y2, z2, w0, u0), phCoord5D(seed, x2, y2, z2, w0, u0), phCoord5D(seed, x3, y2, z2, w0, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z2, w0, u0), phCoord5D(seed, x1, y3, z2, w0, u0), phCoord5D(seed, x2, y3, z2, w0, u0), phCoord5D(seed, x3, y3, z2, w0, u0), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z3, w0, u0), phCoord5D(seed, x1, y0, z3, w0, u0), phCoord5D(seed, x2, y0, z3, w0, u0), phCoord5D(seed, x3, y0, z3, w0, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z3, w0, u0), phCoord5D(seed, x1, y1, z3, w0, u0), phCoord5D(seed, x2, y1, z3, w0, u0), phCoord5D(seed, x3, y1, z3, w0, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z3, w0, u0), phCoord5D(seed, x1, y2, z3, w0, u0), phCoord5D(seed, x2, y2, z3, w0, u0), phCoord5D(seed, x3, y2, z3, w0, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z3, w0, u0), phCoord5D(seed, x1, y3, z3, w0, u0), phCoord5D(seed, x2, y3, z3, w0, u0), phCoord5D(seed, x3, y3, z3, w0, u0), xs),
                                ys),
                            zs),
                        cubicLerp(
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z0, w1, u0), phCoord5D(seed, x1, y0, z0, w1, u0), phCoord5D(seed, x2, y0, z0, w1, u0), phCoord5D(seed, x3, y0, z0, w1, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z0, w1, u0), phCoord5D(seed, x1, y1, z0, w1, u0), phCoord5D(seed, x2, y1, z0, w1, u0), phCoord5D(seed, x3, y1, z0, w1, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z0, w1, u0), phCoord5D(seed, x1, y2, z0, w1, u0), phCoord5D(seed, x2, y2, z0, w1, u0), phCoord5D(seed, x3, y2, z0, w1, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z0, w1, u0), phCoord5D(seed, x1, y3, z0, w1, u0), phCoord5D(seed, x2, y3, z0, w1, u0), phCoord5D(seed, x3, y3, z0, w1, u0), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z1, w1, u0), phCoord5D(seed, x1, y0, z1, w1, u0), phCoord5D(seed, x2, y0, z1, w1, u0), phCoord5D(seed, x3, y0, z1, w1, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z1, w1, u0), phCoord5D(seed, x1, y1, z1, w1, u0), phCoord5D(seed, x2, y1, z1, w1, u0), phCoord5D(seed, x3, y1, z1, w1, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z1, w1, u0), phCoord5D(seed, x1, y2, z1, w1, u0), phCoord5D(seed, x2, y2, z1, w1, u0), phCoord5D(seed, x3, y2, z1, w1, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z1, w1, u0), phCoord5D(seed, x1, y3, z1, w1, u0), phCoord5D(seed, x2, y3, z1, w1, u0), phCoord5D(seed, x3, y3, z1, w1, u0), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z2, w1, u0), phCoord5D(seed, x1, y0, z2, w1, u0), phCoord5D(seed, x2, y0, z2, w1, u0), phCoord5D(seed, x3, y0, z2, w1, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z2, w1, u0), phCoord5D(seed, x1, y1, z2, w1, u0), phCoord5D(seed, x2, y1, z2, w1, u0), phCoord5D(seed, x3, y1, z2, w1, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z2, w1, u0), phCoord5D(seed, x1, y2, z2, w1, u0), phCoord5D(seed, x2, y2, z2, w1, u0), phCoord5D(seed, x3, y2, z2, w1, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z2, w1, u0), phCoord5D(seed, x1, y3, z2, w1, u0), phCoord5D(seed, x2, y3, z2, w1, u0), phCoord5D(seed, x3, y3, z2, w1, u0), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z3, w1, u0), phCoord5D(seed, x1, y0, z3, w1, u0), phCoord5D(seed, x2, y0, z3, w1, u0), phCoord5D(seed, x3, y0, z3, w1, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z3, w1, u0), phCoord5D(seed, x1, y1, z3, w1, u0), phCoord5D(seed, x2, y1, z3, w1, u0), phCoord5D(seed, x3, y1, z3, w1, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z3, w1, u0), phCoord5D(seed, x1, y2, z3, w1, u0), phCoord5D(seed, x2, y2, z3, w1, u0), phCoord5D(seed, x3, y2, z3, w1, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z3, w1, u0), phCoord5D(seed, x1, y3, z3, w1, u0), phCoord5D(seed, x2, y3, z3, w1, u0), phCoord5D(seed, x3, y3, z3, w1, u0), xs),
                                ys),
                            zs),
                        cubicLerp(
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z0, w2, u0), phCoord5D(seed, x1, y0, z0, w2, u0), phCoord5D(seed, x2, y0, z0, w2, u0), phCoord5D(seed, x3, y0, z0, w2, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z0, w2, u0), phCoord5D(seed, x1, y1, z0, w2, u0), phCoord5D(seed, x2, y1, z0, w2, u0), phCoord5D(seed, x3, y1, z0, w2, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z0, w2, u0), phCoord5D(seed, x1, y2, z0, w2, u0), phCoord5D(seed, x2, y2, z0, w2, u0), phCoord5D(seed, x3, y2, z0, w2, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z0, w2, u0), phCoord5D(seed, x1, y3, z0, w2, u0), phCoord5D(seed, x2, y3, z0, w2, u0), phCoord5D(seed, x3, y3, z0, w2, u0), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z1, w2, u0), phCoord5D(seed, x1, y0, z1, w2, u0), phCoord5D(seed, x2, y0, z1, w2, u0), phCoord5D(seed, x3, y0, z1, w2, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z1, w2, u0), phCoord5D(seed, x1, y1, z1, w2, u0), phCoord5D(seed, x2, y1, z1, w2, u0), phCoord5D(seed, x3, y1, z1, w2, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z1, w2, u0), phCoord5D(seed, x1, y2, z1, w2, u0), phCoord5D(seed, x2, y2, z1, w2, u0), phCoord5D(seed, x3, y2, z1, w2, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z1, w2, u0), phCoord5D(seed, x1, y3, z1, w2, u0), phCoord5D(seed, x2, y3, z1, w2, u0), phCoord5D(seed, x3, y3, z1, w2, u0), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z2, w2, u0), phCoord5D(seed, x1, y0, z2, w2, u0), phCoord5D(seed, x2, y0, z2, w2, u0), phCoord5D(seed, x3, y0, z2, w2, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z2, w2, u0), phCoord5D(seed, x1, y1, z2, w2, u0), phCoord5D(seed, x2, y1, z2, w2, u0), phCoord5D(seed, x3, y1, z2, w2, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z2, w2, u0), phCoord5D(seed, x1, y2, z2, w2, u0), phCoord5D(seed, x2, y2, z2, w2, u0), phCoord5D(seed, x3, y2, z2, w2, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z2, w2, u0), phCoord5D(seed, x1, y3, z2, w2, u0), phCoord5D(seed, x2, y3, z2, w2, u0), phCoord5D(seed, x3, y3, z2, w2, u0), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z3, w2, u0), phCoord5D(seed, x1, y0, z3, w2, u0), phCoord5D(seed, x2, y0, z3, w2, u0), phCoord5D(seed, x3, y0, z3, w2, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z3, w2, u0), phCoord5D(seed, x1, y1, z3, w2, u0), phCoord5D(seed, x2, y1, z3, w2, u0), phCoord5D(seed, x3, y1, z3, w2, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z3, w2, u0), phCoord5D(seed, x1, y2, z3, w2, u0), phCoord5D(seed, x2, y2, z3, w2, u0), phCoord5D(seed, x3, y2, z3, w2, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z3, w2, u0), phCoord5D(seed, x1, y3, z3, w2, u0), phCoord5D(seed, x2, y3, z3, w2, u0), phCoord5D(seed, x3, y3, z3, w2, u0), xs),
                                ys),
                            zs),
                        cubicLerp(
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z0, w3, u0), phCoord5D(seed, x1, y0, z0, w3, u0), phCoord5D(seed, x2, y0, z0, w3, u0), phCoord5D(seed, x3, y0, z0, w3, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z0, w3, u0), phCoord5D(seed, x1, y1, z0, w3, u0), phCoord5D(seed, x2, y1, z0, w3, u0), phCoord5D(seed, x3, y1, z0, w3, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z0, w3, u0), phCoord5D(seed, x1, y2, z0, w3, u0), phCoord5D(seed, x2, y2, z0, w3, u0), phCoord5D(seed, x3, y2, z0, w3, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z0, w3, u0), phCoord5D(seed, x1, y3, z0, w3, u0), phCoord5D(seed, x2, y3, z0, w3, u0), phCoord5D(seed, x3, y3, z0, w3, u0), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z1, w3, u0), phCoord5D(seed, x1, y0, z1, w3, u0), phCoord5D(seed, x2, y0, z1, w3, u0), phCoord5D(seed, x3, y0, z1, w3, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z1, w3, u0), phCoord5D(seed, x1, y1, z1, w3, u0), phCoord5D(seed, x2, y1, z1, w3, u0), phCoord5D(seed, x3, y1, z1, w3, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z1, w3, u0), phCoord5D(seed, x1, y2, z1, w3, u0), phCoord5D(seed, x2, y2, z1, w3, u0), phCoord5D(seed, x3, y2, z1, w3, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z1, w3, u0), phCoord5D(seed, x1, y3, z1, w3, u0), phCoord5D(seed, x2, y3, z1, w3, u0), phCoord5D(seed, x3, y3, z1, w3, u0), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z2, w3, u0), phCoord5D(seed, x1, y0, z2, w3, u0), phCoord5D(seed, x2, y0, z2, w3, u0), phCoord5D(seed, x3, y0, z2, w3, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z2, w3, u0), phCoord5D(seed, x1, y1, z2, w3, u0), phCoord5D(seed, x2, y1, z2, w3, u0), phCoord5D(seed, x3, y1, z2, w3, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z2, w3, u0), phCoord5D(seed, x1, y2, z2, w3, u0), phCoord5D(seed, x2, y2, z2, w3, u0), phCoord5D(seed, x3, y2, z2, w3, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z2, w3, u0), phCoord5D(seed, x1, y3, z2, w3, u0), phCoord5D(seed, x2, y3, z2, w3, u0), phCoord5D(seed, x3, y3, z2, w3, u0), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z3, w3, u0), phCoord5D(seed, x1, y0, z3, w3, u0), phCoord5D(seed, x2, y0, z3, w3, u0), phCoord5D(seed, x3, y0, z3, w3, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z3, w3, u0), phCoord5D(seed, x1, y1, z3, w3, u0), phCoord5D(seed, x2, y1, z3, w3, u0), phCoord5D(seed, x3, y1, z3, w3, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z3, w3, u0), phCoord5D(seed, x1, y2, z3, w3, u0), phCoord5D(seed, x2, y2, z3, w3, u0), phCoord5D(seed, x3, y2, z3, w3, u0), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z3, w3, u0), phCoord5D(seed, x1, y3, z3, w3, u0), phCoord5D(seed, x2, y3, z3, w3, u0), phCoord5D(seed, x3, y3, z3, w3, u0), xs),
                                ys),
                            zs),
                        ws),
                    cubicLerp(
                        cubicLerp(
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z0, w0, u1), phCoord5D(seed, x1, y0, z0, w0, u1), phCoord5D(seed, x2, y0, z0, w0, u1), phCoord5D(seed, x3, y0, z0, w0, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z0, w0, u1), phCoord5D(seed, x1, y1, z0, w0, u1), phCoord5D(seed, x2, y1, z0, w0, u1), phCoord5D(seed, x3, y1, z0, w0, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z0, w0, u1), phCoord5D(seed, x1, y2, z0, w0, u1), phCoord5D(seed, x2, y2, z0, w0, u1), phCoord5D(seed, x3, y2, z0, w0, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z0, w0, u1), phCoord5D(seed, x1, y3, z0, w0, u1), phCoord5D(seed, x2, y3, z0, w0, u1), phCoord5D(seed, x3, y3, z0, w0, u1), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z1, w0, u1), phCoord5D(seed, x1, y0, z1, w0, u1), phCoord5D(seed, x2, y0, z1, w0, u1), phCoord5D(seed, x3, y0, z1, w0, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z1, w0, u1), phCoord5D(seed, x1, y1, z1, w0, u1), phCoord5D(seed, x2, y1, z1, w0, u1), phCoord5D(seed, x3, y1, z1, w0, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z1, w0, u1), phCoord5D(seed, x1, y2, z1, w0, u1), phCoord5D(seed, x2, y2, z1, w0, u1), phCoord5D(seed, x3, y2, z1, w0, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z1, w0, u1), phCoord5D(seed, x1, y3, z1, w0, u1), phCoord5D(seed, x2, y3, z1, w0, u1), phCoord5D(seed, x3, y3, z1, w0, u1), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z2, w0, u1), phCoord5D(seed, x1, y0, z2, w0, u1), phCoord5D(seed, x2, y0, z2, w0, u1), phCoord5D(seed, x3, y0, z2, w0, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z2, w0, u1), phCoord5D(seed, x1, y1, z2, w0, u1), phCoord5D(seed, x2, y1, z2, w0, u1), phCoord5D(seed, x3, y1, z2, w0, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z2, w0, u1), phCoord5D(seed, x1, y2, z2, w0, u1), phCoord5D(seed, x2, y2, z2, w0, u1), phCoord5D(seed, x3, y2, z2, w0, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z2, w0, u1), phCoord5D(seed, x1, y3, z2, w0, u1), phCoord5D(seed, x2, y3, z2, w0, u1), phCoord5D(seed, x3, y3, z2, w0, u1), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z3, w0, u1), phCoord5D(seed, x1, y0, z3, w0, u1), phCoord5D(seed, x2, y0, z3, w0, u1), phCoord5D(seed, x3, y0, z3, w0, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z3, w0, u1), phCoord5D(seed, x1, y1, z3, w0, u1), phCoord5D(seed, x2, y1, z3, w0, u1), phCoord5D(seed, x3, y1, z3, w0, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z3, w0, u1), phCoord5D(seed, x1, y2, z3, w0, u1), phCoord5D(seed, x2, y2, z3, w0, u1), phCoord5D(seed, x3, y2, z3, w0, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z3, w0, u1), phCoord5D(seed, x1, y3, z3, w0, u1), phCoord5D(seed, x2, y3, z3, w0, u1), phCoord5D(seed, x3, y3, z3, w0, u1), xs),
                                ys),
                            zs),
                        cubicLerp(
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z0, w1, u1), phCoord5D(seed, x1, y0, z0, w1, u1), phCoord5D(seed, x2, y0, z0, w1, u1), phCoord5D(seed, x3, y0, z0, w1, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z0, w1, u1), phCoord5D(seed, x1, y1, z0, w1, u1), phCoord5D(seed, x2, y1, z0, w1, u1), phCoord5D(seed, x3, y1, z0, w1, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z0, w1, u1), phCoord5D(seed, x1, y2, z0, w1, u1), phCoord5D(seed, x2, y2, z0, w1, u1), phCoord5D(seed, x3, y2, z0, w1, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z0, w1, u1), phCoord5D(seed, x1, y3, z0, w1, u1), phCoord5D(seed, x2, y3, z0, w1, u1), phCoord5D(seed, x3, y3, z0, w1, u1), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z1, w1, u1), phCoord5D(seed, x1, y0, z1, w1, u1), phCoord5D(seed, x2, y0, z1, w1, u1), phCoord5D(seed, x3, y0, z1, w1, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z1, w1, u1), phCoord5D(seed, x1, y1, z1, w1, u1), phCoord5D(seed, x2, y1, z1, w1, u1), phCoord5D(seed, x3, y1, z1, w1, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z1, w1, u1), phCoord5D(seed, x1, y2, z1, w1, u1), phCoord5D(seed, x2, y2, z1, w1, u1), phCoord5D(seed, x3, y2, z1, w1, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z1, w1, u1), phCoord5D(seed, x1, y3, z1, w1, u1), phCoord5D(seed, x2, y3, z1, w1, u1), phCoord5D(seed, x3, y3, z1, w1, u1), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z2, w1, u1), phCoord5D(seed, x1, y0, z2, w1, u1), phCoord5D(seed, x2, y0, z2, w1, u1), phCoord5D(seed, x3, y0, z2, w1, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z2, w1, u1), phCoord5D(seed, x1, y1, z2, w1, u1), phCoord5D(seed, x2, y1, z2, w1, u1), phCoord5D(seed, x3, y1, z2, w1, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z2, w1, u1), phCoord5D(seed, x1, y2, z2, w1, u1), phCoord5D(seed, x2, y2, z2, w1, u1), phCoord5D(seed, x3, y2, z2, w1, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z2, w1, u1), phCoord5D(seed, x1, y3, z2, w1, u1), phCoord5D(seed, x2, y3, z2, w1, u1), phCoord5D(seed, x3, y3, z2, w1, u1), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z3, w1, u1), phCoord5D(seed, x1, y0, z3, w1, u1), phCoord5D(seed, x2, y0, z3, w1, u1), phCoord5D(seed, x3, y0, z3, w1, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z3, w1, u1), phCoord5D(seed, x1, y1, z3, w1, u1), phCoord5D(seed, x2, y1, z3, w1, u1), phCoord5D(seed, x3, y1, z3, w1, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z3, w1, u1), phCoord5D(seed, x1, y2, z3, w1, u1), phCoord5D(seed, x2, y2, z3, w1, u1), phCoord5D(seed, x3, y2, z3, w1, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z3, w1, u1), phCoord5D(seed, x1, y3, z3, w1, u1), phCoord5D(seed, x2, y3, z3, w1, u1), phCoord5D(seed, x3, y3, z3, w1, u1), xs),
                                ys),
                            zs),
                        cubicLerp(
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z0, w2, u1), phCoord5D(seed, x1, y0, z0, w2, u1), phCoord5D(seed, x2, y0, z0, w2, u1), phCoord5D(seed, x3, y0, z0, w2, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z0, w2, u1), phCoord5D(seed, x1, y1, z0, w2, u1), phCoord5D(seed, x2, y1, z0, w2, u1), phCoord5D(seed, x3, y1, z0, w2, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z0, w2, u1), phCoord5D(seed, x1, y2, z0, w2, u1), phCoord5D(seed, x2, y2, z0, w2, u1), phCoord5D(seed, x3, y2, z0, w2, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z0, w2, u1), phCoord5D(seed, x1, y3, z0, w2, u1), phCoord5D(seed, x2, y3, z0, w2, u1), phCoord5D(seed, x3, y3, z0, w2, u1), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z1, w2, u1), phCoord5D(seed, x1, y0, z1, w2, u1), phCoord5D(seed, x2, y0, z1, w2, u1), phCoord5D(seed, x3, y0, z1, w2, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z1, w2, u1), phCoord5D(seed, x1, y1, z1, w2, u1), phCoord5D(seed, x2, y1, z1, w2, u1), phCoord5D(seed, x3, y1, z1, w2, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z1, w2, u1), phCoord5D(seed, x1, y2, z1, w2, u1), phCoord5D(seed, x2, y2, z1, w2, u1), phCoord5D(seed, x3, y2, z1, w2, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z1, w2, u1), phCoord5D(seed, x1, y3, z1, w2, u1), phCoord5D(seed, x2, y3, z1, w2, u1), phCoord5D(seed, x3, y3, z1, w2, u1), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z2, w2, u1), phCoord5D(seed, x1, y0, z2, w2, u1), phCoord5D(seed, x2, y0, z2, w2, u1), phCoord5D(seed, x3, y0, z2, w2, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z2, w2, u1), phCoord5D(seed, x1, y1, z2, w2, u1), phCoord5D(seed, x2, y1, z2, w2, u1), phCoord5D(seed, x3, y1, z2, w2, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z2, w2, u1), phCoord5D(seed, x1, y2, z2, w2, u1), phCoord5D(seed, x2, y2, z2, w2, u1), phCoord5D(seed, x3, y2, z2, w2, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z2, w2, u1), phCoord5D(seed, x1, y3, z2, w2, u1), phCoord5D(seed, x2, y3, z2, w2, u1), phCoord5D(seed, x3, y3, z2, w2, u1), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z3, w2, u1), phCoord5D(seed, x1, y0, z3, w2, u1), phCoord5D(seed, x2, y0, z3, w2, u1), phCoord5D(seed, x3, y0, z3, w2, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z3, w2, u1), phCoord5D(seed, x1, y1, z3, w2, u1), phCoord5D(seed, x2, y1, z3, w2, u1), phCoord5D(seed, x3, y1, z3, w2, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z3, w2, u1), phCoord5D(seed, x1, y2, z3, w2, u1), phCoord5D(seed, x2, y2, z3, w2, u1), phCoord5D(seed, x3, y2, z3, w2, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z3, w2, u1), phCoord5D(seed, x1, y3, z3, w2, u1), phCoord5D(seed, x2, y3, z3, w2, u1), phCoord5D(seed, x3, y3, z3, w2, u1), xs),
                                ys),
                            zs),
                        cubicLerp(
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z0, w3, u1), phCoord5D(seed, x1, y0, z0, w3, u1), phCoord5D(seed, x2, y0, z0, w3, u1), phCoord5D(seed, x3, y0, z0, w3, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z0, w3, u1), phCoord5D(seed, x1, y1, z0, w3, u1), phCoord5D(seed, x2, y1, z0, w3, u1), phCoord5D(seed, x3, y1, z0, w3, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z0, w3, u1), phCoord5D(seed, x1, y2, z0, w3, u1), phCoord5D(seed, x2, y2, z0, w3, u1), phCoord5D(seed, x3, y2, z0, w3, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z0, w3, u1), phCoord5D(seed, x1, y3, z0, w3, u1), phCoord5D(seed, x2, y3, z0, w3, u1), phCoord5D(seed, x3, y3, z0, w3, u1), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z1, w3, u1), phCoord5D(seed, x1, y0, z1, w3, u1), phCoord5D(seed, x2, y0, z1, w3, u1), phCoord5D(seed, x3, y0, z1, w3, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z1, w3, u1), phCoord5D(seed, x1, y1, z1, w3, u1), phCoord5D(seed, x2, y1, z1, w3, u1), phCoord5D(seed, x3, y1, z1, w3, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z1, w3, u1), phCoord5D(seed, x1, y2, z1, w3, u1), phCoord5D(seed, x2, y2, z1, w3, u1), phCoord5D(seed, x3, y2, z1, w3, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z1, w3, u1), phCoord5D(seed, x1, y3, z1, w3, u1), phCoord5D(seed, x2, y3, z1, w3, u1), phCoord5D(seed, x3, y3, z1, w3, u1), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z2, w3, u1), phCoord5D(seed, x1, y0, z2, w3, u1), phCoord5D(seed, x2, y0, z2, w3, u1), phCoord5D(seed, x3, y0, z2, w3, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z2, w3, u1), phCoord5D(seed, x1, y1, z2, w3, u1), phCoord5D(seed, x2, y1, z2, w3, u1), phCoord5D(seed, x3, y1, z2, w3, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z2, w3, u1), phCoord5D(seed, x1, y2, z2, w3, u1), phCoord5D(seed, x2, y2, z2, w3, u1), phCoord5D(seed, x3, y2, z2, w3, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z2, w3, u1), phCoord5D(seed, x1, y3, z2, w3, u1), phCoord5D(seed, x2, y3, z2, w3, u1), phCoord5D(seed, x3, y3, z2, w3, u1), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z3, w3, u1), phCoord5D(seed, x1, y0, z3, w3, u1), phCoord5D(seed, x2, y0, z3, w3, u1), phCoord5D(seed, x3, y0, z3, w3, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z3, w3, u1), phCoord5D(seed, x1, y1, z3, w3, u1), phCoord5D(seed, x2, y1, z3, w3, u1), phCoord5D(seed, x3, y1, z3, w3, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z3, w3, u1), phCoord5D(seed, x1, y2, z3, w3, u1), phCoord5D(seed, x2, y2, z3, w3, u1), phCoord5D(seed, x3, y2, z3, w3, u1), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z3, w3, u1), phCoord5D(seed, x1, y3, z3, w3, u1), phCoord5D(seed, x2, y3, z3, w3, u1), phCoord5D(seed, x3, y3, z3, w3, u1), xs),
                                ys),
                            zs),
                        ws),
                    cubicLerp(
                        cubicLerp(
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z0, w0, u2), phCoord5D(seed, x1, y0, z0, w0, u2), phCoord5D(seed, x2, y0, z0, w0, u2), phCoord5D(seed, x3, y0, z0, w0, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z0, w0, u2), phCoord5D(seed, x1, y1, z0, w0, u2), phCoord5D(seed, x2, y1, z0, w0, u2), phCoord5D(seed, x3, y1, z0, w0, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z0, w0, u2), phCoord5D(seed, x1, y2, z0, w0, u2), phCoord5D(seed, x2, y2, z0, w0, u2), phCoord5D(seed, x3, y2, z0, w0, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z0, w0, u2), phCoord5D(seed, x1, y3, z0, w0, u2), phCoord5D(seed, x2, y3, z0, w0, u2), phCoord5D(seed, x3, y3, z0, w0, u2), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z1, w0, u2), phCoord5D(seed, x1, y0, z1, w0, u2), phCoord5D(seed, x2, y0, z1, w0, u2), phCoord5D(seed, x3, y0, z1, w0, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z1, w0, u2), phCoord5D(seed, x1, y1, z1, w0, u2), phCoord5D(seed, x2, y1, z1, w0, u2), phCoord5D(seed, x3, y1, z1, w0, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z1, w0, u2), phCoord5D(seed, x1, y2, z1, w0, u2), phCoord5D(seed, x2, y2, z1, w0, u2), phCoord5D(seed, x3, y2, z1, w0, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z1, w0, u2), phCoord5D(seed, x1, y3, z1, w0, u2), phCoord5D(seed, x2, y3, z1, w0, u2), phCoord5D(seed, x3, y3, z1, w0, u2), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z2, w0, u2), phCoord5D(seed, x1, y0, z2, w0, u2), phCoord5D(seed, x2, y0, z2, w0, u2), phCoord5D(seed, x3, y0, z2, w0, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z2, w0, u2), phCoord5D(seed, x1, y1, z2, w0, u2), phCoord5D(seed, x2, y1, z2, w0, u2), phCoord5D(seed, x3, y1, z2, w0, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z2, w0, u2), phCoord5D(seed, x1, y2, z2, w0, u2), phCoord5D(seed, x2, y2, z2, w0, u2), phCoord5D(seed, x3, y2, z2, w0, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z2, w0, u2), phCoord5D(seed, x1, y3, z2, w0, u2), phCoord5D(seed, x2, y3, z2, w0, u2), phCoord5D(seed, x3, y3, z2, w0, u2), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z3, w0, u2), phCoord5D(seed, x1, y0, z3, w0, u2), phCoord5D(seed, x2, y0, z3, w0, u2), phCoord5D(seed, x3, y0, z3, w0, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z3, w0, u2), phCoord5D(seed, x1, y1, z3, w0, u2), phCoord5D(seed, x2, y1, z3, w0, u2), phCoord5D(seed, x3, y1, z3, w0, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z3, w0, u2), phCoord5D(seed, x1, y2, z3, w0, u2), phCoord5D(seed, x2, y2, z3, w0, u2), phCoord5D(seed, x3, y2, z3, w0, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z3, w0, u2), phCoord5D(seed, x1, y3, z3, w0, u2), phCoord5D(seed, x2, y3, z3, w0, u2), phCoord5D(seed, x3, y3, z3, w0, u2), xs),
                                ys),
                            zs),
                        cubicLerp(
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z0, w1, u2), phCoord5D(seed, x1, y0, z0, w1, u2), phCoord5D(seed, x2, y0, z0, w1, u2), phCoord5D(seed, x3, y0, z0, w1, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z0, w1, u2), phCoord5D(seed, x1, y1, z0, w1, u2), phCoord5D(seed, x2, y1, z0, w1, u2), phCoord5D(seed, x3, y1, z0, w1, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z0, w1, u2), phCoord5D(seed, x1, y2, z0, w1, u2), phCoord5D(seed, x2, y2, z0, w1, u2), phCoord5D(seed, x3, y2, z0, w1, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z0, w1, u2), phCoord5D(seed, x1, y3, z0, w1, u2), phCoord5D(seed, x2, y3, z0, w1, u2), phCoord5D(seed, x3, y3, z0, w1, u2), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z1, w1, u2), phCoord5D(seed, x1, y0, z1, w1, u2), phCoord5D(seed, x2, y0, z1, w1, u2), phCoord5D(seed, x3, y0, z1, w1, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z1, w1, u2), phCoord5D(seed, x1, y1, z1, w1, u2), phCoord5D(seed, x2, y1, z1, w1, u2), phCoord5D(seed, x3, y1, z1, w1, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z1, w1, u2), phCoord5D(seed, x1, y2, z1, w1, u2), phCoord5D(seed, x2, y2, z1, w1, u2), phCoord5D(seed, x3, y2, z1, w1, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z1, w1, u2), phCoord5D(seed, x1, y3, z1, w1, u2), phCoord5D(seed, x2, y3, z1, w1, u2), phCoord5D(seed, x3, y3, z1, w1, u2), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z2, w1, u2), phCoord5D(seed, x1, y0, z2, w1, u2), phCoord5D(seed, x2, y0, z2, w1, u2), phCoord5D(seed, x3, y0, z2, w1, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z2, w1, u2), phCoord5D(seed, x1, y1, z2, w1, u2), phCoord5D(seed, x2, y1, z2, w1, u2), phCoord5D(seed, x3, y1, z2, w1, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z2, w1, u2), phCoord5D(seed, x1, y2, z2, w1, u2), phCoord5D(seed, x2, y2, z2, w1, u2), phCoord5D(seed, x3, y2, z2, w1, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z2, w1, u2), phCoord5D(seed, x1, y3, z2, w1, u2), phCoord5D(seed, x2, y3, z2, w1, u2), phCoord5D(seed, x3, y3, z2, w1, u2), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z3, w1, u2), phCoord5D(seed, x1, y0, z3, w1, u2), phCoord5D(seed, x2, y0, z3, w1, u2), phCoord5D(seed, x3, y0, z3, w1, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z3, w1, u2), phCoord5D(seed, x1, y1, z3, w1, u2), phCoord5D(seed, x2, y1, z3, w1, u2), phCoord5D(seed, x3, y1, z3, w1, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z3, w1, u2), phCoord5D(seed, x1, y2, z3, w1, u2), phCoord5D(seed, x2, y2, z3, w1, u2), phCoord5D(seed, x3, y2, z3, w1, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z3, w1, u2), phCoord5D(seed, x1, y3, z3, w1, u2), phCoord5D(seed, x2, y3, z3, w1, u2), phCoord5D(seed, x3, y3, z3, w1, u2), xs),
                                ys),
                            zs),
                        cubicLerp(
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z0, w2, u2), phCoord5D(seed, x1, y0, z0, w2, u2), phCoord5D(seed, x2, y0, z0, w2, u2), phCoord5D(seed, x3, y0, z0, w2, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z0, w2, u2), phCoord5D(seed, x1, y1, z0, w2, u2), phCoord5D(seed, x2, y1, z0, w2, u2), phCoord5D(seed, x3, y1, z0, w2, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z0, w2, u2), phCoord5D(seed, x1, y2, z0, w2, u2), phCoord5D(seed, x2, y2, z0, w2, u2), phCoord5D(seed, x3, y2, z0, w2, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z0, w2, u2), phCoord5D(seed, x1, y3, z0, w2, u2), phCoord5D(seed, x2, y3, z0, w2, u2), phCoord5D(seed, x3, y3, z0, w2, u2), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z1, w2, u2), phCoord5D(seed, x1, y0, z1, w2, u2), phCoord5D(seed, x2, y0, z1, w2, u2), phCoord5D(seed, x3, y0, z1, w2, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z1, w2, u2), phCoord5D(seed, x1, y1, z1, w2, u2), phCoord5D(seed, x2, y1, z1, w2, u2), phCoord5D(seed, x3, y1, z1, w2, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z1, w2, u2), phCoord5D(seed, x1, y2, z1, w2, u2), phCoord5D(seed, x2, y2, z1, w2, u2), phCoord5D(seed, x3, y2, z1, w2, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z1, w2, u2), phCoord5D(seed, x1, y3, z1, w2, u2), phCoord5D(seed, x2, y3, z1, w2, u2), phCoord5D(seed, x3, y3, z1, w2, u2), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z2, w2, u2), phCoord5D(seed, x1, y0, z2, w2, u2), phCoord5D(seed, x2, y0, z2, w2, u2), phCoord5D(seed, x3, y0, z2, w2, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z2, w2, u2), phCoord5D(seed, x1, y1, z2, w2, u2), phCoord5D(seed, x2, y1, z2, w2, u2), phCoord5D(seed, x3, y1, z2, w2, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z2, w2, u2), phCoord5D(seed, x1, y2, z2, w2, u2), phCoord5D(seed, x2, y2, z2, w2, u2), phCoord5D(seed, x3, y2, z2, w2, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z2, w2, u2), phCoord5D(seed, x1, y3, z2, w2, u2), phCoord5D(seed, x2, y3, z2, w2, u2), phCoord5D(seed, x3, y3, z2, w2, u2), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z3, w2, u2), phCoord5D(seed, x1, y0, z3, w2, u2), phCoord5D(seed, x2, y0, z3, w2, u2), phCoord5D(seed, x3, y0, z3, w2, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z3, w2, u2), phCoord5D(seed, x1, y1, z3, w2, u2), phCoord5D(seed, x2, y1, z3, w2, u2), phCoord5D(seed, x3, y1, z3, w2, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z3, w2, u2), phCoord5D(seed, x1, y2, z3, w2, u2), phCoord5D(seed, x2, y2, z3, w2, u2), phCoord5D(seed, x3, y2, z3, w2, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z3, w2, u2), phCoord5D(seed, x1, y3, z3, w2, u2), phCoord5D(seed, x2, y3, z3, w2, u2), phCoord5D(seed, x3, y3, z3, w2, u2), xs),
                                ys),
                            zs),
                        cubicLerp(
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z0, w3, u2), phCoord5D(seed, x1, y0, z0, w3, u2), phCoord5D(seed, x2, y0, z0, w3, u2), phCoord5D(seed, x3, y0, z0, w3, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z0, w3, u2), phCoord5D(seed, x1, y1, z0, w3, u2), phCoord5D(seed, x2, y1, z0, w3, u2), phCoord5D(seed, x3, y1, z0, w3, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z0, w3, u2), phCoord5D(seed, x1, y2, z0, w3, u2), phCoord5D(seed, x2, y2, z0, w3, u2), phCoord5D(seed, x3, y2, z0, w3, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z0, w3, u2), phCoord5D(seed, x1, y3, z0, w3, u2), phCoord5D(seed, x2, y3, z0, w3, u2), phCoord5D(seed, x3, y3, z0, w3, u2), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z1, w3, u2), phCoord5D(seed, x1, y0, z1, w3, u2), phCoord5D(seed, x2, y0, z1, w3, u2), phCoord5D(seed, x3, y0, z1, w3, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z1, w3, u2), phCoord5D(seed, x1, y1, z1, w3, u2), phCoord5D(seed, x2, y1, z1, w3, u2), phCoord5D(seed, x3, y1, z1, w3, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z1, w3, u2), phCoord5D(seed, x1, y2, z1, w3, u2), phCoord5D(seed, x2, y2, z1, w3, u2), phCoord5D(seed, x3, y2, z1, w3, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z1, w3, u2), phCoord5D(seed, x1, y3, z1, w3, u2), phCoord5D(seed, x2, y3, z1, w3, u2), phCoord5D(seed, x3, y3, z1, w3, u2), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z2, w3, u2), phCoord5D(seed, x1, y0, z2, w3, u2), phCoord5D(seed, x2, y0, z2, w3, u2), phCoord5D(seed, x3, y0, z2, w3, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z2, w3, u2), phCoord5D(seed, x1, y1, z2, w3, u2), phCoord5D(seed, x2, y1, z2, w3, u2), phCoord5D(seed, x3, y1, z2, w3, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z2, w3, u2), phCoord5D(seed, x1, y2, z2, w3, u2), phCoord5D(seed, x2, y2, z2, w3, u2), phCoord5D(seed, x3, y2, z2, w3, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z2, w3, u2), phCoord5D(seed, x1, y3, z2, w3, u2), phCoord5D(seed, x2, y3, z2, w3, u2), phCoord5D(seed, x3, y3, z2, w3, u2), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z3, w3, u2), phCoord5D(seed, x1, y0, z3, w3, u2), phCoord5D(seed, x2, y0, z3, w3, u2), phCoord5D(seed, x3, y0, z3, w3, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z3, w3, u2), phCoord5D(seed, x1, y1, z3, w3, u2), phCoord5D(seed, x2, y1, z3, w3, u2), phCoord5D(seed, x3, y1, z3, w3, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z3, w3, u2), phCoord5D(seed, x1, y2, z3, w3, u2), phCoord5D(seed, x2, y2, z3, w3, u2), phCoord5D(seed, x3, y2, z3, w3, u2), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z3, w3, u2), phCoord5D(seed, x1, y3, z3, w3, u2), phCoord5D(seed, x2, y3, z3, w3, u2), phCoord5D(seed, x3, y3, z3, w3, u2), xs),
                                ys),
                            zs),
                        ws),
                    cubicLerp(
                        cubicLerp(
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z0, w0, u3), phCoord5D(seed, x1, y0, z0, w0, u3), phCoord5D(seed, x2, y0, z0, w0, u3), phCoord5D(seed, x3, y0, z0, w0, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z0, w0, u3), phCoord5D(seed, x1, y1, z0, w0, u3), phCoord5D(seed, x2, y1, z0, w0, u3), phCoord5D(seed, x3, y1, z0, w0, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z0, w0, u3), phCoord5D(seed, x1, y2, z0, w0, u3), phCoord5D(seed, x2, y2, z0, w0, u3), phCoord5D(seed, x3, y2, z0, w0, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z0, w0, u3), phCoord5D(seed, x1, y3, z0, w0, u3), phCoord5D(seed, x2, y3, z0, w0, u3), phCoord5D(seed, x3, y3, z0, w0, u3), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z1, w0, u3), phCoord5D(seed, x1, y0, z1, w0, u3), phCoord5D(seed, x2, y0, z1, w0, u3), phCoord5D(seed, x3, y0, z1, w0, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z1, w0, u3), phCoord5D(seed, x1, y1, z1, w0, u3), phCoord5D(seed, x2, y1, z1, w0, u3), phCoord5D(seed, x3, y1, z1, w0, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z1, w0, u3), phCoord5D(seed, x1, y2, z1, w0, u3), phCoord5D(seed, x2, y2, z1, w0, u3), phCoord5D(seed, x3, y2, z1, w0, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z1, w0, u3), phCoord5D(seed, x1, y3, z1, w0, u3), phCoord5D(seed, x2, y3, z1, w0, u3), phCoord5D(seed, x3, y3, z1, w0, u3), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z2, w0, u3), phCoord5D(seed, x1, y0, z2, w0, u3), phCoord5D(seed, x2, y0, z2, w0, u3), phCoord5D(seed, x3, y0, z2, w0, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z2, w0, u3), phCoord5D(seed, x1, y1, z2, w0, u3), phCoord5D(seed, x2, y1, z2, w0, u3), phCoord5D(seed, x3, y1, z2, w0, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z2, w0, u3), phCoord5D(seed, x1, y2, z2, w0, u3), phCoord5D(seed, x2, y2, z2, w0, u3), phCoord5D(seed, x3, y2, z2, w0, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z2, w0, u3), phCoord5D(seed, x1, y3, z2, w0, u3), phCoord5D(seed, x2, y3, z2, w0, u3), phCoord5D(seed, x3, y3, z2, w0, u3), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z3, w0, u3), phCoord5D(seed, x1, y0, z3, w0, u3), phCoord5D(seed, x2, y0, z3, w0, u3), phCoord5D(seed, x3, y0, z3, w0, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z3, w0, u3), phCoord5D(seed, x1, y1, z3, w0, u3), phCoord5D(seed, x2, y1, z3, w0, u3), phCoord5D(seed, x3, y1, z3, w0, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z3, w0, u3), phCoord5D(seed, x1, y2, z3, w0, u3), phCoord5D(seed, x2, y2, z3, w0, u3), phCoord5D(seed, x3, y2, z3, w0, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z3, w0, u3), phCoord5D(seed, x1, y3, z3, w0, u3), phCoord5D(seed, x2, y3, z3, w0, u3), phCoord5D(seed, x3, y3, z3, w0, u3), xs),
                                ys),
                            zs),
                        cubicLerp(
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z0, w1, u3), phCoord5D(seed, x1, y0, z0, w1, u3), phCoord5D(seed, x2, y0, z0, w1, u3), phCoord5D(seed, x3, y0, z0, w1, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z0, w1, u3), phCoord5D(seed, x1, y1, z0, w1, u3), phCoord5D(seed, x2, y1, z0, w1, u3), phCoord5D(seed, x3, y1, z0, w1, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z0, w1, u3), phCoord5D(seed, x1, y2, z0, w1, u3), phCoord5D(seed, x2, y2, z0, w1, u3), phCoord5D(seed, x3, y2, z0, w1, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z0, w1, u3), phCoord5D(seed, x1, y3, z0, w1, u3), phCoord5D(seed, x2, y3, z0, w1, u3), phCoord5D(seed, x3, y3, z0, w1, u3), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z1, w1, u3), phCoord5D(seed, x1, y0, z1, w1, u3), phCoord5D(seed, x2, y0, z1, w1, u3), phCoord5D(seed, x3, y0, z1, w1, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z1, w1, u3), phCoord5D(seed, x1, y1, z1, w1, u3), phCoord5D(seed, x2, y1, z1, w1, u3), phCoord5D(seed, x3, y1, z1, w1, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z1, w1, u3), phCoord5D(seed, x1, y2, z1, w1, u3), phCoord5D(seed, x2, y2, z1, w1, u3), phCoord5D(seed, x3, y2, z1, w1, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z1, w1, u3), phCoord5D(seed, x1, y3, z1, w1, u3), phCoord5D(seed, x2, y3, z1, w1, u3), phCoord5D(seed, x3, y3, z1, w1, u3), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z2, w1, u3), phCoord5D(seed, x1, y0, z2, w1, u3), phCoord5D(seed, x2, y0, z2, w1, u3), phCoord5D(seed, x3, y0, z2, w1, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z2, w1, u3), phCoord5D(seed, x1, y1, z2, w1, u3), phCoord5D(seed, x2, y1, z2, w1, u3), phCoord5D(seed, x3, y1, z2, w1, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z2, w1, u3), phCoord5D(seed, x1, y2, z2, w1, u3), phCoord5D(seed, x2, y2, z2, w1, u3), phCoord5D(seed, x3, y2, z2, w1, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z2, w1, u3), phCoord5D(seed, x1, y3, z2, w1, u3), phCoord5D(seed, x2, y3, z2, w1, u3), phCoord5D(seed, x3, y3, z2, w1, u3), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z3, w1, u3), phCoord5D(seed, x1, y0, z3, w1, u3), phCoord5D(seed, x2, y0, z3, w1, u3), phCoord5D(seed, x3, y0, z3, w1, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z3, w1, u3), phCoord5D(seed, x1, y1, z3, w1, u3), phCoord5D(seed, x2, y1, z3, w1, u3), phCoord5D(seed, x3, y1, z3, w1, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z3, w1, u3), phCoord5D(seed, x1, y2, z3, w1, u3), phCoord5D(seed, x2, y2, z3, w1, u3), phCoord5D(seed, x3, y2, z3, w1, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z3, w1, u3), phCoord5D(seed, x1, y3, z3, w1, u3), phCoord5D(seed, x2, y3, z3, w1, u3), phCoord5D(seed, x3, y3, z3, w1, u3), xs),
                                ys),
                            zs),
                        cubicLerp(
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z0, w2, u3), phCoord5D(seed, x1, y0, z0, w2, u3), phCoord5D(seed, x2, y0, z0, w2, u3), phCoord5D(seed, x3, y0, z0, w2, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z0, w2, u3), phCoord5D(seed, x1, y1, z0, w2, u3), phCoord5D(seed, x2, y1, z0, w2, u3), phCoord5D(seed, x3, y1, z0, w2, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z0, w2, u3), phCoord5D(seed, x1, y2, z0, w2, u3), phCoord5D(seed, x2, y2, z0, w2, u3), phCoord5D(seed, x3, y2, z0, w2, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z0, w2, u3), phCoord5D(seed, x1, y3, z0, w2, u3), phCoord5D(seed, x2, y3, z0, w2, u3), phCoord5D(seed, x3, y3, z0, w2, u3), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z1, w2, u3), phCoord5D(seed, x1, y0, z1, w2, u3), phCoord5D(seed, x2, y0, z1, w2, u3), phCoord5D(seed, x3, y0, z1, w2, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z1, w2, u3), phCoord5D(seed, x1, y1, z1, w2, u3), phCoord5D(seed, x2, y1, z1, w2, u3), phCoord5D(seed, x3, y1, z1, w2, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z1, w2, u3), phCoord5D(seed, x1, y2, z1, w2, u3), phCoord5D(seed, x2, y2, z1, w2, u3), phCoord5D(seed, x3, y2, z1, w2, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z1, w2, u3), phCoord5D(seed, x1, y3, z1, w2, u3), phCoord5D(seed, x2, y3, z1, w2, u3), phCoord5D(seed, x3, y3, z1, w2, u3), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z2, w2, u3), phCoord5D(seed, x1, y0, z2, w2, u3), phCoord5D(seed, x2, y0, z2, w2, u3), phCoord5D(seed, x3, y0, z2, w2, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z2, w2, u3), phCoord5D(seed, x1, y1, z2, w2, u3), phCoord5D(seed, x2, y1, z2, w2, u3), phCoord5D(seed, x3, y1, z2, w2, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z2, w2, u3), phCoord5D(seed, x1, y2, z2, w2, u3), phCoord5D(seed, x2, y2, z2, w2, u3), phCoord5D(seed, x3, y2, z2, w2, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z2, w2, u3), phCoord5D(seed, x1, y3, z2, w2, u3), phCoord5D(seed, x2, y3, z2, w2, u3), phCoord5D(seed, x3, y3, z2, w2, u3), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z3, w2, u3), phCoord5D(seed, x1, y0, z3, w2, u3), phCoord5D(seed, x2, y0, z3, w2, u3), phCoord5D(seed, x3, y0, z3, w2, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z3, w2, u3), phCoord5D(seed, x1, y1, z3, w2, u3), phCoord5D(seed, x2, y1, z3, w2, u3), phCoord5D(seed, x3, y1, z3, w2, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z3, w2, u3), phCoord5D(seed, x1, y2, z3, w2, u3), phCoord5D(seed, x2, y2, z3, w2, u3), phCoord5D(seed, x3, y2, z3, w2, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z3, w2, u3), phCoord5D(seed, x1, y3, z3, w2, u3), phCoord5D(seed, x2, y3, z3, w2, u3), phCoord5D(seed, x3, y3, z3, w2, u3), xs),
                                ys),
                            zs),
                        cubicLerp(
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z0, w3, u3), phCoord5D(seed, x1, y0, z0, w3, u3), phCoord5D(seed, x2, y0, z0, w3, u3), phCoord5D(seed, x3, y0, z0, w3, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z0, w3, u3), phCoord5D(seed, x1, y1, z0, w3, u3), phCoord5D(seed, x2, y1, z0, w3, u3), phCoord5D(seed, x3, y1, z0, w3, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z0, w3, u3), phCoord5D(seed, x1, y2, z0, w3, u3), phCoord5D(seed, x2, y2, z0, w3, u3), phCoord5D(seed, x3, y2, z0, w3, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z0, w3, u3), phCoord5D(seed, x1, y3, z0, w3, u3), phCoord5D(seed, x2, y3, z0, w3, u3), phCoord5D(seed, x3, y3, z0, w3, u3), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z1, w3, u3), phCoord5D(seed, x1, y0, z1, w3, u3), phCoord5D(seed, x2, y0, z1, w3, u3), phCoord5D(seed, x3, y0, z1, w3, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z1, w3, u3), phCoord5D(seed, x1, y1, z1, w3, u3), phCoord5D(seed, x2, y1, z1, w3, u3), phCoord5D(seed, x3, y1, z1, w3, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z1, w3, u3), phCoord5D(seed, x1, y2, z1, w3, u3), phCoord5D(seed, x2, y2, z1, w3, u3), phCoord5D(seed, x3, y2, z1, w3, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z1, w3, u3), phCoord5D(seed, x1, y3, z1, w3, u3), phCoord5D(seed, x2, y3, z1, w3, u3), phCoord5D(seed, x3, y3, z1, w3, u3), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z2, w3, u3), phCoord5D(seed, x1, y0, z2, w3, u3), phCoord5D(seed, x2, y0, z2, w3, u3), phCoord5D(seed, x3, y0, z2, w3, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z2, w3, u3), phCoord5D(seed, x1, y1, z2, w3, u3), phCoord5D(seed, x2, y1, z2, w3, u3), phCoord5D(seed, x3, y1, z2, w3, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z2, w3, u3), phCoord5D(seed, x1, y2, z2, w3, u3), phCoord5D(seed, x2, y2, z2, w3, u3), phCoord5D(seed, x3, y2, z2, w3, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z2, w3, u3), phCoord5D(seed, x1, y3, z2, w3, u3), phCoord5D(seed, x2, y3, z2, w3, u3), phCoord5D(seed, x3, y3, z2, w3, u3), xs),
                                ys),
                            cubicLerp(
                                cubicLerp(phCoord5D(seed, x0, y0, z3, w3, u3), phCoord5D(seed, x1, y0, z3, w3, u3), phCoord5D(seed, x2, y0, z3, w3, u3), phCoord5D(seed, x3, y0, z3, w3, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y1, z3, w3, u3), phCoord5D(seed, x1, y1, z3, w3, u3), phCoord5D(seed, x2, y1, z3, w3, u3), phCoord5D(seed, x3, y1, z3, w3, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y2, z3, w3, u3), phCoord5D(seed, x1, y2, z3, w3, u3), phCoord5D(seed, x2, y2, z3, w3, u3), phCoord5D(seed, x3, y2, z3, w3, u3), xs),
                                cubicLerp(phCoord5D(seed, x0, y3, z3, w3, u3), phCoord5D(seed, x1, y3, z3, w3, u3), phCoord5D(seed, x2, y3, z3, w3, u3), phCoord5D(seed, x3, y3, z3, w3, u3), xs),
                                ys),
                            zs),
                        ws),
                    us)
            );
        return e / (1f + Math.abs(e));
    }

    @Override
    public float getNoise(final float x, final float y, final float z, final float w, final float u, final float v) {
        return getNoiseWithSeed(x, y, z, w, u, v, seed);
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, float u, float v, long seed) {
        throw new UnsupportedOperationException("6D noise is not supported by CubicNoise.");
    }

    @Override
    public float getNoise(final float x, final float y, final float z, final float w, final float u, final float v, final float m) {
        return getNoiseWithSeed(x, y, z, w, u, v, m, seed);
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, float u, float v, float m, long seed) {
        throw new UnsupportedOperationException("7D noise is not supported by CubicNoise.");
    }

    @Override
    public String toString() {
        return "CubicNoise{" +
                "seed=" + seed +
                ", sharpness=" + sharpness +
                ", pointHash=" + pointHash.getTag() +
                ", pointHash (serialized)=" + pointHash.stringSerialize() +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        CubicNoise that = (CubicNoise) o;

        return seed == that.seed && Float.compare(sharpness, that.sharpness) == 0 && pointHash.getTag().equals(that.pointHash.getTag());
    }

    @Override
    public int hashCode() {
        return seed + 31 * (31 * pointHash.getTag().hashCode() + BitConversion.floatToIntBits(sharpness));
    }

    private static float cubicLerp(float a, float b, float c, float d, float t) {
        final float p = (d - c) - (a - b);
        return t * (t * t * p + t * ((a - b) - p) + (c - a)) + b;
    }

    private float phCoord2D(int seed, int x, int y) {
        return (pointHash.hashWithState(x, y, seed)) * 0x1.0p-31f;
    }

    private float phCoord3D(int seed, int x, int y, int z) {
        return (pointHash.hashWithState(x, y, z, seed)) * 0x1.0p-31f;
    }

    private float phCoord4D(int seed, int x, int y, int z, int w) {
        return (pointHash.hashWithState(x, y, z, w, seed)) * 0x1.0p-31f;
    }

    private float phCoord5D(int seed, int x, int y, int z, int w, int u) {
        return (pointHash.hashWithState(x, y, z, w, u, seed)) * 0x1.0p-31f;
    }
}
