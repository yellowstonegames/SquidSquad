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
import com.github.tommyettinger.random.EnhancedRandom;
import com.github.yellowstonegames.core.ISerializersNeeded;
import com.github.yellowstonegames.core.annotations.GwtIncompatible;

import java.util.Arrays;
import java.util.List;

/**
 * Uses one INoise to offset the coordinates of another INoise, calling both per-point. This can scale the contribution
 * of {@link #noiseB}'s output to each coordinate of input in {@link #noiseA} differently.
 */
public class NoiseOffset implements INoise, ISerializersNeeded {
    public INoise noiseA;
    public INoise noiseB;
    public float scale1D = 1f;
    public final Point2Float scale2D = new Point2Float(1f, 1f);
    public final Point3Float scale3D = new Point3Float(1f, 1f, 1f);
    public final Point4Float scale4D = new Point4Float(1f, 1f, 1f, 1f);
    public final Point5Float scale5D = new Point5Float(1f, 1f, 1f, 1f, 1f);
    public final Point6Float scale6D = new Point6Float(1f, 1f, 1f, 1f, 1f, 1f);

    /**
     * The same as calling {@code new NoiseOffset(new SimplexNoise(123), new PerlinNoise(1234), 1f)}.
     */
    public NoiseOffset(){
        noiseA = new SimplexNoise(123);
        noiseB = new PerlinNoise(1234);
    }

    /**
     * Creates a NoiseOffset that calls {@code noiseA} using {@code noiseB} as an offset, scaling noiseB's output by
     * {@code 1f} on all axes.
     *
     * @param noiseA an INoise, such as a {@link Noise} or {@link SimplexNoise}, that will produce the main output
     * @param noiseB an INoise, such as a {@link Noise} or {@link SimplexNoise}, that will be added to axes in noiseA
     */
    public NoiseOffset(INoise noiseA, INoise noiseB) {
        this.noiseA = noiseA;
        this.noiseB = noiseB;
    }

    /**
     * Creates a NoiseOffset that calls {@code noiseA} using {@code noiseB} as an offset, scaling noiseB's output by
     * {@code scale} on all axes.
     *
     * @param noiseA an INoise, such as a {@link Noise} or {@link SimplexNoise}, that will produce the main output
     * @param noiseB an INoise, such as a {@link Noise} or {@link SimplexNoise}, that will be added to axes in noiseA
     * @param scale the scale to use for every axis noiseB is added to noiseA on
     */
    public NoiseOffset(INoise noiseA, INoise noiseB, float scale) {
        this.noiseA = noiseA;
        this.noiseB = noiseB;
        this.scale1D = scale;
        this.scale2D.set(scale, scale);
        this.scale3D.set(scale, scale, scale);
        this.scale4D.set(scale, scale, scale, scale);
        this.scale5D.set(scale, scale, scale, scale, scale);
        this.scale6D.set(scale, scale, scale, scale, scale, scale);
    }

    /**
     * Copies the given NoiseOffset, using {@link INoise#copy()} to deep-copy the wrapped INoise values.
     * @param other another NoiseOffset to copy
     */
    public NoiseOffset(NoiseOffset other) {
        this.noiseA = other.noiseA.copy();
        this.noiseB = other.noiseB.copy();
        this.scale1D = other.scale1D;
        this.scale2D.set(other.scale2D);
        this.scale3D.set(other.scale3D);
        this.scale4D.set(other.scale4D);
        this.scale5D.set(other.scale5D);
        this.scale6D.set(other.scale6D);
    }

    /**
     * Gets the INoise that will be sampled as the base noise, using another noise as an offset.
     * @return the base noise
     */
    public INoise getNoiseA() {
        return noiseA;
    }

    /**
     * Sets the INoise that will be sampled as the base noise, using another noise as an offset.
     * @param noiseA the non-null base noise to use
     * @return this, for chaining
     */
    public NoiseOffset setNoiseA(INoise noiseA) {
        if(noiseA != null) this.noiseA = noiseA;
        return this;
    }

    /**
     * Gets the INoise sampled to offset coordinates for the base noise.
     * @return the offset noise
     */
    public INoise getNoiseB() {
        return noiseB;
    }

    /**
     * Sets the INoise sampled to offset coordinates for the base noise.
     * @param noiseB the non-null offset noise to use
     * @return this, for chaining
     */
    public NoiseOffset setNoiseB(INoise noiseB) {
        if(noiseB != null) this.noiseB = noiseB;
        return this;
    }

    /**
     * Gets the scales this uses for 1D noise, as a plain float.
     * @return the scale this uses for 1D noise
     */
    public float getScale1D() {
        return scale1D;
    }

    /**
     * Sets the scales this uses for 1D noise, as a plain float
     * @param scale1D what multiplier to apply to noiseB's output when added to noiseA, in 1D
     */
    public void setScale1D(float scale1D) {
        this.scale1D = scale1D;
    }

    /**
     * Gets the scales this uses for 2D noise; no setter is provided because you should modify the returned point.
     * @return the scales this uses for 2D noise
     */
    public Point2Float getScale2D() {
        return scale2D;
    }

