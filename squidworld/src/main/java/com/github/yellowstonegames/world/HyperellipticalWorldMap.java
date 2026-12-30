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

package com.github.yellowstonegames.world;

import com.github.tommyettinger.digital.*;
import com.github.tommyettinger.random.DistinctRandom;
import com.github.tommyettinger.random.FlowRandom;
import com.github.yellowstonegames.grid.*;

import java.util.Arrays;

/**
 * A concrete implementation of {@link WorldMapGenerator} that projects the world map onto a shape that resembles a
 * mix part-way between an ellipse and a rectangle. This is an equal-area projection, like EllipticalWorldMap, so effects that fill
 * areas on a map like PoliticalMapper will fill (almost) equally on any part of the map. This has less
 * distortion around all the edges than the other maps here, especially when comparing the North and South poles
 * with RoundSideWorldMap. This uses the
 * <a href="https://en.wikipedia.org/wiki/Tobler_hyperelliptical_projection">Tobler hyperelliptical projection</a>.
 * <br>
 * This is my (Tommy Ettinger's) personal favorite projection here, because it can be close enough to the familiar
 * rectangular map projections used in many atlases, while still keeping the poles as single points and minimizing most
 * kinds of shape distortion. Thank you, Waldo Tobler, RIP.
 * <br>
 * <a href="https://yellowstonegames.github.io/SquidLib/HyperellipseWorld.png">Example map</a>.
 */
public class HyperellipticalWorldMap extends WorldMapGenerator {
    protected static final float terrainFreq = 2.1f, terrainLayeredFreq = 0.9f, heatFreq = 1.9f, moistureFreq = 2.1f, otherFreq = 4.6f;
    //    protected static final float terrainFreq = 1.45f, terrainLayeredFreq = 2.6f, heatFreq = 2.1f, moistureFreq = 2.125f, otherFreq = 3.375f;
    protected float minHeat0 = Float.POSITIVE_INFINITY, maxHeat0 = Float.NEGATIVE_INFINITY,
            minHeat1 = Float.POSITIVE_INFINITY, maxHeat1 = Float.NEGATIVE_INFINITY,
            minWet0 = Float.POSITIVE_INFINITY, maxWet0 = Float.NEGATIVE_INFINITY;

    /**
     * Used as the base noise for terrain.
     * Normally, this is a NoiseWrapper that uses many more octaves than usual and
     * {@link NoiseWrapper#FBM} mode.
     */
    public NoiseWrapper terrain;
    /**
     * Used to offset terrain noise.
     * Normally, this is a NoiseWrapper that uses some more octaves than usual and
     * {@link NoiseWrapper#RIDGED_MULTI} mode.
     */
    public NoiseWrapper terrainRidged;
    /**
     * Used as the base noise for regional average heat/temperature.
     * Normally, this is a NoiseWrapper that uses some more octaves than usual and
     * {@link NoiseWrapper#FBM} mode.
     */
    public NoiseWrapper heat;
    /**
     * Used as the base noise for regional average moisture/precipitation.
     * Normally, this is a NoiseWrapper that uses fewer octaves than usual and
     * {@link NoiseWrapper#FBM} mode.
     */
    public NoiseWrapper moisture;
    /**
     * Used to offset regional heat and moisture maps.
     * Normally, this is a NoiseWrapper that uses some more octaves than usual and
     * {@link NoiseWrapper#RIDGED_MULTI} mode.
     */
    public NoiseWrapper climateRidged;
    /**
     * Typically a {@link NoiseOffset} that uses {@link #terrain} and {@link #terrainRidged} with scale 0.5f, but
     * this can be changed to any other INoise.
     */
    public INoise terrainCombined;
    /**
     * Typically a {@link NoiseOffset} that uses {@link #heat} and {@link #climateRidged} with scale 0.375f, but
     * this can be changed to any other INoise.
     */
    public INoise heatCombined;
    /**
     * Typically a {@link NoiseOffset} that uses {@link #moisture} and {@link #climateRidged} with scale 0.375f, but
     * this can be changed to any other INoise.
     */
    public INoise moistureCombined;

    public final float[][] xPositions,
            yPositions,
            zPositions;
    protected final int[] edges;
    public final float alpha, kappa, epsilon;
    private float[] buffer;


    /**
     * Constructs a concrete WorldMapGenerator for a map that can be used to display a projection of a globe onto an
     * ellipse without distortion of the sizes of features but with significant distortion of shape.
     * Always makes a 200x100 map.
     * Uses Noise as its noise generator, with 1f as the octave multiplier affecting detail.
     * If you were using {@link HyperellipticalWorldMap#HyperellipticalWorldMap(long, int, int, INoise, float)}, then this would be the
     * same as passing the parameters {@code 0x1337BABE1337D00DL, 200, 100, new Noise(DEFAULT_NOISE), 1f}.
     * <a href="http://yellowstonegames.github.io/SquidLib/HyperellipseWorld.png" >Example map, showing special shape</a>
     */
    public HyperellipticalWorldMap() {
        this(0x1337BABE1337D00DL, 200, 100, new Noise(DEFAULT_NOISE), 1f);
    }

    /**
     * Constructs a concrete WorldMapGenerator for a map that can be used to display a projection of a globe onto an
     * ellipse without distortion of the sizes of features but with significant distortion of shape.
     * Takes only the width/height of the map. The initial seed is set to the same large long
     * every time, and it's likely that you would set the seed when you call {@link #generate(long, long)}. The width and
     * height of the map cannot be changed after the fact, but you can zoom in.
     * Uses Noise as its noise generator, with 1f as the octave multiplier affecting detail.
     *
     * @param mapWidth  the width of the map(s) to generate; cannot be changed later
     * @param mapHeight the height of the map(s) to generate; cannot be changed later
     */
    public HyperellipticalWorldMap(int mapWidth, int mapHeight) {
        this(0x1337BABE1337D00DL, mapWidth, mapHeight, new Noise(DEFAULT_NOISE), 1f);
    }

