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

import com.github.tommyettinger.ds.ObjectList;
import com.github.tommyettinger.ds.ObjectObjectMap;
import com.github.tommyettinger.ds.ObjectSet;
import com.github.yellowstonegames.core.annotations.GwtIncompatible;

import java.io.Externalizable;
import java.io.IOException;
import java.io.ObjectInput;
import java.io.ObjectOutput;

/**
 * Shared interface for all continuous noise algorithms that can produce at least one dimensionality of noise between
 * 1D and 7D. An INoise can be used as the base algorithm by {@link NoiseWrapper}, which adds functionality like
 * changing the frequency, using multiple octaves and having different ways of combining those octaves. You can also
 * manipulate an INoise with {@link NoiseAdjustment}. An INoise can be serialized to a String or using Externalizable.
 * {@link Serializer#deserialize(String)} allows returning an arbitrary INoise from the String serialized format, as
 * long as the INoise type was registered with {@link Serializer#register(INoise)}.
 * <br>
 * The class {@link Noise} also implements INoise, and so it can be used wherever a single algorithm can be,
 * but it has a much larger and more complex API because it also does what a NoiseWrapper does. Using an INoise class
 * along with a NoiseWrapper is usually preferred because it's easier to serialize.
 */
public interface INoise extends Externalizable {
    /**
     * Gets the minimum dimension supported by this generator, such as 2 for a generator that only is defined for flat
     * surfaces, or 3 for one that is only defined for 3D or higher-dimensional spaces.
     * @return the minimum supported dimension, from 1 to 7 inclusive
     */
    int getMinDimension();

    /**
     * Gets the maximum dimension supported by this generator, such as 2 for a generator that only is defined for flat
     * surfaces, or 7 for one that is defined up to the highest dimension this interface knows about (7D).
     * @return the maximum supported dimension, from 1 to 7 inclusive
     */
    int getMaxDimension();

    /**
     * Returns true if this generator can be seeded with {@link #setSeed(long)} during each call to obtain noise, or
     * false if calling setSeed() is slow enough or allocates enough that alternative approaches should be used. You
     * can always call setSeed() on your own, but generators that don't have any seed won't do anything. Generators
     * that return false for this method will generally behave differently when comparing how
     * {@link #getNoiseWithSeed(float, float, long)} changes the seed and how setSeed() does.
     *
     * @return whether {@link #setSeed(long)} should be efficient to call in every {@link #getNoiseWithSeed} call
     */
    boolean hasEfficientSetSeed();

    /**
     * Gets 1D noise with a default or pre-set seed.
     * This defaults to returning {@code getNoise(x * 0.5307790241f + 0.31f, x * 0.8475102522f + 0.23f)}.
     * The multipliers are an arbitrarily-selected unit vector, and the offsets are meant to avoid certain artifacts on
     * lattice points. If this generator cannot produce 2D noise, this will fail.
     *
     * @param x x position; can be any finite float
     * @return a noise value between -1.0f and 1.0f, both inclusive
     * @throws UnsupportedOperationException if 2D noise cannot be produced by this generator
     */
    default float getNoise(float x) {
        return getNoise(x * 0.5307790241f + 0.31f, x * 0.8475102522f + 0.23f);
    }

    /**
     * Gets 2D noise with a default or pre-set seed.
     * @param x x position; can be any finite float
     * @param y y position; can be any finite float
     * @return a noise value between -1.0f and 1.0f, both inclusive
     * @throws UnsupportedOperationException if 2D noise cannot be produced by this generator
     */
    float getNoise(float x, float y);

    /**
     * Gets 3D noise with a default or pre-set seed.
     * @param x x position; can be any finite float
     * @param y y position; can be any finite float
     * @param z z position; can be any finite float
     * @return a noise value between -1.0f and 1.0f, both inclusive
     * @throws UnsupportedOperationException if 3D noise cannot be produced by this generator
     */
    float getNoise(float x, float y, float z);

    /**
     * Gets 4D noise with a default or pre-set seed.
     * @param x x position; can be any finite float
     * @param y y position; can be any finite float
     * @param z z position; can be any finite float
     * @param w w position; can be any finite float
     * @return a noise value between -1.0f and 1.0f, both inclusive
     * @throws UnsupportedOperationException if 4D noise cannot be produced by this generator
     */
    float getNoise(float x, float y, float z, float w);

