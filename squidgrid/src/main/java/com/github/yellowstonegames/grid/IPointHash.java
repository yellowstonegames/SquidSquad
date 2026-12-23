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

import com.github.tommyettinger.ds.ObjectObjectMap;
import com.github.yellowstonegames.core.annotations.GwtIncompatible;

import java.io.IOException;
import java.io.ObjectInput;
import java.io.ObjectOutput;

/**
 * An interface for "point hashes", that is, functions that produce usually-unique integer results given multiple
 * integer inputs. The hash functions this guarantees an implementor will provide all take int inputs and return an int.
 * Implementors must have a {@link #setState(long)} function, but it doesn't have to do anything if the
 * algorithm doesn't support a state; similarly, {@link #hashWithState(int, int, int)} can return the same thing as
 * {@link #hash(int, int)} if states aren't supported. If states are supported, then calling {@link #hash(int, int)}
 * while the state is, for example, 42 should be the same as calling {@link #hashWithState(int, int, int)} with a state
 * parameter of 42 (regardless of what the state actually is in the implementor).
 */
public interface IPointHash {
    String getTag();
    void setState(int state);
    void setState(long state);
    int hash(int x, int y);
    int hash(int x, int y, int z);
    int hash(int x, int y, int z, int w);
    int hash(int x, int y, int z, int w, int u);
    int hash(int x, int y, int z, int w, int u, int v);
    int hashWithState(int x, int y, int state);
    int hashWithState(int x, int y, int z, int state);
    int hashWithState(int x, int y, int z, int w, int state);
    int hashWithState(int x, int y, int z, int w, int u, int state);
    int hashWithState(int x, int y, int z, int w, int u, int v, int state);
    int hashWithState(int x, int y, int z, int w, int u, int v, int m, int state);
    int hashWithState(int x, int y, long state);
    int hashWithState(int x, int y, int z, long state);
    int hashWithState(int x, int y, int z, int w, long state);
    int hashWithState(int x, int y, int z, int w, int u, long state);
    int hashWithState(int x, int y, int z, int w, int u, int v, long state);
    int hashWithState(int x, int y, int z, int w, int u, int v, int m, long state);

    /**
     * Produces a String that describes everything needed to recreate this IPointHash in full. This String can be read back
     * in by {@link #stringDeserialize(String)} to reassign the described state to another IPointHash. The syntax here
     * should always start and end with the {@code `} character, which is used by
     * {@link #stringDeserialize(String)} to identify the portion of a String that can be read back. The
     * {@code `} character should not be otherwise used unless to serialize another IPointHash that this uses.
     * <br>
     * If you use {@link com.github.tommyettinger.digital.Base} to produce String representations for numeric fields
     * in an IPointHash, {@link com.github.tommyettinger.digital.Base#BASE10} is strongly recommended; in most cases, you
     * can just use string concatenation with the fields separated by the tilde character, {@code "~"}. For printing
     * a float {@code field} with Base to a StringBuilder {@code sb}, use {@code Base.BASE10.appendGeneral(sb, field)}.
     *
     * @return a String that describes this IPointHash for serialization
     */
    String stringSerialize();

    /**
     * Given a serialized String produced by {@link #stringSerialize()}, reassigns this IPointHash to have the described
     * state from the given String. The serialized String must have been produced by the same class as this object is.
     * <br>
     * Any class that implements {@link #stringSerialize()} should also implement this method in a compatible way. Using
     * base-10 is expected for most uses. Using {@code Base.BASE10.readFloat(data, start, end)} may be useful to parse
     * only the part of data between start and end.
     *
     * @param data a serialized String, typically produced by {@link #stringSerialize()}
     * @return this IPointHash, after being modified (if possible)
     */
    IPointHash stringDeserialize(String data);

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
     * Creates a copy of this IPointHash, which should be a deep copy for any mutable state but can be shallow for immutable
     * types such as functions. This almost always just calls a copy constructor.
     *
     * @return a copy of this IPointHash
     */
    IPointHash copy();

    /**
     * A convenience abstract class to implement IPointHash when you have an int for state. Subclasses will need to
     * implement {@link #hashWithState(int, int, int)},  {@link #hashWithState(int, int, int, int)},
     * {@link #hashWithState(int, int, int, int, int)}, and  {@link #hashWithState(int, int, int, int, int, int, int)}.
     * They can optionally override {@link IPointHash#setState(long)}, and can at their discretion provide an accessor for the
     * protected int {@link #state}.
     */
    abstract class IntImpl implements IPointHash {
        protected int state = 42;
        public IntImpl(){
            setState(42);
        }
        public IntImpl(int state){
            setState(state);
        }

        @Override
        public void setState(long state) {
            this.state = (int)state;
        }

        public void setState(int state) {
            this.state = state;
        }

        @Override
        public int hash(int x, int y) {
            return hashWithState(x, y, state);
        }

        @Override
        public int hash(int x, int y, int z) {
            return hashWithState(x, y, z, state);
        }

        @Override
        public int hash(int x, int y, int z, int w) {
            return hashWithState(x, y, z, w, state);
        }

        @Override
        public int hash(int x, int y, int z, int w, int u) {
            return hashWithState(x, y, z, w, u, state);
        }

        @Override
        public int hash(int x, int y, int z, int w, int u, int v) {
            return hashWithState(x, y, z, w, u, v, state);
        }
    }
    /**
     * A convenience abstract class to implement IPointHash when you have a long for state. Subclasses will need to
     * implement {@link #hashWithState(int, int, int)},  {@link #hashWithState(int, int, int, int)},
     * {@link #hashWithState(int, int, int, int, int)}, {@link #hashWithState(int, int, int, int, int, int)}, an
     * {@link #hashWithState(int, int, int, int, int, int, int)}.
     * They can optionally override {@link IPointHash#setState(long)} or {@link #setState(long)}, and can at their discretion
     * provide an accessor for the protected long {@link #state}.
     */
    abstract class LongImpl implements IPointHash {
        protected long state = 42;
        public LongImpl(){
            setState(42);
        }
        public LongImpl(int state){
            setState(state);
        }
        public LongImpl(long state){
            setState(state);
        }

        @Override
        public void setState(long state) {
            this.state = state;
        }

        public void setState(int state){
            this.state = state;
        }

        @Override
        public int hash(int x, int y) {
            return hashWithState(x, y, state);
        }

        @Override
        public int hash(int x, int y, int z) {
            return hashWithState(x, y, z, state);
        }

        @Override
        public int hash(int x, int y, int z, int w) {
            return hashWithState(x, y, z, w, state);
        }

        @Override
        public int hash(int x, int y, int z, int w, int u) {
            return hashWithState(x, y, z, w, u, state);
        }
        @Override
        public int hash(int x, int y, int z, int w, int u, int v) {
            return hashWithState(x, y, z, w, u, v, state);
        }
    }
}
