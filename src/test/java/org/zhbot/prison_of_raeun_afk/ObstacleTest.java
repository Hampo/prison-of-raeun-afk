package org.zhbot.prison_of_raeun_afk;

import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

import static org.junit.Assert.*;

public class ObstacleTest
{
	@Test
	public void testAutoJumpLookupByLocation()
	{
		assertEquals(Obstacle.AutoJump.START_PLATFORM, Obstacle.AutoJump.getByLocation(new WorldPoint(2723, 10490, 0)));
		assertEquals(Obstacle.AutoJump.NE_SHIP_GAP_1, Obstacle.AutoJump.getByLocation(new WorldPoint(2754, 10550, 0)));
		assertEquals(Obstacle.AutoJump.NE_SHIP_GAP_2, Obstacle.AutoJump.getByLocation(new WorldPoint(2748, 10552, 0)));
		assertEquals(Obstacle.AutoJump.NE_SHIP_GAP_3, Obstacle.AutoJump.getByLocation(new WorldPoint(2747, 10557, 0)));
		assertEquals(Obstacle.AutoJump.NW_SHIP_GAP_1, Obstacle.AutoJump.getByLocation(new WorldPoint(2715, 10556, 0)));
		assertEquals(Obstacle.AutoJump.NW_SHIP_GAP_2, Obstacle.AutoJump.getByLocation(new WorldPoint(2714, 10551, 0)));
		assertEquals(Obstacle.AutoJump.NW_SHIP_GAP_3, Obstacle.AutoJump.getByLocation(new WorldPoint(2708, 10549, 0)));
		assertNull(Obstacle.AutoJump.getByLocation(new WorldPoint(2720, 10490, 0)));
	}

	@Test
	public void testAutoJumpTickProgressions()
	{
		assertEquals(Obstacle.SHIPWRECK, Obstacle.AutoJump.START_PLATFORM.getObstacle());
		assertEquals(8 + Obstacle.SHIPWRECK.getTicks(), Obstacle.AutoJump.START_PLATFORM.getTicksRemaining());
		assertEquals(27, Obstacle.AutoJump.START_PLATFORM.getTotalTicks());

		assertEquals(Obstacle.WALL_2, Obstacle.AutoJump.NE_SHIP_GAP_1.getObstacle());
		assertEquals(60, Obstacle.AutoJump.NE_SHIP_GAP_1.getTicksRemaining());
		assertEquals(53, Obstacle.AutoJump.NE_SHIP_GAP_2.getTicksRemaining());
		assertEquals(46, Obstacle.AutoJump.NE_SHIP_GAP_3.getTicksRemaining());
		assertEquals(7 + Obstacle.WALL_2.getTicks(), Obstacle.AutoJump.NE_SHIP_GAP_3.getTicksRemaining());

		assertEquals(Obstacle.SHIPWRECKS, Obstacle.AutoJump.NW_SHIP_GAP_1.getObstacle());
		assertEquals(62, Obstacle.AutoJump.NW_SHIP_GAP_1.getTicksRemaining());
		assertEquals(55, Obstacle.AutoJump.NW_SHIP_GAP_2.getTicksRemaining());
		assertEquals(48, Obstacle.AutoJump.NW_SHIP_GAP_3.getTicksRemaining());
		assertEquals(7 + Obstacle.SHIPWRECKS.getTicks(), Obstacle.AutoJump.NW_SHIP_GAP_3.getTicksRemaining());
	}

	@Test
	public void testValidTransitionLocations()
	{
		assertTrue(Obstacle.AutoJump.START_PLATFORM.isValidTransitionLocation(new WorldPoint(2723, 10490, 0)));
		assertTrue(Obstacle.AutoJump.START_PLATFORM.isValidTransitionLocation(new WorldPoint(2725, 10491, 0)));
		assertTrue(Obstacle.AutoJump.START_PLATFORM.isValidTransitionLocation(new WorldPoint(2727, 10496, 0)));
		assertFalse(Obstacle.AutoJump.START_PLATFORM.isValidTransitionLocation(new WorldPoint(2723, 10489, 0)));
		assertFalse(Obstacle.AutoJump.START_PLATFORM.isValidTransitionLocation(null));

		assertTrue(Obstacle.AutoJump.NE_SHIP_GAP_1.isValidTransitionLocation(new WorldPoint(2754, 10550, 0)));
		assertTrue(Obstacle.AutoJump.NE_SHIP_GAP_1.isValidTransitionLocation(new WorldPoint(2748, 10552, 0)));
		assertTrue(Obstacle.AutoJump.NE_SHIP_GAP_3.isValidTransitionLocation(new WorldPoint(2747, 10561, 0)));
		assertFalse(Obstacle.AutoJump.NE_SHIP_GAP_3.isValidTransitionLocation(new WorldPoint(2745, 10558, 0)));
		assertFalse(Obstacle.AutoJump.NE_SHIP_GAP_3.isValidTransitionLocation(new WorldPoint(2715, 10556, 0)));

		assertTrue(Obstacle.AutoJump.NW_SHIP_GAP_1.isValidTransitionLocation(new WorldPoint(2715, 10556, 0)));
		assertTrue(Obstacle.AutoJump.NW_SHIP_GAP_2.isValidTransitionLocation(new WorldPoint(2708, 10549, 0)));
		assertTrue(Obstacle.AutoJump.NW_SHIP_GAP_3.isValidTransitionLocation(new WorldPoint(2705, 10553, 0)));
		assertFalse(Obstacle.AutoJump.NW_SHIP_GAP_3.isValidTransitionLocation(new WorldPoint(2706, 10547, 0)));
	}
}