    /**
     * Gets 5D noise with a default or pre-set seed.
     * @param x x position; can be any finite float
     * @param y y position; can be any finite float
     * @param z z position; can be any finite float
     * @param w w position; can be any finite float
     * @param u u position; can be any finite float
     * @return a noise value between -1.0f and 1.0f, both inclusive
     * @throws UnsupportedOperationException if 5D noise cannot be produced by this generator
     */
    float getNoise(float x, float y, float z, float w, float u);

    /**
     * Gets 6D noise with a default or pre-set seed.
     * @param x x position; can be any finite float
     * @param y y position; can be any finite float
     * @param z z position; can be any finite float
     * @param w w position; can be any finite float
     * @param u u position; can be any finite float
     * @param v v position; can be any finite float
     * @return a noise value between -1.0f and 1.0f, both inclusive
     * @throws UnsupportedOperationException if 6D noise cannot be produced by this generator
     */
    float getNoise(float x, float y, float z, float w, float u, float v);

    /**
     * Gets 7D noise with a default or pre-set seed.
     * Supporting 7D is not as common as other dimensions; generators that don't support this return 0 here.
     * @param x x position; can be any finite float
     * @param y y position; can be any finite float
     * @param z z position; can be any finite float
     * @param w w position; can be any finite float
     * @param u u position; can be any finite float
     * @param v v position; can be any finite float
     * @param m m position; can be any finite float
     * @return a noise value between -1.0f and 1.0f, both inclusive, or 0f if not supported
     */
    default float getNoise(float x, float y, float z, float w, float u, float v, float m){
        return 0f;
    }

    /**
     * Sets the seed to the given long, if long seeds are supported, or {@code (int)seed} if only int seeds are
     * supported.
     * If this generator cannot be seeded, this should do nothing, and should not throw an exception. If this operation
     * allocates or is time-intensive, then {@link #hasEfficientSetSeed()} should return false. That method is checked
     * in {@link #getNoiseWithSeed}, and if it returns false, the noise call will avoid calling setSeed(). You can
     * always at least try to set the seed, even if it does nothing or is heavy on performance, and doing it a few times
     * each frame should typically be fine for any generator. In the case this is called thousands of times each frame,
     * check {@link #hasEfficientSetSeed()}.
     * @param seed a long or int seed, with no restrictions unless otherwise documented
     */
    void setSeed(long seed);

    /**
     * Gets the current seed of the generator, as a long even if the seed is stored internally as an int. This must be
     * implemented, but if the generator doesn't have a seed that can be expressed as a long (potentially using
     * {@link com.github.tommyettinger.digital.BitConversion#floatToIntBits(float)}), this can just return {@code 0}.
     * @return the current seed, as a long
     */
    long getSeed();

    /**
     * Returns a typically-four-character String constant that should uniquely identify this INoise as well as possible.
     * If a duplicate tag is already registered and {@link Serializer#register(INoise)} attempts to register the same
     * tag again, a message is printed to {@code System.err}. The default implementation returns the String
     * {@code (NO)}, which is essentially an invalid tag, meant to indicate that this was not fully implemented.
     * Implementing this is required for any usage of Serializer.
     * @return a short String constant that identifies this INoise type
     */
    default String getTag() {
        return "(NO)";
    }

    /**
     * Produces a String that describes everything needed to recreate this INoise in full. This String can be read back
     * in by {@link #stringDeserialize(String)} to reassign the described state to another INoise. The syntax here
     * should always start and end with the {@code `} character, which is used by
     * {@link #stringDeserialize(String)} to identify the portion of a String that can be read back. The
     * {@code `} character should not be otherwise used unless to serialize another INoise that this uses.
     * <br>
     * If you use {@link com.github.tommyettinger.digital.Base} to produce String representations for numeric fields
     * in an INoise, {@link com.github.tommyettinger.digital.Base#BASE10} is strongly recommended; in most cases, you
     * can just use string concatenation with the fields separated by the tilde character, {@code "~"}. For printing
     * a float {@code field} with Base to a StringBuilder {@code sb}, use {@code Base.BASE10.appendGeneral(sb, field)}.
     * <br>
     * The default implementation throws an {@link UnsupportedOperationException} only. INoise classes do not have to
     * implement any serialization methods, but they aren't serializable by the methods in this class or in
     * {@link Serializer} unless they do implement this, {@link #getTag()}, {@link #stringDeserialize(String)}, and
     * {@link #copy()}.
     * @return a String that describes this INoise for serialization
     */
    default String stringSerialize() {
        throw new UnsupportedOperationException("stringSerialize() is not supported.");
    }

