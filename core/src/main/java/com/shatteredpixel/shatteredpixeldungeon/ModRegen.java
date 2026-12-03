/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

//efficient regeneration challenge: counts natural regeneration wasted at full health,
//and grades it each time the hero starts starving
public class ModRegen {

	public static boolean active(){
		return Dungeon.isChallenged(Challenges.EFFICIENT_REGEN);
	}

	//regeneration wasted since the hero last started starving
	private static int wasted = 0;

	public static int wasted(){
		return wasted;
	}

	public static void reset(){
		wasted = 0;
	}

	private static final String WASTED = "mod_wasted_regen_score";

	public static void storeInBundle( Bundle bundle ){
		bundle.put( WASTED, wasted );
	}

	public static void restoreFromBundle( Bundle bundle ){
		wasted = bundle.getInt( WASTED );
	}

	public static void onWastedRegen( int amount ){
		if (!active()) return;
		wasted += amount;
	}

	//0: best, 1-5: good, 6-15: bad, 16-30: very bad, 31-45: crazy, 46+: failed
	public static int grade( int score ){
		if (score <= 0)  return 0;
		if (score <= 5)  return 1;
		if (score <= 15) return 2;
		if (score <= 30) return 3;
		if (score <= 45) return 4;
		return 5;
	}

	public static String gradeName( int score ){
		return Messages.get(ModRegen.class, "grade_" + grade(score));
	}

	public static void onStarving(){
		if (!active()) return;
		String text = Messages.get(ModRegen.class, "result", wasted, gradeName(wasted));
		GLog.newLine();
		switch (grade(wasted)){
			case 0: case 1:
				GLog.p(text);
				break;
			case 2: case 3:
				GLog.w(text);
				break;
			default:
				GLog.n(text);
				break;
		}
		wasted = 0;
	}

	//current tally, shown in the hunger buff
	public static String info(){
		if (!active()) return "";
		return "\n\n" + Messages.get(ModRegen.class, "current", wasted, gradeName(wasted));
	}
}