    /**
     * Constructs a concrete WorldMapGenerator for a map that can be used to display a projection of a globe onto an
     * ellipse without distortion of the sizes of features but with significant distortion of shape.
     * Takes an initial seed and the width/height of the map. The {@code initialSeed}
     * parameter may or may not be used, since you can specify the seed to use when you call {@link #generate(long, long)}.
     * The width and height of the map cannot be changed after the fact, but you can zoom in.
     * Uses Noise as its noise generator, with 1f as the octave multiplier affecting detail.
     *
     * @param initialSeed the seed for the FlowRandom this uses; this may also be set per-call to generate
     * @param mapWidth    the width of the map(s) to generate; cannot be changed later
     * @param mapHeight   the height of the map(s) to generate; cannot be changed later
     */
    public HyperellipticalWorldMap(long initialSeed, int mapWidth, int mapHeight) {
        this(initialSeed, mapWidth, mapHeight, new Noise(DEFAULT_NOISE), 1f);
    }

    /**
     * Constructs a concrete WorldMapGenerator for a map that can be used to display a projection of a globe onto an
     * ellipse without distortion of the sizes of features but with significant distortion of shape.
     * Takes an initial seed and the width/height of the map. The {@code initialSeed}
     * parameter may or may not be used, since you can specify the seed to use when you call {@link #generate(long, long)}.
     * The width and height of the map cannot be changed after the fact, but you can zoom in.
     * Uses Noise as its noise generator, with the given octave multiplier affecting detail.
     *
     * @param initialSeed      the seed for the FlowRandom this uses; this may also be set per-call to generate
     * @param mapWidth         the width of the map(s) to generate; cannot be changed later
     * @param mapHeight        the height of the map(s) to generate; cannot be changed later
     * @param octaveMultiplier used to adjust the level of detail, with 0.5f at the bare-minimum detail and 1f normal
     */
    public HyperellipticalWorldMap(long initialSeed, int mapWidth, int mapHeight, float octaveMultiplier) {
        this(initialSeed, mapWidth, mapHeight, new Noise(DEFAULT_NOISE), octaveMultiplier);
    }

    /**
     * Constructs a concrete WorldMapGenerator for a map that can be used to display a projection of a globe onto an
     * ellipse without distortion of the sizes of features but with significant distortion of shape.
     * Takes an initial seed and the width/height of the map. The {@code initialSeed}
     * parameter may or may not be used, since you can specify the seed to use when you call {@link #generate(long, long)}.
     * The width and height of the map cannot be changed after the fact, but you can zoom in.
     * Uses the given noise generator, with 1f as the octave multiplier affecting detail. The suggested Noise
     * implementation to use is {@link Noise#instance}.
     *
     * @param initialSeed    the seed for the FlowRandom this uses; this may also be set per-call to generate
     * @param mapWidth       the width of the map(s) to generate; cannot be changed later
     * @param mapHeight      the height of the map(s) to generate; cannot be changed later
     * @param noiseGenerator an instance of a noise generator capable of 3D noise
     */
    public HyperellipticalWorldMap(long initialSeed, int mapWidth, int mapHeight, INoise noiseGenerator) {
        this(initialSeed, mapWidth, mapHeight, noiseGenerator, 1f);
    }

    /**
     * Constructs a concrete WorldMapGenerator for a map that can be used to display a projection of a globe onto an
     * ellipse without distortion of the sizes of features but with significant distortion of shape.
     * Takes an initial seed, the width/height of the map, and parameters for noise generation (a
     * {@link Noise} implementation, where {@link Noise#instance} is suggested, and a
     * multiplier on how many octaves of noise to use, with 1f being normal (high) detail and higher multipliers
     * producing even more detailed noise when zoomed-in). The {@code initialSeed} parameter may or may not be used,
     * since you can specify the seed to use when you call {@link #generate(long, long)}. The width and height of the map
     * cannot be changed after the fact, but you can zoom in. Noise will be the fastest 3D generator to use for
     * {@code noiseGenerator}, and the seed it's constructed with doesn't matter because this will change the
     * seed several times at different scales of noise (it's fine to use the static {@link Noise#instance}
     * because it has no changing state between runs of the program). The {@code octaveMultiplier} parameter should
     * probably be no lower than 0.5f, but can be arbitrarily high if you're willing to spend much more time on
     * generating detail only noticeable at very high zoom; normally 1f is fine and may even be too high for maps
     * that don't require zooming.
     *
     * @param initialSeed      the seed for the FlowRandom this uses; this may also be set per-call to generate
     * @param mapWidth         the width of the map(s) to generate; cannot be changed later
     * @param mapHeight        the height of the map(s) to generate; cannot be changed later
     * @param noiseGenerator   an instance of a noise generator capable of 3D noise
     * @param octaveMultiplier used to adjust the level of detail, with 0.5f at the bare-minimum detail and 1f normal
     */
    public HyperellipticalWorldMap(long initialSeed, int mapWidth, int mapHeight, INoise noiseGenerator, float octaveMultiplier) {
        this(initialSeed, mapWidth, mapHeight, noiseGenerator, octaveMultiplier, 0.0625f, 2.5f);
    }