    /**
     * Given a serialized String produced by {@link #stringSerialize()}, reassigns this INoise to have the described
     * state from the given String. The serialized String must have been produced by the same class as this object is.
     * <br>
     * Any class that implements {@link #stringSerialize()} should also implement this method in a compatible way. Using
     * base-10 is expected for most uses. Using {@code Base.BASE10.readFloat(data, start, end)} may be useful to parse
     * only the part of data between start and end.
     * <br>
     * The default implementation throws an {@link UnsupportedOperationException} only. INoise classes do not have to
     * implement any serialization methods, but they aren't serializable by the methods in this class or in
     * {@link Serializer} unless they do implement this, {@link #getTag()}, {@link #stringSerialize()}, and
     * {@link #copy()}.
     * @param data a serialized String, typically produced by {@link #stringSerialize()}
     * @return this INoise, after being modified (if possible)
     */
    default INoise stringDeserialize(String data) {
        throw new UnsupportedOperationException("stringDeserialize() is not supported.");
    }

    /**
     * The object implements the writeExternal method to save its contents
     * by calling the methods of DataOutput for its primitive values or
     * calling the writeObject method of ObjectOutput for objects, strings,
     * and arrays.
     *
     * @param out the stream to write the object to
     * @throws IOException Includes any I/O exceptions that may occur
     * @serialData Overriding methods should use this tag to describe
     * the data layout of this Externalizable object.
     * List the sequence of element types and, if possible,
     * relate the element to a public/protected field and/or
     * method of this Externalizable class.
     */
    @GwtIncompatible
    default void writeExternal(ObjectOutput out) throws IOException{
        out.writeUTF(stringSerialize());
    }

    /**
     * The object implements the readExternal method to restore its
     * contents by calling the methods of DataInput for primitive
     * types and readObject for objects, strings and arrays.  The
     * readExternal method must read the values in the same sequence
     * and with the same types as were written by writeExternal.
     *
     * @param in the stream to read data from in order to restore the object
     * @throws IOException            if I/O errors occur
     */
    @GwtIncompatible
    default void readExternal(ObjectInput in) throws IOException {
        stringDeserialize(in.readUTF());
    }

    /**
     * Creates a copy of this INoise, which should be a deep copy for any mutable state but can be shallow for immutable
     * types such as functions. This almost always just calls a copy constructor.
     * <br>
     * The default implementation throws an {@link UnsupportedOperationException} only. Implementors are strongly
     * encouraged to implement this in general, and that is required to use an INoise class with {@link Serializer}.
     * @return a copy of this INoise
     */
    default INoise copy() {
        throw new UnsupportedOperationException("copy() is not supported.");
    }

    boolean equals(Object other);

    /**
     * Gets 1D noise with a specific seed.
     * This defaults to returning {@code getNoiseWithSeed(x * 0.5307790241f + 0.31f, x * 0.8475102522f + 0.23f, seed)}.
     * The multipliers are an arbitrarily-selected unit vector, and the offsets are meant to avoid certain artifacts on
     * lattice points. If this generator cannot produce 2D noise, this will fail.
     *
     * @param x x position; can be any finite float
     * @param seed can be any long
     * @return a noise value between -1.0f and 1.0f, both inclusive
     * @throws UnsupportedOperationException if 2D noise cannot be produced by this generator
     */
    default float getNoiseWithSeed(float x, long seed) {
        return getNoiseWithSeed(x * 0.5307790241f + 0.31f, x * 0.8475102522f + 0.23f, seed);
    }

