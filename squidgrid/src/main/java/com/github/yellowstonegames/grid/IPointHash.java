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

    /**
     * Allows serializing arbitrary IPointHash objects to Strings and deserializing them back if the type is known.
     * You typically use this via {@link #serialize(IPointHash)} and {@link #deserialize(String)}.
     * There are other methods, like {@link #copyTags()}, to get the String tags used to register IPointHash types by
     * name, or {@link #copyPointHashes()} to get all the IPointHash types this has registered.
     */
    final class Serializer {
        /**
         * Not instantiable.
         */
        private Serializer() {
        }

        private static final ObjectObjectMap<String, IPointHash> HASH_BY_TAG = new ObjectObjectMap<>(16);

        /**
         * Given a (typically freshly-constructed and never-reused) IPointHash, this registers that instance by its
         * {@link IPointHash#getTag()} in a Map, so that this type of IPointHash can be deserialized correctly by
         * {@link #deserialize(String)}.
         *
         * @param hash a (typically freshly-constructed) IPointHash that should never be reused elsewhere
         */
        public static void register(IPointHash hash) {
            String tag = hash.getTag();
            if (!HASH_BY_TAG.containsKey(tag))
                HASH_BY_TAG.put(tag, hash);
            else
                System.err.println("When registering an IPointHash, a duplicate tag failed to register: " + tag);
        }

        static {
            register(new IntPointHash(1));
            register(new LongPointHash(1));
            register(new KnownSizePointHash(1, 8));
            register(new FlawedPointHash.RugHash(1));
            register(new FlawedPointHash.CubeHash(1, 8));
            register(new FlawedPointHash.SquishedCubeHash(1, 8));
            register(new FlawedPointHash.QuiltHash(1, 8));
            register(new FlawedPointHash.FlowerHash(1));
            register(new FlawedPointHash.FNVHash(1));
            register(new FlawedPointHash.LowLeaningHash(1));
        }

        /**
         * Gets a copy of the IPointHash registered with the given tag, or null if this has nothing registered for the
         * given tag.
         *
         * @param tag a non-null String that could be used as a tag for an IPointHash registered with this class
         * @return a new copy of the corresponding IPointHash, or null if none was found
         */
        public static IPointHash get(String tag) {
            IPointHash r = HASH_BY_TAG.get(tag);
            if (r == null) return null;
            return r.copy();
        }

        /**
         * Given an IPointHash instance, this produces a serialized String that stores the exact state of the
         * IPointHash. This serialized String can be read back in by {@link #deserialize(String)}.
         * <br>
         * This is preferred over calling {@link #stringSerialize()} on its own, because it prepends the
         * {@link #getTag()} to allow {@link #deserialize(String)} to load it back regardless of implementation.
         * If you know only one IPointHash class will be used, you can use its {@link #stringSerialize()} and its
         * {@link #stringDeserialize(String)} methods to save and restore that single class.
         *
         * @param hash an IPointHash instance
         * @return a String that can be read back in by {@link #deserialize(String)}
         */
        public static String serialize(IPointHash hash) {
            return hash.getTag() + hash.stringSerialize();
        }

        /**
         * Given a String produced by calling {@link #serialize(IPointHash)} on any registered implementation
         * (as with {@link #register(IPointHash)}), this reads in the deserialized data and returns a new IPointHash
         * of the appropriate type. This relies on the {@link IPointHash#getTag() tag} of the type being registered at
         * deserialization time, though it doesn't actually need to be registered at serialization time. This cannot
         * read back the direct output of {@link IPointHash#stringSerialize()}; it needs the tag prepended by
         * {@link #serialize(IPointHash)} to work.
         * <br>
         * This is preferred over calling {@link #stringDeserialize(String)} if the implementation of the serialized
         * IPointHash is not known. This will return an IPointHash with the correct implementation, though the compile-time
         * type will still be IPointHash and not anything more specific.
         *
         * @param data serialized String data probably produced by {@link #serialize(IPointHash)}
         * @return a new IPointHash with the appropriate type internally, using the state from data
         */
        public static IPointHash deserialize(String data) {
            int idx = data.indexOf('`');
            if (idx == -1) idx = data.length();
            String tagData = data.substring(0, idx);
            IPointHash root = HASH_BY_TAG.get(tagData);
            if (root == null)
                throw new RuntimeException("Tag: '" + tagData + "' in given data: '" + data + "' is invalid or unknown.");
            return root.copy().stringDeserialize(data.substring(idx));
        }
        /**
         * Creates an unordered Set of all String tags for IPointHash types Serializer knows, and returns it.
         * A tag can be used with {@link #get(String)} to retrieve the corresponding IPointHash.
         * @return an ObjectSet of all String tags for IPointHash types this knows
         */
        public static ObjectSet<String> copyTags() {
            return new ObjectSet<>(HASH_BY_TAG.keySet());
        }

        /**
         * Returns a List (in no particular order) of copies of the IPointHash "prototype" objects this uses during
         * deserialization. Each IPointHash copy has {@code setState(0)} called before it is put in the List.
         *
         * @return an ObjectList of copies of the IPointHash instances this knows
         */
        public static ObjectList<IPointHash> copyPointHashes() {
            ObjectList<IPointHash> list = new ObjectList<>(HASH_BY_TAG.size());
            for(IPointHash e : HASH_BY_TAG.values()){
                IPointHash r = e.copy();
                r.setState(0);
                list.add(r);
            }
            return list;
        }

    }
}