    /**
     * Constructs a concrete WorldMapGenerator for a map that can be used to display a projection of a globe onto an
     * ellipse without distortion of the sizes of features but with significant distortion of shape.
     * Takes an initial seed, the width/height of the map, and parameters for noise generation (a
     * {@link Noise} implementation, where {@link Noise#instance} is suggested, and a
     * multiplier on how many octaves of noise to use, with 1f being normal (high) detail and higher multipliers
     * producing even more detailed noise when zoomed-in). The {@code initialSeed} parameter may or may not be used,
     * since you can specify the seed to use when you call {@link #generate(long, long)}. The width and height of the map
     * cannot be changed after the fact, but you can zoom in. Noise will be the fastest 3D generator to use for
     * {@code noiseGenerator}, and the seed it's constructed with doesn't matter because this will change the
     * seed several times at different scales of noise (it's fine to use the static {@link Noise#instance}
     * because it has no changing state between runs of the program). The {@code octaveMultiplier} parameter should
     * probably be no lower than 0.5f, but can be arbitrarily high if you're willing to spend much more time on
     * generating detail only noticeable at very high zoom; normally 1f is fine and may even be too high for maps
     * that don't require zooming.
     *
     * @param initialSeed      the seed for the FlowRandom this uses; this may also be set per-call to generate
     * @param mapWidth         the width of the map(s) to generate; cannot be changed later
     * @param mapHeight        the height of the map(s) to generate; cannot be changed later
     * @param noiseGenerator   an instance of a noise generator capable of 3D noise
     * @param octaveMultiplier used to adjust the level of detail, with 0.5f at the bare-minimum detail and 1f normal
     * @param alpha            one of the Tobler parameters;  0.0625f is the default and this can range from 0f to 1f at least
     * @param kappa            one of the Tobler parameters; 2.5f is the default but 2f-5f range values are also often used
     */
    public HyperellipticalWorldMap(long initialSeed, int mapWidth, int mapHeight, INoise noiseGenerator,
                                   float octaveMultiplier, float alpha, float kappa) {
        super(initialSeed, mapWidth, mapHeight);
        xPositions = new float[width][height];
        yPositions = new float[width][height];
        zPositions = new float[width][height];
        edges = new int[height << 1];

        DistinctRandom random = new DistinctRandom(noiseGenerator.getSeed());
        this.terrainRidged = new NoiseWrapper(noiseGenerator, random.nextLong(), terrainFreq,
            NoiseWrapper.RIDGED_MULTI, (int) (0.5f + octaveMultiplier * 8));
        this.terrain = new NoiseWrapper(noiseGenerator, random.nextLong(), terrainLayeredFreq,
            NoiseWrapper.FBM, (int) (0.5f + octaveMultiplier * 3));
        this.heat = new NoiseWrapper(noiseGenerator, random.nextLong(), heatFreq,
            NoiseWrapper.FBM, (int) (0.5f + octaveMultiplier * 2));
        this.moisture = new NoiseWrapper(noiseGenerator, random.nextLong(), moistureFreq,
            NoiseWrapper.FBM, (int) (0.5f + octaveMultiplier * 2));
        this.climateRidged = new NoiseWrapper(noiseGenerator, random.nextLong(), otherFreq,
            NoiseWrapper.RIDGED_MULTI, (int) (0.5f + octaveMultiplier * 5f));

        terrainCombined = new NoiseOffset(terrain, terrainRidged).randomizeScales(random, 0.5f);
        heatCombined = new NoiseOffset(heat, climateRidged).randomizeScales(random, 0.375f);
        moistureCombined = new NoiseOffset(heat, climateRidged).randomizeScales(random, 0.375f);

        this.alpha = Math.max(Float.MIN_NORMAL, alpha);
        this.kappa = kappa;
        this.buffer = new float[height << 2];
        this.epsilon = ProjectionTools.simpsonIntegrateHyperellipse(0f, 1f, 0.25f / height, kappa);
        ProjectionTools.simpsonODESolveHyperellipse(1f, this.buffer, 0.25f / height, this.alpha, kappa, epsilon);
    }