    /**
     * Gets 2D noise with a specific seed. If the seed cannot be retrieved or changed per-call, then this falls back to
     * changing the position instead of the seed; you can check if this will happen with {@link #hasEfficientSetSeed()}.
     * @param x x position; can be any finite float
     * @param y y position; can be any finite float
     * @param seed can be any long
     * @return a noise value between -1.0f and 1.0f, both inclusive
     * @throws UnsupportedOperationException if 2D noise cannot be produced by this generator
     */
    default float getNoiseWithSeed(float x, float y, long seed) {
        if(!hasEfficientSetSeed()) {
            return getNoise(x + seed * 0x1p-52f,
                y + (seed * 3333333333333333333L + 5555555555555555555L) * 0x1p-52f);
        }
        final long s = getSeed();
        setSeed(seed);
        final float r = getNoise(x, y);
        setSeed(s);
        return r;
    }

    /**
     * Gets 3D noise with a specific seed. If the seed cannot be retrieved or changed per-call, then this falls back to
     * changing the position instead of the seed; you can check if this will happen with {@link #hasEfficientSetSeed()}.
     * @param x x position; can be any finite float
     * @param y y position; can be any finite float
     * @param z z position; can be any finite float
     * @param seed can be any long
     * @return a noise value between -1.0f and 1.0f, both inclusive
     * @throws UnsupportedOperationException if 3D noise cannot be produced by this generator
     */
    default float getNoiseWithSeed(float x, float y, float z, long seed) {
        if(!hasEfficientSetSeed()) {
            return getNoise(x + seed * 0x1p-52f,
                y + (seed = seed * 3333333333333333333L + 5555555555555555555L) * 0x1p-52f,
                z + (seed * 3333333333333333333L + 5555555555555555555L) * 0x1p-52f);
        }
        final long s = getSeed();
        setSeed(seed);
        final float r = getNoise(x, y, z);
        setSeed(s);
        return r;
    }

    /**
     * Gets 4D noise with a specific seed. If the seed cannot be retrieved or changed per-call, then this falls back to
     * changing the position instead of the seed; you can check if this will happen with {@link #hasEfficientSetSeed()}.
     * @param x x position; can be any finite float
     * @param y y position; can be any finite float
     * @param z z position; can be any finite float
     * @param w w position; can be any finite float
     * @param seed can be any long
     * @return a noise value between -1.0f and 1.0f, both inclusive
     * @throws UnsupportedOperationException if 4D noise cannot be produced by this generator
     */
    default float getNoiseWithSeed(float x, float y, float z, float w, long seed) {
        if(!hasEfficientSetSeed()) {
            return getNoise(x + seed * 0x1p-52f,
                y + (seed = seed * 3333333333333333333L + 5555555555555555555L) * 0x1p-52f,
                z + (seed = seed * 3333333333333333333L + 5555555555555555555L) * 0x1p-52f,
                w + (seed * 3333333333333333333L + 5555555555555555555L) * 0x1p-52f);
        }
        final long s = getSeed();
        setSeed(seed);
        final float r = getNoise(x, y, z, w);
        setSeed(s);
        return r;
    }

    /**
     * Gets 5D noise with a specific seed. If the seed cannot be retrieved or changed per-call, then this falls back to
     * changing the position instead of the seed; you can check if this will happen with {@link #hasEfficientSetSeed()}.
     * @param x x position; can be any finite float
     * @param y y position; can be any finite float
     * @param z z position; can be any finite float
     * @param w w position; can be any finite float
     * @param u u position; can be any finite float
     * @param seed can be any long
     * @return a noise value between -1.0f and 1.0f, both inclusive
     * @throws UnsupportedOperationException if 5D noise cannot be produced by this generator
     */
    default float getNoiseWithSeed(float x, float y, float z, float w, float u, long seed) {
        if(!hasEfficientSetSeed()) {
            return getNoise(x + seed * 0x1p-52f,
                y + (seed = seed * 3333333333333333333L + 5555555555555555555L) * 0x1p-52f,
                z + (seed = seed * 3333333333333333333L + 5555555555555555555L) * 0x1p-52f,
                w + (seed = seed * 3333333333333333333L + 5555555555555555555L) * 0x1p-52f,
                u + (seed * 3333333333333333333L + 5555555555555555555L) * 0x1p-52f);
        }
        final long s = getSeed();
        setSeed(seed);
        final float r = getNoise(x, y, z, w, u);
        setSeed(s);
        return r;
    }