    /**
     * Gets the scales this uses for 3D noise; no setter is provided because you should modify the returned point.
     * @return the scales this uses for 3D noise
     */
    public Point3Float getScale3D() {
        return scale3D;
    }

    /**
     * Gets the scales this uses for 4D noise; no setter is provided because you should modify the returned point.
     * @return the scales this uses for 4D noise
     */
    public Point4Float getScale4D() {
        return scale4D;
    }

    /**
     * Gets the scales this uses for 5D noise; no setter is provided because you should modify the returned point.
     * @return the scales this uses for 5D noise
     */
    public Point5Float getScale5D() {
        return scale5D;
    }

    /**
     * Gets the scales this uses for 6D noise; no setter is provided because you should modify the returned point.
     * @return the scales this uses for 6D noise
     */
    public Point6Float getScale6D() {
        return scale6D;
    }

    /**
     * Sets the scales for each dimension to a random unit vector. For the 1D case, this is either -1 or 1.
     *
     * @param random any EnhancedRandom from juniper
     * @return this, for chaining
     */
    public NoiseOffset randomizeScales(EnhancedRandom random){
        scale1D = random.nextSign();
        scale2D.setToRandomDirection(random);
        scale3D.setToRandomDirection(random);
        scale4D.setToRandomDirection(random);
        scale5D.setToRandomDirection(random);
        scale6D.setToRandomDirection(random);
        return this;
    }

    /**
     * Sets the scales for each dimension to a random unit vector and multiplies every scale by {@code magnitude}.
     * For the 1D case, this is either -magnitude or magnitude.
     *
     * @param random any EnhancedRandom from juniper
     * @param magnitude every scale will be multiplied with this
     * @return this, for chaining
     */
    public NoiseOffset randomizeScales(EnhancedRandom random, float magnitude){
        scale1D = random.nextSign() * magnitude;
        scale2D.setToRandomDirection(random).mul(magnitude);
        scale3D.setToRandomDirection(random).mul(magnitude);
        scale4D.setToRandomDirection(random).mul(magnitude);
        scale5D.setToRandomDirection(random).mul(magnitude);
        scale6D.setToRandomDirection(random).mul(magnitude);
        return this;
    }

    /**
     * Multiplies every scale by {@code scalar}.
     *
     * @param scalar any float; typically finite and non-zero
     * @return this, for chainin
     */
    public NoiseOffset multiplyScales(float scalar){
        scale1D *= scalar;
        scale2D.mul(scalar);
        scale3D.mul(scalar);
        scale4D.mul(scalar);
        scale5D.mul(scalar);
        scale6D.mul(scalar);
        return this;
    }

    @Override
    public int getMinDimension() {
        return Math.max(noiseA.getMinDimension(), noiseB.getMinDimension());
    }

    @Override
    public int getMaxDimension() {
        return Math.min(6, Math.min(noiseA.getMaxDimension(), noiseB.getMaxDimension()));
    }

    @Override
    public boolean hasEfficientSetSeed() {
        return noiseA.hasEfficientSetSeed() && noiseB.hasEfficientSetSeed();
    }

    @Override
    public NoiseOffset copy() {
        return new NoiseOffset(this);
    }

    @Override
    public float getNoise(float x) {
        final float b = noiseB.getNoise(x);
        return noiseA.getNoise(x + scale1D * b);
    }

    @Override
    public float getNoise(float x, float y) {
        final float b = noiseB.getNoise(x, y);
        return noiseA.getNoise(x + scale2D.x * b, y + scale2D.y * b);
    }

    @Override
    public float getNoise(float x, float y, float z) {
        final float b = noiseB.getNoise(x, y, z);
        return noiseA.getNoise(x + scale3D.x * b, y + scale3D.y * b, z + scale3D.z * b);
    }

    @Override
    public float getNoise(float x, float y, float z, float w) {
        final float b = noiseB.getNoise(x, y, z, w);
        return noiseA.getNoise(x + scale4D.x * b, y + scale4D.y * b, z + scale4D.z * b, z + scale4D.w * b);
    }

    @Override
    public float getNoise(float x, float y, float z, float w, float u) {
        final float b = noiseB.getNoise(x, y, z, w, u);
        return noiseA.getNoise(x + scale5D.x * b, y + scale5D.y * b, z + scale5D.z * b, z + scale5D.w * b, u + scale5D.u * b);
    }

    @Override
    public float getNoise(float x, float y, float z, float w, float u, float v) {
        final float b = noiseB.getNoise(x, y, z, w, u, v);
        return noiseA.getNoise(x + scale6D.x * b, y + scale6D.y * b, z + scale6D.z * b, z + scale6D.w * b, u + scale6D.u * b, v * scale6D.v * b);
    }