    /**
     * Constructs a concrete WorldMapGenerator for a map that can be used to display a projection of a globe onto an
     * ellipse without distortion of the sizes of features but with significant distortion of shape.
     * Takes an initial seed, the width/height of the map, and parameters for noise generation (a
     * {@link Noise} implementation, where {@link Noise#instance} is suggested, and a
     * multiplier on how many octaves of noise to use, with 1f being normal (high) detail and higher multipliers
     * producing even more detailed noise when zoomed-in). The {@code initialSeed} parameter may or may not be used,
     * since you can specify the seed to use when you call {@link #generate(long, long)}. The width and height of the map
     * cannot be changed after the fact, but you can zoom in. Noise will be the fastest 3D generator to use for
     * {@code noiseGenerator}, and the seed it's constructed with doesn't matter because this will change the
     * seed several times at different scales of noise (it's fine to use the static {@link Noise#instance}
     * because it has no changing state between runs of the program). The {@code octaveMultiplier} parameter should
     * probably be no lower than 0.5f, but can be arbitrarily high if you're willing to spend much more time on
     * generating detail only noticeable at very high zoom; normally 1f is fine and may even be too high for maps
     * that don't require zooming.
     *
     * @param initialSeed      the seed for the FlowRandom this uses; this may also be set per-call to generate
     * @param mapWidth         the width of the map(s) to generate; cannot be changed later
     * @param mapHeight        the height of the map(s) to generate; cannot be changed later
     * @param terrainRidgedNoise     an instance of a noise generator capable of 3D noise
     * @param terrainNoise     an instance of a noise generator capable of 3D noise
     * @param heatNoise     an instance of a noise generator capable of 3D noise
     * @param moistureNoise     an instance of a noise generator capable of 3D noise
     * @param climateRidgedNoise     an instance of a noise generator capable of 3D noise
     * @param octaveMultiplier used to adjust the level of detail, with 0.5f at the bare-minimum detail and 1f normal
     * @param alpha            one of the Tobler parameters;  0.0625f is the default and this can range from 0f to 1f at least
     * @param kappa            one of the Tobler parameters; 2.5f is the default but 2f-5f range values are also often used
     */
    public HyperellipticalWorldMap(long initialSeed, int mapWidth, int mapHeight, INoise terrainRidgedNoise, INoise terrainNoise,
                                   INoise heatNoise, INoise moistureNoise, INoise climateRidgedNoise,
                                   float octaveMultiplier, float alpha, float kappa) {
        super(initialSeed, mapWidth, mapHeight);
        xPositions = new float[width][height];
        yPositions = new float[width][height];
        zPositions = new float[width][height];
        edges = new int[height << 1];

        this.terrainRidged = new NoiseWrapper(terrainRidgedNoise, terrainFreq,
                NoiseWrapper.RIDGED_MULTI, (int) (0.5f + octaveMultiplier * 8));
        this.terrain = new NoiseWrapper(terrainNoise, terrainLayeredFreq,
                NoiseWrapper.FBM, (int) (0.5f + octaveMultiplier * 3));
        this.heat = new NoiseWrapper(heatNoise, heatFreq,
                NoiseWrapper.FBM, (int) (0.5f + octaveMultiplier * 2));
        this.moisture = new NoiseWrapper(moistureNoise, moistureFreq,
                NoiseWrapper.FBM, (int) (0.5f + octaveMultiplier * 2));
        this.climateRidged = new NoiseWrapper(climateRidgedNoise, otherFreq,
                NoiseWrapper.RIDGED_MULTI, (int) (0.5f + octaveMultiplier * 5f));

        DistinctRandom random = new DistinctRandom(terrainNoise.getSeed());
        terrainCombined = new NoiseOffset(terrain, terrainRidged).randomizeScales(random, 0.5f);
        random.setSeed(heatNoise.getSeed());
        heatCombined = new NoiseOffset(heat, climateRidged).randomizeScales(random, 0.375f);
        random.setSeed(moistureNoise.getSeed());
        moistureCombined = new NoiseOffset(heat, climateRidged).randomizeScales(random, 0.375f);

        this.alpha = Math.max(Float.MIN_NORMAL, alpha);
        this.kappa = kappa;
        this.buffer = new float[height << 2];
        this.epsilon = ProjectionTools.simpsonIntegrateHyperellipse(0f, 1f, 0.25f / height, kappa);
        ProjectionTools.simpsonODESolveHyperellipse(1f, this.buffer, 0.25f / height, this.alpha, kappa, epsilon);
    }

    /**
     * Copies the HyperellipticalWorldMap {@code other} to construct a new one that is exactly the same. References will only
     * be shared to Noise classes.
     *
     * @param other a HyperellipticalWorldMap to copy
     */
    public HyperellipticalWorldMap(HyperellipticalWorldMap other) {
        super(other);
        terrainRidged = other.terrainRidged;
        terrain = other.terrain;
        heat = other.heat;
        moisture = other.moisture;
        climateRidged = other.climateRidged;
        terrainCombined = other.terrainCombined;
        heatCombined = other.heatCombined;
        moistureCombined = other.moistureCombined;
        minHeat0 = other.minHeat0;
        maxHeat0 = other.maxHeat0;
        minHeat1 = other.minHeat1;
        maxHeat1 = other.maxHeat1;
        minWet0 = other.minWet0;
        maxWet0 = other.maxWet0;
        xPositions = ArrayTools.copy(other.xPositions);
        yPositions = ArrayTools.copy(other.yPositions);
        zPositions = ArrayTools.copy(other.zPositions);
        edges = Arrays.copyOf(other.edges, other.edges.length);
        alpha = Math.max(other.alpha, Float.MIN_NORMAL);
        kappa = other.kappa;
        epsilon = other.epsilon;
        buffer = Arrays.copyOf(other.buffer, other.buffer.length);
    }