    /**
     * Gets 6D noise with a specific seed. If the seed cannot be retrieved or changed per-call, then this falls back to
     * changing the position instead of the seed; you can check if this will happen with {@link #hasEfficientSetSeed()}.
     * @param x x position; can be any finite float
     * @param y y position; can be any finite float
     * @param z z position; can be any finite float
     * @param w w position; can be any finite float
     * @param u u position; can be any finite float
     * @param v v position; can be any finite float
     * @param seed can be any long
     * @return a noise value between -1.0f and 1.0f, both inclusive
     * @throws UnsupportedOperationException if 6D noise cannot be produced by this generator
     */
    default float getNoiseWithSeed(float x, float y, float z, float w, float u, float v, long seed) {
        if(!hasEfficientSetSeed()) {
            return getNoise(x + seed * 0x1p-52f,
                y + (seed = seed * 3333333333333333333L + 5555555555555555555L) * 0x1p-52f,
                z + (seed = seed * 3333333333333333333L + 5555555555555555555L) * 0x1p-52f,
                w + (seed = seed * 3333333333333333333L + 5555555555555555555L) * 0x1p-52f,
                u + (seed = seed * 3333333333333333333L + 5555555555555555555L) * 0x1p-52f,
                v + (seed * 3333333333333333333L + 5555555555555555555L) * 0x1p-52f);
        }
        final long s = getSeed();
        setSeed(seed);
        final float r = getNoise(x, y, z, w, u, v);
        setSeed(s);
        return r;
    }

    /**
     * Gets 7D noise with a specific seed. If the seed cannot be retrieved or changed per-call, then this falls back to
     * changing the position instead of the seed; you can check if this will happen with {@link #hasEfficientSetSeed()}.
     * Supporting 7D is not as common as other dimensions; generators that don't support this return 0 here.
     * @param x x position; can be any finite float
     * @param y y position; can be any finite float
     * @param z z position; can be any finite float
     * @param w w position; can be any finite float
     * @param u u position; can be any finite float
     * @param v v position; can be any finite float
     * @param m m position; can be any finite float
     * @param seed can be any long
     * @return a noise value between -1.0f and 1.0f, both inclusive, or 0f if not supported
     */
    default float getNoiseWithSeed(float x, float y, float z, float w, float u, float v, float m, long seed) {
        if(!hasEfficientSetSeed()) {
            return getNoise(x + seed * 0x1p-52f,
                y + (seed = seed * 3333333333333333333L + 5555555555555555555L) * 0x1p-52f,
                z + (seed = seed * 3333333333333333333L + 5555555555555555555L) * 0x1p-52f,
                w + (seed = seed * 3333333333333333333L + 5555555555555555555L) * 0x1p-52f,
                u + (seed = seed * 3333333333333333333L + 5555555555555555555L) * 0x1p-52f,
                v + (seed = seed * 3333333333333333333L + 5555555555555555555L) * 0x1p-52f,
                m + (seed * 3333333333333333333L + 5555555555555555555L) * 0x1p-52f);
        }
        final long s = getSeed();
        setSeed(seed);
        final float r = getNoise(x, y, z, w, u, v, m);
        setSeed(s);
        return r;
    }

    static float rotateX2D(float x, float y){ return x * +0.6088885514347261f + y * -0.7943553508622062f; }

    static float rotateY2D(float x, float y){ return x * +0.7943553508622062f + y * +0.6088885514347261f; }

    static float rotateX3D(float x, float y, float z){ return x * +0.0227966890756033f + y * +0.6762915140143574f + z * -0.7374004675850091f; }

    static float rotateY3D(float x, float y, float z){ return x * +0.2495309026014970f + y * +0.7103480212381728f + z * +0.6592220931706847f; }

    static float rotateZ3D(float x, float y, float z){ return x * +0.9680388783970242f + y * -0.1990510681264026f + z * -0.1525764462988358f; }

