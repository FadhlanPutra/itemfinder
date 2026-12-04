package com.lann.itemfinder;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class SuffixSearchTest {
    @Test
    void registryIdSuffixMatchesAnyItemType() {
        Assertions.assertTrue(SearchScreen.matchesSuffix(
            "diamond_sword", "Diamond Sword", "sword", true));
        Assertions.assertTrue(SearchScreen.matchesSuffix(
            "netherite_sword", "Netherite Sword", "sword", true));
        Assertions.assertFalse(SearchScreen.matchesSuffix(
            "diamond_pickaxe", "Diamond Pickaxe", "sword", true));
    }

    @Test
    void suffixMatchingIgnoresCaseAndWhitespace() {
        Assertions.assertTrue(SearchScreen.matchesSuffix(
            "Oak_Log", "Oak Log", " log ", false));
        Assertions.assertTrue(SearchScreen.matchesSuffix(
            "oak_log", "Oak Log", "LOG", true));
    }

    @Test
    void blankSuffixDoesNotMatch() {
        Assertions.assertFalse(SearchScreen.matchesSuffix(
            "diamond", "Diamond", "", true));
        Assertions.assertFalse(SearchScreen.matchesSuffix(
            "diamond", "Diamond", "   ", true));
    }

    @Test
    void netheriteIngotSuffixIsIncluded() {
        Assertions.assertTrue(SearchScreen.matchesSuffix(
            "netherite_ingot", "Netherite Ingot", "ingot", true));
        Assertions.assertTrue(SearchScreen.matchesSuffix(
            "netherite_scrap", "Netherite Scrap", "scrap", true));
        Assertions.assertTrue(SearchScreen.matchesSuffix(
            "netherite_upgrade_smithing_template",
            "Netherite Upgrade Smithing Template",
            "template",
            true));
    }

    @Test
    void genericItemRegistryIdsRemainSearchable() {
        String[] itemIds = {
            "netherite_ingot",
            "diamond",
            "oak_slab",
            "bundle",
            "trial_key",
            "music_disc_5"
        };
        for (String itemId : itemIds) {
            Assertions.assertTrue(SearchScreen.matchesQuery(
                itemId,
                itemId.replace('_', ' '),
                itemId,
                true),
                itemId + " should remain searchable by its registry ID");
        }
    }
}