    /**
     * Creates a new generator from the given serialized String, produced by {@link #stringSerialize()}, but this also
     * requires width and height that match the first two lines of the given String (in {@link Base#BASE86}). It is
     * almost always easier to use {@link #recreateFromString(String)} instead.
     * @param width width of the map or maps to generate; must match the first line of the given String in {@link Base#BASE86}
     * @param height height of the map or maps to generate; must match the second line of the given String in {@link Base#BASE86}
     * @param serialized should have been produced by {@link #stringSerialize()}
     */
    public HyperellipticalWorldMap(int width, int height, String serialized) {
        super(width, height);
        String[] parts = TextTools.split(serialized, "\n");

        int i = 2;
        // WorldMapGenerator's many fields:
//        width = Base.BASE86.readInt(parts[0]);
//        height = Base.BASE86.readInt(parts[1]);
        usedWidth = Base.BASE86.readInt(parts[i++]);
        usedHeight = Base.BASE86.readInt(parts[i++]);
        landModifier = Base.BASE86.readFloatExact(parts[i++]);
        heatModifier = Base.BASE86.readFloatExact(parts[i++]);
        minHeat = Base.BASE86.readFloatExact(parts[i++]);
        maxHeat = Base.BASE86.readFloatExact(parts[i++]);
        minHeight = Base.BASE86.readFloatExact(parts[i++]);
        maxHeight = Base.BASE86.readFloatExact(parts[i++]);
        minWet = Base.BASE86.readFloatExact(parts[i++]);
        maxWet = Base.BASE86.readFloatExact(parts[i++]);
        centerLongitude = Base.BASE86.readFloatExact(parts[i++]);
        zoom = Base.BASE86.readInt(parts[i++]);
        startX = Base.BASE86.readInt(parts[i++]);
        startY = Base.BASE86.readInt(parts[i++]);
        startCacheX.addAll(Base.BASE86.intSplit(parts[i++], " "));
        startCacheY.addAll(Base.BASE86.intSplit(parts[i++], " "));
        zoomStartX = Base.BASE86.readInt(parts[i++]);
        zoomStartY = Base.BASE86.readInt(parts[i++]);
        seedA = Base.BASE86.readLong(parts[i++]);
        seedB = Base.BASE86.readLong(parts[i++]);
        cacheA = Base.BASE86.readLong(parts[i++]);
        cacheB = Base.BASE86.readLong(parts[i++]);
        rng = new FlowRandom(Base.BASE86.readLong(parts[i++]), Base.BASE86.readLong(parts[i++]));
        ArrayTools.set(Base.BASE86.floatSplitExact2D(parts[i++], "\t", " "), heightData);
        ArrayTools.set(Base.BASE86.floatSplitExact2D(parts[i++], "\t", " "), heatData);
        ArrayTools.set(Base.BASE86.floatSplitExact2D(parts[i++], "\t", " "), moistureData);
        landData.decompressInto(parts[i++]);
        ArrayTools.set(Base.BASE86.intSplit2D(parts[i++], "\t", " "), heightCodeData);

        // Fields of this class:
        terrainRidged = new NoiseWrapper().stringDeserialize(parts[i++]);
        terrain =  new NoiseWrapper().stringDeserialize(parts[i++]);
        heat =          new NoiseWrapper().stringDeserialize(parts[i++]);
        moisture =      new NoiseWrapper().stringDeserialize(parts[i++]);
        climateRidged =   new NoiseWrapper().stringDeserialize(parts[i++]);
        minHeat0 = Base.BASE86.readFloatExact(parts[i++]);
        maxHeat0 = Base.BASE86.readFloatExact(parts[i++]);
        minHeat1 = Base.BASE86.readFloatExact(parts[i++]);
        maxHeat1 = Base.BASE86.readFloatExact(parts[i++]);
        minWet0 = Base.BASE86.readFloatExact(parts[i++]);
        maxWet0 = Base.BASE86.readFloatExact(parts[i++]);
        xPositions = Base.BASE86.floatSplitExact2D(parts[i++], "\t", " ");
        yPositions = Base.BASE86.floatSplitExact2D(parts[i++], "\t", " ");
        zPositions = Base.BASE86.floatSplitExact2D(parts[i++], "\t", " ");
        edges = Base.BASE86.intSplit(parts[i++], " ");
        alpha = Math.max(Base.BASE86.readFloatExact(parts[i++]), Float.MIN_NORMAL);
        kappa = Base.BASE86.readFloatExact(parts[i++]);
        epsilon = Base.BASE86.readFloatExact(parts[i++]);
        buffer = Base.BASE86.floatSplitExact(parts[i++], " ");
        terrainCombined = INoise.Serializer.deserialize(parts[i++]);
        heatCombined = INoise.Serializer.deserialize(parts[i++]);
        moistureCombined = INoise.Serializer.deserialize(parts[i++]);
    }

    /**
     * Serializes this generator's entire state to a String; it can be read back when creating a new instance of this
     * type with {@link #HyperellipticalWorldMap(int, int, String)} or (preferably) {@link #recreateFromString(String)}.
     * Uses {@link Base#BASE86} to represent values very concisely, but not at all readably. The String this produces
     * tends to be very long because it includes several 2D arrays and a Region as Strings.
     * @return a String that stores the entire state of this generator
     */
    public String stringSerialize(){
        StringBuilder sb = new StringBuilder(1024);
        Base b = Base.BASE86;

        // WorldMapGenerator fields:
        b.appendUnsigned(sb, width).append('\n');
        b.appendUnsigned(sb, height).append('\n');
        b.appendUnsigned(sb, usedWidth).append('\n');
        b.appendUnsigned(sb, usedHeight).append('\n');
        b.appendUnsigned(sb, landModifier).append('\n');
        b.appendUnsigned(sb, heatModifier).append('\n');
        b.appendUnsigned(sb, minHeat  ).append('\n');
        b.appendUnsigned(sb, maxHeat  ).append('\n');
        b.appendUnsigned(sb, minHeight).append('\n');
        b.appendUnsigned(sb, maxHeight).append('\n');
        b.appendUnsigned(sb, minWet   ).append('\n');
        b.appendUnsigned(sb, maxWet   ).append('\n');
        b.appendUnsigned(sb, centerLongitude).append('\n');
        b.appendUnsigned(sb, zoom).append('\n');
        b.appendUnsigned(sb, startX).append('\n');
        b.appendUnsigned(sb, startY).append('\n');
        b.appendJoined(sb, " ", startCacheX.items, 0, startCacheX.size()).append('\n');
        b.appendJoined(sb, " ", startCacheY.items, 0, startCacheY.size()).append('\n');
        b.appendUnsigned(sb, zoomStartX).append('\n');
        b.appendUnsigned(sb, zoomStartY).append('\n');
        b.appendUnsigned(sb, seedA).append('\n');
        b.appendUnsigned(sb, seedB).append('\n');
        b.appendUnsigned(sb, cacheA).append('\n');
        b.appendUnsigned(sb, cacheB).append('\n');
        b.appendUnsigned(sb, rng.getStateA()).append('\n');
        b.appendUnsigned(sb, rng.getStateB()).append('\n');
        b.appendJoinedExact2D(sb, "\t", " ", heightData).append('\n');
        b.appendJoinedExact2D(sb, "\t", " ", heatData).append('\n');
        b.appendJoinedExact2D(sb, "\t", " ", moistureData).append('\n');
        sb.append(landData.toCompressedString()).append('\n');
        b.appendJoined2D(sb, "\t", " ", heightCodeData).append('\n');

        // fields of this class:
        sb.append(terrainRidged.stringSerialize()).append('\n');
        sb.append(terrain      .stringSerialize()).append('\n');
        sb.append(heat         .stringSerialize()).append('\n');
        sb.append(moisture     .stringSerialize()).append('\n');
        sb.append(climateRidged.stringSerialize()).append('\n');
        b.appendUnsigned(sb, minHeat0).append('\n');
        b.appendUnsigned(sb, maxHeat0).append('\n');
        b.appendUnsigned(sb, minHeat1).append('\n');
        b.appendUnsigned(sb, maxHeat1).append('\n');
        b.appendUnsigned(sb, minWet0 ).append('\n');
        b.appendUnsigned(sb, maxWet0 ).append('\n');
        b.appendJoinedExact2D(sb, "\t", " ", xPositions).append('\n');
        b.appendJoinedExact2D(sb, "\t", " ", yPositions).append('\n');
        b.appendJoinedExact2D(sb, "\t", " ", zPositions).append('\n');
        b.appendJoined(sb, " ", edges).append('\n');
        b.appendUnsigned(sb, alpha).append('\n');
        b.appendUnsigned(sb, kappa ).append('\n');
        b.appendUnsigned(sb, epsilon ).append('\n');
        b.appendJoinedExact(sb, " ", buffer).append('\n');
        sb.append(INoise.Serializer.serialize(terrainCombined)).append('\n');
        sb.append(INoise.Serializer.serialize(heatCombined)).append('\n');
        sb.append(INoise.Serializer.serialize(moistureCombined));

        return sb.toString();
    }

