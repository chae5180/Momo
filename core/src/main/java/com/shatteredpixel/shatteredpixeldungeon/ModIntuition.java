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

import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ParchmentScrap;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

import java.util.Locale;

//curse and upgrade odds for unidentified equipment, used by the improved intuition challenge.
//Odds mirror the item generation code (Weapon/Armor/Ring/Wand.random) and the rooms/mobs that modify their items.
public class ModIntuition {

	//where an item was generated, stored in Item.modOrigin
	public static final int NONE                = 0;
	public static final int GOLDEN_CHEST        = 1; //regular golden chest, higher level items are more likely to be placed in one
	public static final int GOLDEN_CHEST_PLAIN  = 2; //golden chest whose item wasn't selected by level (e.g. secret chasm rooms)
	public static final int BONUS_THIRD         = 3; //room prizes with a 1/3 chance of an extra upgrade
	public static final int BONUS_IF_UNCURSED   = 4; //sacrifice/crypt prizes, extra upgrade if the item wasn't cursed already
	public static final int BONUS_HALF_IF_ZERO  = 5; //50% chance of +1 if the item was +0
	public static final int BONUS_MIN_ONE       = 6; //always +1 if the item was +0

	public static boolean active(){
		return Dungeon.isChallenged(Challenges.IMPROVED_INTUITION);
	}

	public static Item setOrigin( Item item, int origin ){
		if (item != null) item.modOrigin = origin;
		return item;
	}

	private static boolean isGoldenChest( int origin ){
		return origin == GOLDEN_CHEST || origin == GOLDEN_CHEST_PLAIN;
	}

	private static boolean isBonus( int origin ){
		return origin >= BONUS_THIRD && origin <= BONUS_MIN_ONE;
	}

	//base chance for each level (+0, +1, +2) when generated
	private static float[] baseLevels( Item item ){
		if (item instanceof Ring || item instanceof Wand){
			return new float[]{2/3f, 4/15f, 1/15f};
		} else if (item instanceof Weapon || item instanceof Armor){
			return new float[]{3/4f, 4/20f, 1/20f};
		}
		return null;
	}

	public static float curseChance( Item item ){
		if (item instanceof Weapon || item instanceof Armor){
			return Math.min(1f, 0.3f * ParchmentScrap.curseChanceMultiplier());
		}
		return 0.3f;
	}

	//chance for the item to have received its origin's extra upgrade
	public static float extraUpgradeChance( Item item ){
		float[] b = baseLevels(item);
		if (b == null) return 0;
		switch (item.modOrigin){
			case BONUS_THIRD:           return 1/3f;
			case BONUS_IF_UNCURSED:     return 1f - curseChance(item);
			case BONUS_HALF_IF_ZERO:    return b[0] / 2f;
			case BONUS_MIN_ONE:         return b[0];
			default:                    return 0;
		}
	}

	//chance for each level, before any upgrades applied by the player
	public static float[] levelChances( Item item ){
		float[] b = baseLevels(item);
		if (b == null) return null;
		float[] r = new float[b.length + 1];
		switch (item.modOrigin){
			default:
				System.arraycopy(b, 0, r, 0, b.length);
				break;
			case GOLDEN_CHEST:
				//items are placed in golden chests with a 1/(4-level) chance
				float total = 0;
				for (int i = 0; i < b.length; i++){
					r[i] = b[i] / (4f - i);
					total += r[i];
				}
				for (int i = 0; i < b.length; i++) r[i] /= total;
				break;
			case BONUS_THIRD:
				for (int i = 0; i < b.length; i++){
					r[i] += b[i] * 2/3f;
					r[i+1] += b[i] / 3f;
				}
				break;
			case BONUS_IF_UNCURSED:
				float pc = curseChance(item);
				for (int i = 0; i < b.length; i++){
					r[i] += b[i] * pc;
					r[i+1] += b[i] * (1f - pc);
				}
				break;
			case BONUS_HALF_IF_ZERO:
				System.arraycopy(b, 0, r, 0, b.length);
				r[0] = b[0] / 2f;
				r[1] += b[0] / 2f;
				break;
			case BONUS_MIN_ONE:
				System.arraycopy(b, 0, r, 0, b.length);
				r[0] = 0;
				r[1] += b[0];
				break;
		}
		return r;
	}

	private static String pct( float chance ){
		chance *= 100f;
		if (chance >= 10 || Math.abs(chance - Math.round(chance)) < 0.05f) return String.format(Locale.ROOT, "%.0f%%", chance);
		return String.format(Locale.ROOT, "%.1f%%", chance);
	}

	private static String get( String key, Object... args ){
		return Messages.get(ModIntuition.class, key, args);
	}

	public static String info( Item item ){
		if (!active() || item == null) return "";
		if (!(item instanceof EquipableItem || item instanceof Wand)) return "";

		StringBuilder sb = new StringBuilder();

		//certifications are shown even once the item is identified
		if (isGoldenChest(item.modOrigin)){
			sb.append("\n\n").append(get(item.modOrigin == GOLDEN_CHEST ? "golden_chest" : "golden_chest_plain"));
		}
		if (isBonus(item.modOrigin)){
			sb.append("\n\n").append(get("bonus_upgrade"));
			if (!item.levelKnown && baseLevels(item) != null){
				sb.append(" ").append(get("bonus_chance", pct(extraUpgradeChance(item))));
			}
		}

		boolean showCurse = !item.cursedKnown;
		float[] levels = item.levelKnown || item instanceof Artifact ? null : levelChances(item);
		if (!showCurse && levels == null) return sb.toString();

		sb.append("\n\n").append(get("title"));
		if (showCurse){
			sb.append("\n").append(get("curse", pct(curseChance(item))));
		}
		if (levels != null){
			//upgrades applied by the player since the item was obtained shift every possibility
			int shift = item.modGenLevel == Integer.MIN_VALUE ? 0 : item.level() - item.modGenLevel;
			for (int i = 0; i < levels.length; i++){
				if (levels[i] <= 0) continue;
				int lvl = i + shift;
				sb.append("\n").append(get("level", (lvl >= 0 ? "+" : "") + lvl, pct(levels[i])));
			}
			if (shift != 0){
				sb.append("\n").append(get("shifted", (shift > 0 ? "+" : "") + shift));
			}
		}
		return sb.toString();
	}

}
