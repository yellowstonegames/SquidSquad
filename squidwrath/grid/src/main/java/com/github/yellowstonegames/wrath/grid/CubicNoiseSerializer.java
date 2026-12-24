/*
 * Copyright (c) 2024-2026; see AUTHORS file.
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

package com.github.yellowstonegames.wrath.grid;

import com.github.yellowstonegames.grid.CubicNoise;
import com.github.yellowstonegames.grid.IPointHash;
import org.apache.fory.Fory;
import org.apache.fory.config.Config;
import org.apache.fory.context.ReadContext;
import org.apache.fory.context.WriteContext;
import org.apache.fory.serializer.Serializer;

public class CubicNoiseSerializer extends Serializer<CubicNoise> {
    public CubicNoiseSerializer(Fory fory) {
        super(fory.getConfig(), CubicNoise.class);
    }
    public CubicNoiseSerializer(Config fory) {
        super(fory, CubicNoise.class);
    }

    @Override
    public void write(WriteContext output, CubicNoise value) {
        output.writeInt32(value.seed);
        output.writeString(IPointHash.Serializer.serialize(value.pointHash));
        output.writeFloat32(value.sharpness);
    }

    @Override
    public CubicNoise read(ReadContext input) {
        return new CubicNoise(input.readInt32(), IPointHash.Serializer.deserialize(input.readString()), input.readFloat32());
    }
}