    /**
     * Creates a new instance of this class from a serialized String produced by {@link #stringSerialize()}.
     * This can get the width and height from the String, which makes this probably preferable to using the constructor
     * {@link #HyperellipticalWorldMap(int, int, String)}. This stores the last-generated map in this WorldMapGenerator, where
     * it can be used by other code like a {@link WorldMapView}.
     * @param data the output of {@link #stringSerialize()}
     * @return the map that was serialized, as a new generator
     */
    public static HyperellipticalWorldMap recreateFromString(String data) {
        int mid = data.indexOf('\n');
        int width = Base.BASE86.readInt(data, 0, mid);
        int height = Base.BASE86.readInt(data, mid + 1, data.indexOf('\n', mid+1));
        return new HyperellipticalWorldMap(width, height, data);
    }

    @Override
    public int wrapX(final int x, int y) {
        y = Math.max(0, Math.min(y, height - 1));
        if (x < edges[y << 1])
            return edges[y << 1 | 1];
        else if (x > edges[y << 1 | 1])
            return edges[y << 1];
        else return x;
    }

    @Override
    public int wrapY(final int x, final int y) {
        return Math.max(0, Math.min(y, height - 1));
    }

    @Override
    public void zoomOut(int zoomAmount, int zoomCenterX, int zoomCenterY) {
        if(zoomAmount == 0) return;
        if(zoomAmount < 0) {
            this.zoomIn(-zoomAmount, zoomCenterX, zoomCenterY);
            return;
        }
        if(zoom - zoomAmount < 0) zoomAmount = zoom;
        this.buffer = new float[buffer.length >> zoomAmount];
        ProjectionTools.simpsonODESolveHyperellipse(1, this.buffer, 0.25 / height, alpha, kappa, epsilon);
        super.zoomOut(zoomAmount, zoomCenterX, zoomCenterY);
    }

    @Override
    public void zoomIn(int zoomAmount, int zoomCenterX, int zoomCenterY) {
        if(zoomAmount == 0) return;
        if(zoomAmount < 0) {
            this.zoomOut(-zoomAmount, zoomCenterX, zoomCenterY);
            return;
        }
        this.buffer = new float[buffer.length << zoomAmount];
        ProjectionTools.simpsonODESolveHyperellipse(1, this.buffer, 0.25 / height, alpha, kappa, epsilon);
        super.zoomIn(zoomAmount, zoomCenterX, zoomCenterY);
    }

    /**
     * Given a latitude and longitude in radians (the conventional way of describing points on a globe), this gets the
     * (x,y) Coord on the map projection this generator uses that corresponds to the given lat-lon coordinates. If this
     * generator does not represent a globe (if it is toroidal, for instance) or if there is no "good way" to calculate
     * the projection for a given lat-lon coordinate, this returns null. This implementation never returns null.
     * If this is a supported operation and the parameters are valid, this returns a Coord with x between 0 and
     * {@link #width}, and y between 0 and {@link #height}, both exclusive. Automatically wraps the Coord's values using
     * {@link #wrapX(int, int)} and {@link #wrapY(int, int)}.
     *
     * @param latitude  the latitude, from {@code -TrigTools.HALF_PI} to {@code TrigTools.HALF_PI}
     * @param longitude the longitude, from {@code 0f} to {@code TrigTools.PI2}
     * @return the point at the given latitude and longitude, as a Coord with x between 0 and {@link #width} and y between 0 and {@link #height}, or null if unsupported
     */
    @Override
    public Coord project(float latitude, float longitude) {
        final float z0 = Math.abs(TrigTools.sinSmoother(latitude));
        final int i = Arrays.binarySearch(buffer, z0);
        final float y;
        if (i >= 0)
            y = i / (buffer.length - 1f);
        else if (-i - 1 >= buffer.length)
            y = buffer[buffer.length - 1];
        else
            y = ((z0 - buffer[-i - 2]) / (buffer[-i - 1] - buffer[-i - 2]) + (-i - 2)) / (buffer.length - 1f);
        final int xx = (int)(((longitude - getCenterLongitude() + TrigTools.TAU + TrigTools.TAU) % TrigTools.TAU) * Math.abs(alpha + (1.0 - alpha) * Math.pow(1.0 - Math.pow(Math.abs(y), kappa), 1.0 / kappa)) + 0.5);
        final int yy = (int)(y * Math.signum(latitude) * height * 0.5 + 0.5);
        return Coord.get(wrapX(xx, yy), wrapY(xx, yy));
    }

