/*
 * Copyright (c) 2026; see AUTHORS file.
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

import com.github.tommyettinger.digital.RoughMath;
import com.github.tommyettinger.digital.TrigTools;
import com.github.tommyettinger.ds.ObjectObjectOrderedMap;
import com.github.tommyettinger.function.FloatFloatToFloatBiFunction;

/**
 * Provides predefined {@link Combiner} constants and ways to generate {@link FloatFloatToFloatBiFunction} instances, as
 * well as acting as the registry for known Combiner values so that they can be looked up by name.
 */
@SuppressWarnings("Convert2MethodRef")
public final class Combiners {
    /**
     * No need to instantiate.
     */
    private Combiners() {
    }

    private static final ObjectObjectOrderedMap<String, Combiner> REGISTRY = new ObjectObjectOrderedMap<>(128);

    /**
     * Looks up the given {@code tag} in a registry of Combiners, and if there exists one with that name, returns
     * it. Otherwise, this returns null.
     * @param tag a tag used to register a Combiner here
     * @return the Combiner registered with the given tag, or null if none exists for that tag
     */
    public static Combiner get(String tag) {
        return REGISTRY.get(tag);
    }

    /**
     * Looks up the given {@code tag} in a registry of Combiners, and if there exists one with that name, returns
     * it. Otherwise, this returns {@code defaultValue}.
     * @param tag a tag used to register a Combiner here
     * @param defaultValue the default Combiner to use if the tag is not registered
     * @return the Combiner registered with the given tag, or {@code defaultValue} if none exists for that tag
     */
    public static Combiner getOrDefault(String tag, Combiner defaultValue) {
        return REGISTRY.getOrDefault(tag, defaultValue);
    }

    /**
     * Allocates a new String array, fills it with every tag registered for a Combiner, and returns that array.
     * @return an array containing every String tag registered for a Combiner
     */
    public static String[] getTagArray() {
        return REGISTRY.keySet().toArray(new String[0]);
    }

    /**
     * Allocates a new Combiner array, fills it with every registered Combiner, and returns that array.
     * @return an array containing every Combiner registered
     */
    public static Combiner[] getCombinerArray() {
        return REGISTRY.values().toArray(new Combiner[0]);
    }

    /**
     * A simple wrapper around an {@link FloatFloatToFloatBiFunction} so it is associated with a String {@link #tag}.
     * This also implements FloatFloatToFloatBiFunction. Creating a Combiner registers it in {@link Combiners}.
     */
    public static class Combiner implements FloatFloatToFloatBiFunction {
        /**
         * A unique String that identifies this object.
         * @see #getTag()
         */
        public final String tag;
        /**
         * The FloatFloatToFloatBiFunction this actually uses to do its math work.
         * @see #getFn()
         */
        public final FloatFloatToFloatBiFunction fn;

        /**
         * Calls {@link #Combiner(String, FloatFloatToFloatBiFunction)} with {@code "add"} and {@link #addFunction}.
         * Because {@link #add} is already registered with that tag and function, this isn't very useful.
         */
        public Combiner() {
            this("add", addFunction);
        }

        /**
         * Creates an Combiner that will use the given {@code fn} and registers it with the given tag. The tag must
         * be unique; if {@link Combiners#get(String)} returns a non-null value when looking up the given tag, then
         * if you create an Combiner with that tag, the existing value will be overwritten.
         * @param tag a unique String that can be used as a key to access this with {@link Combiners#get(String)}
         * @param fn an {@link FloatFloatToFloatBiFunction} to wrap
         */
        public Combiner(String tag, FloatFloatToFloatBiFunction fn) {
            this.tag = tag;
            this.fn = fn;
            REGISTRY.put(tag, this);
        }

        @Override
        public float applyAsFloat(float first, float second) {
            return fn.applyAsFloat(first, second);
        }

        /**
         * Gets the tag for this Combiner, which is a unique String that identifies this object. If another
         * Combiner tries to use the same tag, this Combiner will be un-registered and will no longer be
         * returnable from {@link #get(String)}.
         * @return the tag String
         */
        public String getTag() {
            return tag;
        }

        /**
         * Gets the FloatFloatToFloatBiFunction this actually uses to do its math work.
         *
         * @return the FloatFloatToFloatBiFunction this uses
         */
        public FloatFloatToFloatBiFunction getFn() {
            return fn;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;

            Combiner that = (Combiner) o;

            return tag.equals(that.tag);
        }