    static float rotateX4D(float x, float y, float z, float w){ return x * +0.5699478528112771f + y * +0.7369836852218905f + z * -0.0325828875824773f + w * -0.3639975881105405f; }

    static float rotateY4D(float x, float y, float z, float w){ return x * +0.1552282348051943f + y * +0.1770952336543200f + z * -0.7097702517705363f + w * +0.6650917154025483f; }

    static float rotateZ4D(float x, float y, float z, float w){ return x * +0.0483833371062336f + y * +0.3124109456042325f + z * +0.6948457959606478f + w * +0.6469518300143685f; }

    static float rotateW4D(float x, float y, float z, float w){ return x * +0.8064316315440612f + y * -0.5737907885437848f + z * +0.1179845891415618f + w * +0.0904374415002696f; }

    static float rotateX5D(float x, float y, float z, float w, float u){ return x * +0.1524127934921893f + y * -0.2586710352203958f + z * -0.4891826043642151f + w * +0.7663312575129502f + u * -0.2929089192051232f; }

    static float rotateY5D(float x, float y, float z, float w, float u){ return x * -0.0716486050004579f + y * -0.5083828718253534f + z * -0.5846508329893165f + w * -0.3242340701968086f + u * +0.5400343264823232f; }

    static float rotateZ5D(float x, float y, float z, float w, float u){ return x * +0.5391124130592424f + y * +0.4637201165727557f + z * -0.0268449575347777f + w * +0.2805630001516211f + u * +0.6471616940596671f; }

    static float rotateW5D(float x, float y, float z, float w, float u){ return x * -0.4908590743023694f + y * -0.3159190659906883f + z * +0.4868180845277980f + w * +0.4733894151555028f + u * +0.4492456287606979f; }

    static float rotateU5D(float x, float y, float z, float w, float u){ return x * +0.6656547456376498f + y * -0.6028584537113622f + z * +0.4289447660591045f + w * -0.0882009139887838f + u * -0.0676076855220496f; }

    static float rotateX6D(float x, float y, float z, float w, float u, float v){ return x * -0.0850982316788443f + y * +0.0621411489653063f + z * +0.6423842935800755f + w * +0.5472782330246069f + u * -0.5181072879831091f + v * -0.1137065126038194f; }

    static float rotateY6D(float x, float y, float z, float w, float u, float v){ return x * +0.1080560582151551f + y * -0.3254670556393390f + z * -0.3972292333437380f + w * +0.0964380840482216f + u * -0.5818281028726723f + v * +0.6182273380506453f; }

    static float rotateZ6D(float x, float y, float z, float w, float u, float v){ return x * +0.2504893307323878f + y * -0.3866469165898269f + z * -0.2346647170372642f + w * +0.7374659593233097f + u * +0.4257828596124605f + v * -0.1106816328431182f; }

    static float rotateW6D(float x, float y, float z, float w, float u, float v){ return x * +0.0990858373676681f + y * +0.4040947615164614f + z * +0.3012734241554820f + w * +0.1520113643725959f + u * +0.4036980496402723f + v * +0.7440701998573674f; }

    static float rotateU6D(float x, float y, float z, float w, float u, float v){ return x * -0.7720417581190233f + y * -0.5265151283855897f + z * +0.1995725381386031f + w * -0.0464596713813553f + u * +0.2186511264128518f + v * +0.1990962291039879f; }

    static float rotateV6D(float x, float y, float z, float w, float u, float v){ return x * +0.5606136879764017f + y * -0.5518123912290505f + z * +0.4997557173523122f + w * -0.3555852919481873f + u * +0.0731165180984564f + v * +0.0560452079067605f; }

    static float rotateX7D(float x, float y, float z, float w, float u, float v, float m){ return x * -0.0056246451693253f + y * +0.2208551678461124f + z * -0.0568956770971728f + w * -0.6432848816359004f + u * -0.3348708518986324f + v * +0.6496998046598708f + m * -0.0687675146270736f; }

