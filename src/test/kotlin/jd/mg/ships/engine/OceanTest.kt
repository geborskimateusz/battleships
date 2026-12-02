package jd.mg.ships.engine

import jd.mg.ships.STANDARD_FLEET
import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Direction.VERTICAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.ShotResult
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OceanTest {
    private val allSizes = Rules.FLEET_SIZES

    private fun oceanWith(vararg ships: ShipPlacement) = Ocean().apply { ships.forEach { place(it) } }

    @Test
    fun `ship cells extend right when horizontal and down when vertical`() {
        assertEquals(
            listOf(Position(2, 3), Position(3, 3), Position(4, 3)),
            ShipPlacement(3, Position(2, 3), HORIZONTAL).cells(),
        )
        assertEquals(listOf(Position(2, 3), Position(2, 4)), ShipPlacement(2, Position(2, 3), VERTICAL).cells())
    }

    @Test
    fun `standard fleet is valid and matches the rules`() {
        val ocean = Ocean()
        val remaining = allSizes.toMutableList()
        for (ship in STANDARD_FLEET) {
            assertNull(ocean.placementError(ship, remaining), "$ship")
            ocean.place(ship)
            remaining.remove(ship.size)
        }
        assertTrue(remaining.isEmpty())
        assertEquals(30, Rules.FLEET_SIZES.sum())
    }

    @Test
    fun `ships touching at a corner are allowed`() {
        val ocean = oceanWith(ShipPlacement(2, Position(0, 0), HORIZONTAL))
        assertNull(ocean.placementError(ShipPlacement(2, Position(2, 1), VERTICAL), allSizes))
    }

    @Test
    fun `ships sharing an edge are rejected`() {
        val ocean = oceanWith(ShipPlacement(2, Position(0, 0), HORIZONTAL))
        assertContains(ocean.placementError(ShipPlacement(2, Position(0, 1), HORIZONTAL), allSizes)!!, "shares an edge")
        assertContains(ocean.placementError(ShipPlacement(2, Position(2, 0), VERTICAL), allSizes)!!, "shares an edge")
    }

    @Test
    fun `overlapping ships are rejected`() {
        val ocean = oceanWith(ShipPlacement(3, Position(4, 4), HORIZONTAL))
        assertContains(ocean.placementError(ShipPlacement(3, Position(5, 3), VERTICAL), allSizes)!!, "overlaps")
    }

    @Test
    fun `ships must fit on the board`() {
        val ocean = Ocean()
        assertNull(ocean.placementError(ShipPlacement(5, Position(5, 9), HORIZONTAL), allSizes))
        assertContains(ocean.placementError(ShipPlacement(5, Position(6, 9), HORIZONTAL), allSizes)!!, "does not fit")
        assertContains(ocean.placementError(ShipPlacement(2, Position(0, 9), VERTICAL), allSizes)!!, "does not fit")
        assertContains(ocean.placementError(ShipPlacement(2, Position(-1, 0), HORIZONTAL), allSizes)!!, "does not fit")
    }

    @Test
    fun `size must be among remaining sizes`() {
        val ocean = Ocean()
        assertContains(ocean.placementError(ShipPlacement(5, Position(0, 0), HORIZONTAL), listOf(4, 2))!!, "size 5")
        assertNotNull(ocean.placementError(ShipPlacement(6, Position(0, 0), HORIZONTAL), allSizes))
        assertNotNull(ocean.placementError(ShipPlacement(0, Position(0, 0), HORIZONTAL), allSizes))
    }

    @Test
    fun `shots report miss, hit and sunk with the ship`() {
        val ship = ShipPlacement(2, Position(3, 3), VERTICAL)
        val ocean = oceanWith(ship, ShipPlacement(2, Position(7, 7), HORIZONTAL))

        assertEquals(ShotResult.MISS, ocean.receiveShot(Position(0, 0)).result)
        assertEquals(ShotResult.HIT, ocean.receiveShot(Position(3, 3)).result)
        val sunk = ocean.receiveShot(Position(3, 4))
        assertEquals(ShotResult.SUNK, sunk.result)
        assertEquals(ship, sunk.sunkShip)
        assertFalse(ocean.allShipsSunk)

        ocean.receiveShot(Position(7, 7))
        ocean.receiveShot(Position(8, 7))
        assertTrue(ocean.allShipsSunk)
    }

    @Test
    fun `a cell cannot be shot twice`() {
        val ocean = oceanWith(ShipPlacement(2, Position(0, 0), HORIZONTAL))
        ocean.receiveShot(Position(5, 5))
        assertFailsWith<IllegalArgumentException> { ocean.receiveShot(Position(5, 5)) }
    }
}