        @Override
        public int hashCode() {
            return tag.hashCode();
        }

        @Override
        public String toString() {
            return tag;
        }
    }

    /**
     * Adds its arguments and returns them, without further changes.
     */
    public static final FloatFloatToFloatBiFunction addFunction = (a, b) -> a + b;
    /**
     * Plain addition of the two arguments.
     */
    public static final Combiner add = new Combiner("add", addFunction);
    /**
     * Subtracts second from first and returns that, without further changes.
     */
    public static final FloatFloatToFloatBiFunction subtractFunction = (a, b) -> a - b;
    /**
     * Plain subtraction of the two arguments.
     */
    public static final Combiner subtract = new Combiner("subtract", subtractFunction);
    /**
     * Adds its arguments and clamps that if it exceeds the -1 to 1 range.
     */
    public static final FloatFloatToFloatBiFunction addClampedFunction = (a, b) -> Math.min(Math.max(a + b, -1), 1);
    /**
     * Adds its arguments and clamps them if they exceed the -1 to 1 range.
     */
    public static final Combiner addClamped = new Combiner("addClamped", addClampedFunction);
    /**
     * Subtracts second from first and clamps that if it exceeds the -1 to 1 range.
     */
    public static final FloatFloatToFloatBiFunction subtractClampedFunction = (a, b) -> Math.min(Math.max(a - b, -1), 1);
    /**
     * Subtracts second from first and clamps that if it exceeds the -1 to 1 range.
     */
    public static final Combiner subtractClamped = new Combiner("subtractClamped", subtractClampedFunction);

    /**
     * Averages the two arguments. Just adds first and second, then multiplies by 0.5f .
     */
    public static final Combiner average = new Combiner("average", (a, b) -> (a + b) * 0.5f);
    /**
     * Like {@link #average}, but subtracts instead of adding.
     * Subtracts second from first, then multiplies by 0.5f .
     */
    public static final Combiner halfSubtract = new Combiner("halfSubtract", (a, b) -> (a - b) * 0.5f);

    /**
     * Returns the minimum of the two arguments.
     */
    public static final FloatFloatToFloatBiFunction minFunction = (a, b) -> Math.min(a, b);
    /**
     * Returns the minimum of the two arguments.
     * @see #smoothMinUnit1 a smooth variant on min()
     * @see #logSumExp_1 another smooth variant on min()
     */
    public static final Combiner min = new Combiner("min", minFunction);

    /**
     * Returns the maximum of the two arguments.
     */
    public static final FloatFloatToFloatBiFunction maxFunction = (a, b) -> Math.max(a, b);
    /**
     * Returns the maximum of the two arguments.
     * @see #smoothMaxUnit1 a smooth variant on max()
     * @see #logSumExp1 another smooth variant on max()
     */
    public static final Combiner max = new Combiner("max", maxFunction);

    /**
     * Returns {@code (x * y)}. The sign this produces is less predictable than for a Combiner like add or average.
     */
    public static final Combiner mul = new Combiner("mul", (x, y) -> x * y);
    /**
     * Returns {@code (x * 0.5f + 0.5f) * y}. This has a range of -1 to 1, inclusive. This uses x to shrink y.
     */
    public static final Combiner mulRemappedX = new Combiner("mulRemappedX", (x, y) -> (x * 0.5f + 0.5f) * y);
    /**
     * Returns {@code x * (y * 0.5f + 0.5f)}. This has a range of -1 to 1, inclusive. This uses y to shrink x.
     */
    public static final Combiner mulRemappedY = new Combiner("mulRemappedY", (x, y) -> x * (y * 0.5f + 0.5f));
    /**
     * Returns {@code (x * 0.5f + 0.5f) * (y * 0.5f + 0.5f)}. This has a range of 0 to 1, inclusive.
     */
    public static final Combiner mulRemappedXY = new Combiner("mulRemappedXY", (x, y) -> (x * 0.5f + 0.5f) * (y * 0.5f + 0.5f));
    /**
     * Returns {@code ((x * 0.5f + 0.5f) * (y * 0.5f + 0.5f) - 0.5f) * 2f}. This has a range of -1 to 1, inclusive.
     */
    public static final Combiner mulRemappedXYExpandedOut = new Combiner("mulRemappedXYExpandedOut", (x, y) -> ((x * 0.5f + 0.5f) * (y * 0.5f + 0.5f) - 0.5f) * 2f);