    static float rotateY7D(float x, float y, float z, float w, float u, float v, float m){ return x * +0.0159667398563612f + y * -0.3708057332823732f + z * -0.0255290165081347f + w * -0.1074204597656161f + u * -0.6966577799927093f + v * -0.2848524769688026f + m * +0.5374576476886094f; }

    static float rotateZ7D(float x, float y, float z, float w, float u, float v, float m){ return x * +0.0089215457766600f + y * -0.3451906379293453f + z * +0.3653420930191292f + w * +0.5084714165020501f + u * -0.3967137045018020f + v * +0.4026281835802747f + m * -0.4199529479045513f; }

    static float rotateW7D(float x, float y, float z, float w, float u, float v, float m){ return x * +0.0389034073294095f + y * -0.5202531080058671f + z * -0.5396631178057520f + w * +0.1521217441742421f + u * +0.3144183583432352f + v * +0.4756642075085537f + m * +0.3037334167449179f; }

    static float rotateU7D(float x, float y, float z, float w, float u, float v, float m){ return x * -0.0120867392478421f + y * +0.2988470721412648f + z * +0.5341516385009615f + w * +0.2333218272366783f + u * +0.1612453247801415f + v * +0.3296939247342339f + m * +0.6629005534068590f; }

    static float rotateV7D(float x, float y, float z, float w, float u, float v, float m){ return x * -0.8755449392648650f + y * -0.3094947987824562f + z * +0.2386200725428088f + w * -0.2303379633118088f + u * +0.1687924564004422f + v * -0.0239773671533026f + m * -0.0167628366708356f; }

    static float rotateM7D(float x, float y, float z, float w, float u, float v, float m){ return x * +0.4820384791758567f + y * -0.4914996236160800f + z * +0.4837833759906052f + w * -0.4381443982669666f + u * +0.3117477166617179f + v * -0.0641025039100050f + m * -0.0491357938317362f; }

    /**
     * Allows serializing arbitrary INoise objects to Strings and deserializing them back if the type is known.
     * You typically use this via {@link #serialize(INoise)} and {@link #deserialize(String)}.
     * There are other methods, like {@link #copyTags()}, to get the String tags used to register INoise types by name,
     * or {@link #copyNoises()} to get all the INoise types this has registered.
     */
    class Serializer {
        /**
         * Not instantiable.
         */
        private Serializer() {
        }

        private static final ObjectObjectMap<String, INoise> NOISE_BY_TAG = new ObjectObjectMap<>(16);

        /**
         * Given a (typically freshly-constructed and never-reused) INoise, this registers that instance by its
         * {@link INoise#getTag()} in a Map, so that this type of INoise can be deserialized correctly by
         * {@link #deserialize(String)}. The INoise type must implement {@link INoise#getTag()},
         * {@link INoise#stringSerialize()}, {@link INoise#stringDeserialize(String)}, and {@link INoise#copy()}.
         *
         * @param noise a (typically freshly-constructed) INoise that should never be reused elsewhere
         */
        public static void register(INoise noise) {
            String tag = noise.getTag();
            if (!NOISE_BY_TAG.containsKey(tag))
                NOISE_BY_TAG.put(tag, noise);
            else
                System.err.println("When registering an INoise, a duplicate tag failed to register: " + tag);
        }

        static {
            register(new BadgerNoise());
            register(new BasicHashNoise());
            register(new BitNoise());
            register(new CellularNoise());
            register(new ConstantNoise());
            register(new CubicNoise());
            register(new CyclicNoise(1));
            register(new FlanNoise());
            register(new FoamNoise());
            register(new FoamplexNoise());
            register(new HighDimensionalValueNoise());
            register(new HoneyNoise());
            register(new HuskyNoise());
            register(new Noise());
            register(new OpenSimplex2());
            register(new OpenSimplex2Smooth());
            register(new PerfyNoise(1));
            register(new PerlinNoise());
            register(new PerlueNoise());
            register(new PhantomNoise());
            register(new PuffyNoise(1));
            register(new ShapedFoamNoise());
            register(new SimplexNoise());
            register(new SimplexNoiseHard());
            register(new SimplexNoiseScaled());
            register(new SnakeNoise());
            register(new SorbetNoise(1));
            register(new TaffyNoise());
            register(new ValueNoise());
            register(new VroomNoise());
            register(new WhiteNoise());

            register(new DualMutantNoiseWrapper());
            register(new MutantNoiseWrapper());
            register(new NoiseAdjustment());
            register(new NoiseCombiner());
            register(new NoiseOffset());
            register(new NoiseSelector());
            register(new NoiseWrapper());
            register(new NoiseWrapperDetailed());
            register(new RadialNoiseWrapper());
        }