    @Override
    public float getNoise(float x, float y, float z, float w, float u, float v, float m) {
        throw new UnsupportedOperationException("7D noise is not supported by NoiseOffset.");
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
    public float getNoiseWithSeed(float x, long seed) {
        final float b = noiseB.getNoiseWithSeed(x, ~seed);
        return noiseA.getNoiseWithSeed(x + scale1D * b, seed);
    }

    @Override
    public float getNoiseWithSeed(float x, float y, long seed) {
        final float b = noiseB.getNoiseWithSeed(x, y, ~seed);
        return noiseA.getNoiseWithSeed(x + scale2D.x * b, y + scale2D.y * b, seed);
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, long seed) {
        final float b = noiseB.getNoiseWithSeed(x, y, z, ~seed);
        return noiseA.getNoiseWithSeed(x + scale3D.x * b, y + scale3D.y * b, z + scale3D.z * b, seed);
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, long seed) {
        final float b = noiseB.getNoiseWithSeed(x, y, z, w, ~seed);
        return noiseA.getNoiseWithSeed(x + scale4D.x * b, y + scale4D.y * b, z + scale4D.z * b, z + scale4D.w * b, seed);
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, float u, long seed) {
        final float b = noiseB.getNoiseWithSeed(x, y, z, w, u, ~seed);
        return noiseA.getNoiseWithSeed(x + scale5D.x * b, y + scale5D.y * b, z + scale5D.z * b, z + scale5D.w * b, u + scale5D.u * b, seed);
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, float u, float v, long seed) {
        final float b = noiseB.getNoiseWithSeed(x, y, z, w, u, v, ~seed);
        return noiseA.getNoiseWithSeed(x + scale6D.x * b, y + scale6D.y * b, z + scale6D.z * b, z + scale6D.w * b, u + scale6D.u * b, v * scale6D.v * b, seed);
    }

    @Override
    public float getNoiseWithSeed(float x, float y, float z, float w, float u, float v, float m, long seed) {
        throw new UnsupportedOperationException("7D noise is not supported by NoiseOffset.");
    }

    /**
     * @return "NOfs"
     */
    @Override
    public String getTag() {
        return "NOfs";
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
        return "`" + a.length() + '~' + a + '~' + b.length() + '~' + b +
            '~' + scale1D +
            '~' + scale2D +
            '~' + scale3D +
            '~' + scale4D +
            '~' + scale5D +
            '~' + scale6D +
            "`";
    }

    /**
     * Given a serialized String produced by {@link #stringSerialize()}, reassigns this INoise to have the described
     * state from the given String. The serialized String must have been produced by the same class as this object is.
     *
     * @param data a serialized String, typically produced by {@link #stringSerialize()}
     * @return this INoise, after being modified (if possible)
     */
    @Override
    public NoiseOffset stringDeserialize(String data) {
        int pos = data.indexOf('`');
        int len = Base.BASE10.readInt(data, pos+1, pos = data.indexOf('~', pos + 1));
        setNoiseA(Serializer.deserialize(data.substring(pos+1, pos = pos+1+len)));
        len = Base.BASE10.readInt(data, pos+1, pos = data.indexOf('~', pos + 1));
        setNoiseB(Serializer.deserialize(data.substring(pos+1, pos = pos+1+len)));
        scale1D = Base.BASE10.readFloat(data, pos+1, pos = data.indexOf('~', pos + 1));
        scale2D.fromString(data, pos+1, pos = data.indexOf('~', pos + 1));
        scale3D.fromString(data, pos+1, pos = data.indexOf('~', pos + 1));
        scale4D.fromString(data, pos+1, pos = data.indexOf('~', pos + 1));
        scale5D.fromString(data, pos+1, pos = data.indexOf('~', pos + 1));
        scale6D.fromString(data, pos+1, data.indexOf('`', pos + 1));
        return this;
    }

    public static NoiseOffset recreateFromString(String data) {
        return new NoiseOffset().stringDeserialize(data);
    }

    @Override
    public final boolean equals(Object o) {
        if (!(o instanceof NoiseOffset)) return false;

        NoiseOffset that = (NoiseOffset) o;
        return noiseA.equals(that.noiseA) && noiseB.equals(that.noiseB)
            && Float.compare(scale1D, that.scale1D) == 0
            && scale2D.equals(that.scale2D)
            && scale3D.equals(that.scale3D)
            && scale4D.equals(that.scale4D)
            && scale5D.equals(that.scale5D)
            && scale6D.equals(that.scale6D);
    }

    @Override
    public int hashCode() {
        int result = noiseA.hashCode();
        result = 31 * result + noiseB.hashCode();
        result = 31 * result + BitConversion.floatToIntBits(scale1D);
        result = 31 * result + scale2D.hashCode();
        result = 31 * result + scale3D.hashCode();
        result = 31 * result + scale4D.hashCode();
        result = 31 * result + scale5D.hashCode();
        result = 31 * result + scale6D.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return "NoiseOffset{" +
            "noiseA=" + noiseA +
            ", noiseB=" + noiseB +
            ", scale1D=" + scale1D +
            ", scale2D=" + scale2D +
            ", scale3D=" + scale3D +
            ", scale4D=" + scale4D +
            ", scale5D=" + scale5D +
            ", scale6D=" + scale6D +
            '}';
    }

    @Override
    @GwtIncompatible
    public List<Class<?>> getSerializersNeeded() {
        return Arrays.asList(noiseA.getClass(), noiseB.getClass());
    }
}
