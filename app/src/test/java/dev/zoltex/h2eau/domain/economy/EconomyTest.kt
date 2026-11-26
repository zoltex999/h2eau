package dev.zoltex.h2eau.domain.economy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime
import kotlin.random.Random

class EconomyTest {

    @Test
    fun buyingAFreezeCosts200() {
        assertEquals(Purchase.Done(gemsLeft = 50), Economy.buyFreeze(gems = 250, freezes = 0))
    }

    @Test
    fun cannotHoldMoreThanTwoFreezes() {
        assertEquals(Purchase.Full, Economy.buyFreeze(gems = 1000, freezes = 2))
    }

    @Test
    fun cannotBuyWithoutEnoughGems() {
        assertEquals(Purchase.NotEnoughGems, Economy.buyFreeze(gems = 199, freezes = 0))
        assertEquals(Purchase.NotEnoughGems, Economy.buySkin(SkinId.CROWN, gems = 1199, owned = setOf(SkinId.CLASSIC)))
    }

    @Test
    fun skinPricesMatchTheShop() {
        assertEquals(150, SkinId.BOWTIE.price)
        assertEquals(300, SkinId.GLASSES.price)
        assertEquals(450, SkinId.HEADPHONES.price)
        assertEquals(500, SkinId.NINJA.price)
        assertEquals(900, SkinId.FROST.price)
        assertEquals(1200, SkinId.CROWN.price)
        assertEquals(6, SkinId.entries.count { it.price != null })
    }

    @Test
    fun buyingASkinTakesItsPrice() {
        assertEquals(Purchase.Done(gemsLeft = 50), Economy.buySkin(SkinId.GLASSES, gems = 350, owned = setOf(SkinId.CLASSIC)))
    }

    @Test
    fun ownedOrChestOnlySkinsCannotBeBought() {
        assertEquals(Purchase.AlreadyOwned, Economy.buySkin(SkinId.GLASSES, 1000, setOf(SkinId.GLASSES)))
        assertEquals(Purchase.NotForSale, Economy.buySkin(SkinId.PIRATE, 5000, emptySet()))
    }

    @Test
    fun standardChestGives60To150Gems() {
        repeat(500) { seed ->
            val reward = Economy.openChest(ChestKind.STANDARD, setOf(SkinId.CLASSIC), Random(seed))
            assertTrue(reward.gems in 60..150)
        }
    }

    @Test
    fun standardChestSkinIsAnUnownedCommonOrRare() {
        val owned = setOf(SkinId.CLASSIC, SkinId.CAP)
        var skins = 0
        repeat(4000) { seed ->
            val skin = Economy.openChest(ChestKind.STANDARD, owned, Random(seed)).skin
            if (skin != null) {
                skins++
                assertTrue(skin.rarity == Rarity.COMMON || skin.rarity == Rarity.RARE)
                assertTrue(skin !in owned)
            }
        }
        assertTrue(skins in 800..1200)
    }

    @Test
    fun standardChestGivesNoSkinWhenAllCommonAndRareAreOwned() {
        val owned = SkinId.entries.filter { it.rarity == Rarity.COMMON || it.rarity == Rarity.RARE }.toSet()
        repeat(300) { seed ->
            assertNull(Economy.openChest(ChestKind.STANDARD, owned, Random(seed)).skin)
        }
    }

    @Test
    fun specialChestsGuaranteeTheirSkin() {
        assertEquals(SkinId.PIRATE, Economy.openChest(ChestKind.PIRATE, emptySet(), Random(1)).skin)
        assertEquals(SkinId.NEON, Economy.openChest(ChestKind.NEON, emptySet(), Random(1)).skin)
        assertEquals(SkinId.ANGEL, Economy.openChest(ChestKind.ANGEL, emptySet(), Random(1)).skin)
    }

    @Test
    fun specialChestWithOwnedSkinGivesOnlyGems() {
        assertNull(Economy.openChest(ChestKind.PIRATE, setOf(SkinId.PIRATE), Random(1)).skin)
    }

    @Test
    fun goalGives20GemsOnlyOnce() {
        val first = Economy.intakeRewards(firstOfDay = false, time = LocalTime.NOON, goalReached = true, flags = DayFlags())
        assertEquals(20, first.gems)
        val again = Economy.intakeRewards(false, LocalTime.NOON, true, first.flags)
        assertEquals(0, again.gems)
    }

    @Test
    fun firstDrinkBefore10GivesFiveGems() {
        assertEquals(5, Economy.intakeRewards(true, LocalTime.of(9, 59), false, DayFlags()).gems)
        assertEquals(0, Economy.intakeRewards(true, LocalTime.of(10, 0), false, DayFlags()).gems)
    }

    @Test
    fun flagsSurviveAStoreRoundTrip() {
        val flags = DayFlags(goalRewarded = true, earlyRewarded = false, milestoneShown = true)
        assertEquals(flags, DayFlags.fromBits(flags.toBits()))
    }

    @Test
    fun quartersCrossedByAnIntake() {
        assertEquals(listOf(25, 50), Economy.crossedQuarters(goalMl = 2000, beforeMl = 400, afterMl = 1100))
        assertEquals(emptyList<Int>(), Economy.crossedQuarters(2000, 1100, 1400))
        assertEquals(listOf(75), Economy.crossedQuarters(2000, 1400, 1500))
    }

    @Test
    fun rarityDots() {
        assertEquals(1, Rarity.COMMON.dots)
        assertEquals(4, Rarity.LEGENDARY.dots)
    }
}