        /**
         * Gets a copy of the INoise registered with the given tag, or null if this has nothing registered for the
         * given tag.
         *
         * @param tag a non-null String that could be used as a tag for an INoise registered with this class
         * @return a new copy of the corresponding INoise, or null if none was found
         */
        public static INoise get(String tag) {
            INoise r = NOISE_BY_TAG.get(tag);
            if (r == null) return null;
            return r.copy();
        }

        /**
         * Given an INoise that implements {@link #stringSerialize()} and {@link #getTag()}, this produces a
         * serialized String that stores the exact state of the INoise. This serialized String can be read back in by
         * {@link #deserialize(String)}.
         * <br>
         * This is preferred over calling {@link #stringSerialize()} on its own, because it prepends the
         * {@link #getTag()} to allow {@link #deserialize(String)} to load it back regardless of implementation.
         * If you know only one INoise class will be used, you can use its {@link #stringSerialize()} and its
         * {@link #stringDeserialize(String)} methods to save and restore that single class.
         *
         * @param noise an INoise that implements {@link #stringSerialize()} and {@link #getTag()}
         * @return a String that can be read back in by {@link #deserialize(String)}
         */
        public static String serialize(INoise noise) {
            return noise.getTag() + noise.stringSerialize();
        }

        /**
         * Given a String produced by calling {@link #serialize(INoise)} on any registered implementation
         * (as with {@link #register(INoise)}), this reads in the deserialized data and returns a new INoise
         * of the appropriate type. This relies on the {@link INoise#getTag() tag} of the type being registered at
         * deserialization time, though it doesn't actually need to be registered at serialization time. This cannot
         * read back the direct output of {@link INoise#stringSerialize()}; it needs the tag prepended by
         * {@link #serialize(INoise)} to work.
         * <br>
         * This is preferred over calling {@link #stringDeserialize(String)} if the implementation of the serialized
         * INoise is not known. This will return an INoise with the correct implementation, though the compile-time
         * type will still be INoise and not anything more specific.
         *
         * @param data serialized String data probably produced by {@link #serialize(INoise)}
         * @return a new INoise with the appropriate type internally, using the state from data
         */
        public static INoise deserialize(String data) {
            int idx = data.indexOf('`');
            if (idx == -1)
                throw new IllegalArgumentException("String given cannot represent a valid INoise.");
            String tagData = data.substring(0, idx);
            INoise root = NOISE_BY_TAG.get(tagData);
            if (root == null)
                throw new RuntimeException("Tag: '" + tagData + "' in given data: '" + data + "' is invalid or unknown.");
            return root.copy().stringDeserialize(data.substring(idx));
        }
        /**
         * Creates an unordered Set of all String tags for INoise types Serializer knows, and returns it.
         * A tag can be used with {@link #get(String)} to retrieve the corresponding INoise.
         * @return an ObjectSet of all String tags for INoise types this knows
         */
        public static ObjectSet<String> copyTags() {
            return new ObjectSet<>(NOISE_BY_TAG.keySet());
        }

        /**
         * Returns a List (in no particular order) of copies of the INoise "prototype" objects this uses during
         * deserialization. Each INoise copy is seeded with {@code -1L} before it is put in the List.
         * This includes wrapper types such as {@link NoiseWrapper}, using their default INoise and other settings
         * when retrieved.
         * @return an ObjectList of copies of the INoise instances this knows
         */
        public static ObjectList<INoise> copyNoises() {
            ObjectList<INoise> list = new ObjectList<>(NOISE_BY_TAG.size());
            for(INoise e : NOISE_BY_TAG.values()){
                INoise r = e.copy();
                r.setSeed(-1L);
                list.add(r);
            }
            return list;
        }
    }
}