    /**
     * Returns {@code Math.pow(x, y)}. In most cases this cannot be assumed to return usable results.
     * If x is negative, raising it to a y value like 0.5 doesn't produce a real number.
     */
    public static final Combiner pow = new Combiner("pow", (x, y) -> (float)Math.pow(x, y));
    /**
     * Returns {@code Math.pow(x * 0.5f + 0.5f, y)}. This has a range of 0 to 1, inclusive.
     */
    public static final Combiner powRemappedX = new Combiner("powRemappedX", (x, y) -> (float)Math.pow(x * 0.5f + 0.5f, y));
    /**
     * Returns {@code Math.pow(x * 0.5f + 0.5f, y * 0.5f + 0.5f)}. This has a range of 0 to 1, inclusive.
     */
    public static final Combiner powRemappedXY = new Combiner("powRemappedXY", (x, y) -> (float)Math.pow(x * 0.5f + 0.5f, y * 0.5f + 0.5f));
    /**
     * Returns {@code (Math.pow(x * 0.5f + 0.5f, y) - 0.5f) * 2f)}. This has a range of -1 to 1, inclusive.
     */
    public static final Combiner powRemappedXExpandedOut = new Combiner("powRemappedXExpandedOut", (x, y) -> ((float)Math.pow(x * 0.5f + 0.5f, y) - 0.5f) * 2f);
    /**
     * Returns {@code (Math.pow(x * 0.5f + 0.5f, y * 0.5f + 0.5f) - 0.5f) * 2f)}. This has a range of -1 to 1, inclusive.
     */
    public static final Combiner powRemappedXYExpandedOut = new Combiner("powRemappedXYExpandedOut", (x, y) -> ((float)Math.pow(x * 0.5f + 0.5f, y * 0.5f + 0.5f) - 0.5f) * 2f);

    /**
     * Range is from -1 to 1, but can only gradually approach -1, while this returns 1 when x and y are both 0.
     */
    public static final Combiner gaussian = new Combiner("gaussian", (x, y) -> 2 * RoughMath.expRough(-x * x - y * y) - 1);
    /**
     * Range is from -1 to 1; this returns -1 when x and y are both 0, and returns 1 when both x and y are 1 or -1.
     */
    public static final Combiner parabola = new Combiner("parabola", (x, y) -> (x * x + y * y) - 1);
    /**
     * Range is from -1 to 1; this returns 1 when x or y is 0, and returns -1 when both x and y are 1 or -1.
     */
    public static final Combiner cosine = new Combiner("cosine", (x, y) -> TrigTools.cosSmootherTurns(x * y * 0.5f));

    /**
     * A <a href="https://en.wikipedia.org/wiki/Smooth_maximum#LogSumExp">smooth max</a> function, LogSumExp
     * with alpha equal to 1.0 .
     */
    public static final Combiner logSumExp1 = new Combiner("logSumExp1.0", (x, y) -> RoughMath.logRough(RoughMath.expRough(x) + RoughMath.expRough(y)));
    /**
     * A <a href="https://en.wikipedia.org/wiki/Smooth_maximum#LogSumExp">smooth min</a> function, LogSumExp
     * with alpha equal to -1.0 .
     */
    public static final Combiner logSumExp_1 = new Combiner("logSumExp-1.0", (x, y) -> -RoughMath.logRough(RoughMath.expRough(-x) + RoughMath.expRough(-y)));
    /**
     * Produces a <a href="https://en.wikipedia.org/wiki/Smooth_maximum#LogSumExp">smooth max</a> function
     * using LogSumExp with the given alpha. If alpha is negative, this acts as a smooth minimum.
     * There are existing constants for the cases where alpha is 1, {@link #logSumExp1} and -1, {@link #logSumExp_1}.
     * If {@code alpha} has already been registered, this returns the existing Combiner that matches it. Otherwise,
     * this registers a new Combiner using the name {@code "logSumExp" + alpha} .
     *
     * @param alpha the alpha (or t) parameter for logSumExp, which may be negative to get a smooth min or positive for a smooth max
     * @return a Combiner with the same alpha, if one already exists, or a new Combiner registered with the given alpha
     */
    public static Combiner logSumExp(final float alpha){
        final String name = "logSumExp" + alpha;
        Combiner existing = Combiners.get(name);
        if(existing != null) return existing;
        return new Combiner(name, (x, y) -> RoughMath.logRough(RoughMath.expRough(alpha * x) + RoughMath.expRough(alpha * y)) / alpha);
    }

