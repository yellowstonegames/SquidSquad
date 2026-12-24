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

import com.github.tommyettinger.crux.PointN;
import com.github.tommyettinger.digital.Interpolations;

/**
 * Groups functionality common to points with int components, in any dimension.
 *
 * @param <P> should be the subclassing type itself
 * @param <R> should be a wildcard-generic type for a sub-interface of {@link PointN}, such as {@code Point3<?>}
 */
public interface PointNInt<P extends PointNInt<P, R>, R extends PointN<?>> extends com.github.tommyettinger.crux.PointNInt<P, R> {
    @Override
    default boolean floatingPoint() {
        return false;
    }
    /**
     * Gets the component at the specified index.
     * Kotlin-compatible using square-bracket indexing.
     * @param index which component to get, in order
     * @return the component
     */
    int get (int index);

    /**
     * Sets the component at the specified index to the specified value.
     * @param index which component to set, in order
     * @param value the value to assign at index
     * @return this, for chaining
     */
    P setAt(int index, int value);

    /**
     * Linear-interpolates from this point toward target, moving a distance proportional to alpha and changing this
     * point in-place if possible. If this point is not {@link #mutable()}, this will return a new or pooled point.
     * The alpha is expected to be in the 0 to 1 range, inclusive.
     * @param target any point with the same dimension to move toward
     * @param alpha between 0 and 1, inclusive
     * @return this point after modifications, if possible, or a new PointNInt if this is immutable
     */
    P lerp(R target, float alpha);

    /**
     * Calls {@link #lerp(PointN, float)} with the alpha determined by the given {@code interpolation}.
     * Simply returns {@code lerp(target, interpolation.apply(alpha))} .
     * @param target any point with the same dimension to move toward
     * @param alpha between 0 and 1, inclusive
     * @param interpolation an Interpolator from digital, such as {@link Interpolations#smooth}
     * @return this point after modifications, if possible, or a new PointNInt if this is immutable
     */
    default P interpolate(R target, float alpha, Interpolations.Interpolator interpolation) {
        return lerp(target, interpolation.apply(alpha));
    }

    /**
     * Produces a String that describes the contents of this point.
     * The output format for this must be readable by {@link #fromString(String)}.
     * This should wrap output in parentheses and separate components with commas.
     *
     * @return a String form of this point, in parentheses, with components separated by commas.
     */
    String toString();

    /**
     * Sets this point to the value represented by the specified string according to the format of {@link #toString()}.
     *
     * @param s the string.
     * @return this point for chaining
     */
    P fromString (String s);

    /** Sets this point to the value represented by the specified string according to the format of
     * {@link #toString()}. Only reads the portion of s between start, inclusive, and end, exclusive.
     *
     * @param s the string.
     * @param start the first index to read from s, inclusive
     * @param end the last index to read from s, exclusive
     * @return this point for chaining
     */
    P fromString (String s, int start, int end);
}