    protected void regenerate(int startX, int startY, int usedWidth, int usedHeight,
                              float landMod, float heatMod, long stateA, long stateB) {
        boolean fresh = false;
        if (cacheA != stateA || cacheB != stateB || landMod != landModifier || heatMod != heatModifier) {
            minHeight = Float.POSITIVE_INFINITY;
            maxHeight = Float.NEGATIVE_INFINITY;
            minHeat0 = Float.POSITIVE_INFINITY;
            maxHeat0 = Float.NEGATIVE_INFINITY;
            minHeat1 = Float.POSITIVE_INFINITY;
            maxHeat1 = Float.NEGATIVE_INFINITY;
            minHeat = Float.POSITIVE_INFINITY;
            maxHeat = Float.NEGATIVE_INFINITY;
            minWet0 = Float.POSITIVE_INFINITY;
            maxWet0 = Float.NEGATIVE_INFINITY;
            minWet = Float.POSITIVE_INFINITY;
            maxWet = Float.NEGATIVE_INFINITY;
            cacheA = stateA;
            cacheB = stateB;
            fresh = true;
        }
        rng.setState(stateA, stateB);
        long seedA = rng.nextLong(), seedB = rng.nextLong(), seedC = rng.nextLong();

        landModifier = (landMod <= 0) ? rng.nextFloat(0.2f) + 0.91f : landMod;
        heatModifier = (heatMod <= 0) ? rng.nextFloat(0.45f) * (rng.nextFloat() - 0.5f) + 1.1f : heatMod;

        float p,
                ps, pc,
                qs, qc,
                h, temp, yPos, xPos,
                i_uw = usedWidth / (float) width,
                i_uh = usedHeight / (float) height,
                th, lat,
                rx = width * 0.5f - 0.5f, irx = TrigTools.PI / rx,
                ry = height * 0.5f, iry = 1f / ry;

        yPos = startY - ry;
        for (int y = 0; y < height; y++, yPos += i_uh) {
            lat = TrigTools.asin(buffer[(int) (0.5f + Math.abs(yPos * iry) * (buffer.length - 1))]) * Math.signum(yPos);
            qs = TrigTools.sinSmoother(lat);
            qc = TrigTools.cosSmoother(lat);

            boolean inSpace = true;
            xPos = startX - rx;
            for (int x = 0/*, xt = 0*/; x < width; x++, xPos += i_uw) {
                th = xPos * irx / Math.abs(alpha + (1 - alpha) * ProjectionTools.hyperellipse(yPos * iry, kappa));
                if (th < -TrigTools.PI || th > TrigTools.PI) {
                    heightCodeData[x][y] = 10000;
                    inSpace = true;
                    continue;
                }
                if (inSpace) {
                    inSpace = false;
                    edges[y << 1] = x;
                }
                edges[y << 1 | 1] = x;
                th += centerLongitude;
                ps = TrigTools.sinSmoother(th) * qc;
                pc = TrigTools.cosSmoother(th) * qc;
                xPositions[x][y] = pc;
                yPositions[x][y] = ps;
                zPositions[x][y] = qs;
                heightData[x][y] = (h = terrainCombined.getNoiseWithSeed(pc, ps, qs, seedA) + landModifier - 1f);
                heatData[x][y] = (p = heatCombined.getNoiseWithSeed(pc, ps, qs, seedB));
                moistureData[x][y] = (temp = moistureCombined.getNoiseWithSeed(pc, ps, qs, seedC));
                if (fresh) {
                    minHeight = Math.min(minHeight, h);
                    maxHeight = Math.max(maxHeight, h);

                    minHeat0 = Math.min(minHeat0, p);
                    maxHeat0 = Math.max(maxHeat0, p);

                    minWet0 = Math.min(minWet0, temp);
                    maxWet0 = Math.max(maxWet0, temp);
                }
            }

        }
        float heatDiff = 0.8f / (maxHeat0 - minHeat0),
                wetDiff = 1f / (maxWet0 - minWet0),
                hMod,
                halfHeight = (height - 1) * 0.5f, i_half = 1f / halfHeight;
        yPos = startY + i_uh;
        ps = Float.POSITIVE_INFINITY;
        pc = Float.NEGATIVE_INFINITY;

        for (int y = 0; y < height; y++, yPos += i_uh) {
            temp = (yPos - halfHeight) * i_half;
            temp = RoughMath.expRough(-temp*temp) * 2.2f;
            for (int x = 0; x < width; x++) {
                if (heightCodeData[x][y] == 10000) {
                    heightCodeData[x][y] = 1000;
                    continue;
                } else {
                    heightCodeData[x][y] = codeHeight(th = heightData[x][y]);
                }
                hMod = (RoughMath.logisticRough(th*2.75f-1f)+0.18f);
                h = 0.39f - RoughMath.logisticRough(th*4f) * (th+0.1f) * 0.82f;
                heatData[x][y] = (h = (((heatData[x][y] - minHeat0) * heatDiff * hMod) + h + 0.6f) * temp);
                if (fresh) {
                    ps = Math.min(ps, h); //minHeat0
                    pc = Math.max(pc, h); //maxHeat0
                }
            }
        }
        if (fresh) {
            minHeat1 = ps;
            maxHeat1 = pc;
        }
        heatDiff = heatModifier / (maxHeat1 - minHeat1);
        qs = Float.POSITIVE_INFINITY;
        qc = Float.NEGATIVE_INFINITY;
        ps = Float.POSITIVE_INFINITY;
        pc = Float.NEGATIVE_INFINITY;


        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                heatData[x][y] = (h = ((heatData[x][y] - minHeat1) * heatDiff));
                moistureData[x][y] = (temp = (moistureData[x][y] - minWet0) * wetDiff);
                if (fresh) {
                    qs = Math.min(qs, h);
                    qc = Math.max(qc, h);
                    ps = Math.min(ps, temp);
                    pc = Math.max(pc, temp);
                }
            }
        }
        if (fresh) {
            minHeat = qs;
            maxHeat = qc;
            minWet = ps;
            maxWet = pc;
        }
        landData.refill(heightCodeData, 4, 999);
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof HyperellipticalWorldMap)) return false;

        HyperellipticalWorldMap that = (HyperellipticalWorldMap) o;
        // WorldMapGenerator fields:
        if(width != that.width) return false;
        if(height != that.height) return false;
        if(usedWidth != that.usedWidth) return false;
        if(usedHeight != that.usedHeight) return false;
        if(Float.compare(landModifier, that.landModifier) != 0) return false;
        if(Float.compare(heatModifier, that.heatModifier) != 0) return false;
        if(Float.compare(minHeat  , that.minHeat  ) != 0) return false;
        if(Float.compare(maxHeat  , that.maxHeat  ) != 0) return false;
        if(Float.compare(minHeight, that.minHeight) != 0) return false;
        if(Float.compare(maxHeight, that.maxHeight) != 0) return false;
        if(Float.compare(minWet   , that.minWet   ) != 0) return false;
        if(Float.compare(maxWet   , that.maxWet   ) != 0) return false;
        if(Float.compare(centerLongitude, that.centerLongitude) != 0) return false;
        if(zoom != that.zoom) return false;
        if(startX != that.startX) return false;
        if(startY != that.startY) return false;
        if(!startCacheX.equals(that.startCacheX)) return false;
        if(!startCacheY.equals(that.startCacheY)) return false;
        if(zoomStartX != that.zoomStartX) return false;
        if(zoomStartY != that.zoomStartY) return false;
        if(seedA != that.seedA) return false;
        if(seedB != that.seedB) return false;
        if(cacheA != that.cacheA) return false;
        if(cacheB != that.cacheB) return false;
        if(rng.getStateA() != that.rng.getStateA()) return false;
        if(rng.getStateB() != that.rng.getStateB()) return false;
        if(!Arrays.deepEquals(heightData  , that.heightData  )) return false;
        if(!Arrays.deepEquals(heatData    , that.heatData    )) return false;
        if(!Arrays.deepEquals(moistureData, that.moistureData)) return false;
        if(!landData.equals(that.landData)) return false;
        if(!Arrays.deepEquals(heightCodeData, that.heightCodeData)) return false;

        // Fields of this class:
        if(!terrainRidged.equals(that.terrainRidged)) return false;
        if(!terrain .equals(that.terrain )) return false;
        if(!heat         .equals(that.heat         )) return false;
        if(!moisture     .equals(that.moisture     )) return false;
        if(!climateRidged  .equals(that.climateRidged  )) return false;
        if(Float.compare(minHeat0, that.minHeat0) != 0) return false;
        if(Float.compare(maxHeat0, that.maxHeat0) != 0) return false;
        if(Float.compare(minHeat1, that.minHeat1) != 0) return false;
        if(Float.compare(maxHeat1, that.maxHeat1) != 0) return false;
        if(Float.compare(minWet0 , that.minWet0 ) != 0) return false;
        if(Float.compare(maxWet0 , that.maxWet0 ) != 0) return false;
        if(!Arrays.deepEquals(xPositions, that.xPositions)) return false;
        if(!Arrays.deepEquals(yPositions, that.yPositions)) return false;
        if(!Arrays.deepEquals(zPositions, that.zPositions)) return false;
        if(!Arrays.equals(edges, that.edges)) return false;
        if(Float.compare(alpha  , that.alpha  ) != 0) return false;
        if(Float.compare(kappa  , that.kappa  ) != 0) return false;
        if(Float.compare(epsilon, that.epsilon) != 0) return false;
        if(!Arrays.equals(buffer, that.buffer)) return false;

        return true;
    }

    @Override
    public int hashCode() {
        return Hasher.marax.hashBulk(stringSerialize());
    }

    @Override
    public String toString() {
        return "HyperellipticalWorldMap { width: " + width + ", height: " + height
                + ", landModifier: " + landModifier + ", heatModifier: " + heatModifier
                + ", seedA: " + seedA + ", seedB: " + seedB
                + ", zoom: " + zoom + ", noise tag: " + terrain.getTag()
                + "}";
    }

    @Override
    public NoiseWrapper getTerrainRidged() {
        return terrainRidged;
    }

    @Override
    public NoiseWrapper getHeat() {
        return heat;
    }

    @Override
    public NoiseWrapper getMoisture() {
        return moisture;
    }

    @Override
    public NoiseWrapper getClimateRidged() {
        return climateRidged;
    }

    @Override
    public NoiseWrapper getTerrain() {
        return terrain;
    }

    @Override
    public void setTerrainRidged(NoiseWrapper terrainRidged) {
        this.terrainRidged = terrainRidged;
    }

    @Override
    public void setHeat(NoiseWrapper heat) {
        this.heat = heat;
    }

    @Override
    public void setMoisture(NoiseWrapper moisture) {
        this.moisture = moisture;
    }

    @Override
    public void setClimateRidged(NoiseWrapper climateRidged) {
        this.climateRidged = climateRidged;
    }

    @Override
    public void setTerrain(NoiseWrapper terrain) {
        this.terrain = terrain;
    }
}