    /**
     * A <a href="https://en.wikipedia.org/wiki/Smooth_maximum#Smooth_maximum_unit">smooth max</a> function,
     * SmoothMaxUnit with epsilon equal to 1.0 .
     */
    public static final Combiner smoothMaxUnit1 = new Combiner("smoothMaxUnit1.0", (x, y) -> ((float)Math.sqrt((x - y) * (x - y) + 1f) + x + y) * 0.5f);
    /**
     * Produces a <a href="https://en.wikipedia.org/wiki/Smooth_maximum#Smooth_maximum_unit">smooth max</a> function
     * using SmoothMaxUnit with the given epsilon. The epsilon must be non-negative.
     * There is an existing constant for the case where epsilon is 1, {@link #smoothMaxUnit1}.
     * If {@code epsilon} has already been registered, this returns the existing Combiner that matches it. Otherwise,
     * this registers a new Combiner using the name {@code "smoothMaxUnit" + epsilon} .
     *
     * @param epsilon must be non-negative; if 0, this will be equivalent to {@link Math#max(float, float)}
     * @return a Combiner with the same epsilon, if one already exists, or a new Combiner registered with the given epsilon
     */
    public static Combiner smoothMaxUnit(final float epsilon) {
        if (epsilon >= 0f) {
            final String name = "smoothMaxUnit" + epsilon;
            Combiner existing = Combiners.get(name);
            if (existing != null) return existing;
            return new Combiner(name, (x, y) -> ((float) Math.sqrt((x - y) * (x - y) + epsilon) + x + y) * 0.5f);
        }
        throw new IllegalArgumentException("The given epsilon must be non-negative; it was " + epsilon);
    }

    /**
     * A <a href="https://en.wikipedia.org/wiki/Smooth_maximum#Smooth_maximum_unit">smooth min</a> function,
     * SmoothMaxUnit with epsilon equal to 1.0 and everything negated so it gets the min, rather than max.
     */
    public static final Combiner smoothMinUnit1 = new Combiner("smoothMinUnit1.0", (x, y) -> ((float)Math.sqrt((x - y) * (x - y) + 1f) - x - y) * -0.5f);
    /**
     * Produces a <a href="https://en.wikipedia.org/wiki/Smooth_maximum#Smooth_maximum_unit">smooth min</a> function
     * using SmoothMaxUnit with the given epsilon and everything negated so it gets the min, rather than max.
     * The epsilon must be non-negative.
     * There is an existing constant for the case where epsilon is 1, {@link #smoothMinUnit1}.
     * If {@code epsilon} has already been registered, this returns the existing Combiner that matches it. Otherwise,
     * this registers a new Combiner using the name {@code "smoothMinUnit" + epsilon} .
     *
     * @param epsilon must be non-negative; if 0, this will be equivalent to {@link Math#min(float, float)}
     * @return a Combiner with the same epsilon, if one already exists, or a new Combiner registered with the given epsilon
     */
    public static Combiner smoothMinUnit(final float epsilon) {
        if (epsilon >= 0f) {
            final String name = "smoothMinUnit" + epsilon;
            Combiner existing = Combiners.get(name);
            if (existing != null) return existing;
            return new Combiner(name, (x, y) -> ((float) Math.sqrt((x - y) * (x - y) + epsilon) - x - y) * -0.5f);
        }
        throw new IllegalArgumentException("The given epsilon must be non-negative; it was " + epsilon);
    }

    /**
     * Produces a Combiner that returns the negative result of {@code other}.
     * That is, when other would produce 1f, this Combiner will produce -1f. When other would produce -0.4f, this
     * will produce 0.4f, and so on.
     * If {@code other} already has a registered negative, this returns the existing Combiner that matches it.
     * Otherwise, this registers a new Combiner using the name {@code "-" + other.tag} .
     *
     * @param other a non-null existing Combiner
     * @return a Combiner that returns the negative result of other, registered if it doesn't already exist
     */
    public static Combiner negate(final Combiner other){
        final String name = "-" + other.tag;
        Combiner existing = Combiners.get(name);
        if(existing != null) return existing;
        return new Combiner(name, (x, y) -> -other.applyAsFloat(x, y));
    }
}
