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

package com.github.yellowstonegames.freeze.grid;

import com.esotericsoftware.kryo.Kryo;
import com.esotericsoftware.kryo.Serializer;
import com.esotericsoftware.kryo.io.Input;
import com.esotericsoftware.kryo.io.Output;
import com.github.yellowstonegames.grid.CubicNoise;
import com.github.yellowstonegames.grid.IPointHash;

/**
 * Serializer for {@link CubicNoise}; doesn't need anything else registered.
 */
public class CubicNoiseSerializer extends Serializer<CubicNoise> {
    public CubicNoiseSerializer() {
        setImmutable(false);
        setAcceptsNull(false);
    }

    @Override
    public void write(final Kryo kryo, final Output output, final CubicNoise data) {
        output.writeInt(data.seed);
        output.writeString(IPointHash.Serializer.serialize(data.pointHash));
        output.writeFloat(data.sharpness);
    }

    @Override
    public CubicNoise read(final Kryo kryo, final Input input, final Class<? extends CubicNoise> dataClass) {
        return new CubicNoise(input.readInt(), IPointHash.Serializer.deserialize(input.readString()), input.readFloat());
    }

    @Override
    public CubicNoise copy(Kryo kryo, CubicNoise original) {
        return new CubicNoise(original.seed, original.pointHash, original.sharpness);
    }
}
