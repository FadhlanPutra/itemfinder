package com.lann.itemfinder;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

public class ParticleTrailTest {

    @BeforeAll
    static void beforeAll() {
        // Unit tests do not boot a FML loader.
    }

    @Test
    void everyOptionMapsToDistinctParticle() {
        Set<String> seen = new HashSet<>();
        for (String option : ParticleTrail.PARTICLE_OPTIONS) {
            String particleName = ParticleTrail.getParticleName(option);
            Assertions.assertNotNull(particleName, "Option '" + option + "' produced null particle");

            boolean isNew = seen.add(particleName);
            if (!option.equals("FLAME")) {
                Assertions.assertTrue(isNew,
                    "Option '" + option + "' produced the SAME particle as another already processed option " +
                    "-- likely this case does not match in the switch and silently fell through to default (FLAME). " +
                    "Check if the ParticleTypes constant for '" + option + "' still exists with the same name in this Minecraft version.");
            }
        }
    }

    @Test
    void specificMappingsAreCorrect() {
        Assertions.assertEquals("FLAME", ParticleTrail.getParticleName("FLAME"));
        Assertions.assertEquals("ENCHANT", ParticleTrail.getParticleName("ENCHANT"));
        Assertions.assertEquals("END ROD", ParticleTrail.getParticleName("END ROD"));
        Assertions.assertEquals("SOUL FIRE FLAME", ParticleTrail.getParticleName("SOUL FIRE FLAME"));
        Assertions.assertEquals("WITCH", ParticleTrail.getParticleName("WITCH"));
        Assertions.assertEquals("DRAGON BREATH", ParticleTrail.getParticleName("DRAGON BREATH"));
        Assertions.assertEquals("PORTAL", ParticleTrail.getParticleName("PORTAL"));
        Assertions.assertEquals("HAPPY VILLAGER", ParticleTrail.getParticleName("HAPPY VILLAGER"));
    }

    @Test
    void unknownNameFallsBackToFlameWithoutCrashing() {
        Assertions.assertEquals("FLAME", ParticleTrail.getParticleName("NOT_A_REAL_OPTION"));
    }
}