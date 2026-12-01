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
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.ExoticPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ExoticScroll;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.SecretLaboratoryRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.SecretLibraryRoom;
import com.watabou.utils.Bundle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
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
	public static final int MOB_DROP_KNOWN      = 8; //potion/scroll dropped by an enemy that always drops that type
	public static final int RARE_LAB            = 9; //potion from a secret laboratory, which favors rare types
	public static final int RARE_LIBRARY        = 10; //scroll from a secret library, which favors rare types

	//sources for 'possible type' notes, stored in Item.modNote as "source|class" entries
	public static final String NOTE_ROOM    = "room";
	public static final String NOTE_LIBRARY = "library";
	public static final String NOTE_SHOP    = "shop";

	// ***** run state for potions/scrolls *****

	//types revealed by enemy drops. Saved with the run
	private static final HashSet<Class<?>> dropRevealedTypes = new HashSet<>();

	public static void reset(){
		dropRevealedTypes.clear();
	}

	private static final String DROP_TYPES      = "mod_drop_types";

	public static void storeInBundle( Bundle bundle ){
		bundle.put( DROP_TYPES, dropRevealedTypes.toArray(new Class[0]) );
	}

	public static void restoreFromBundle( Bundle bundle ){
		reset();
		if (bundle.contains(DROP_TYPES)){
			for (Class<?> c : bundle.getClassArray(DROP_TYPES)) if (c != null) dropRevealedTypes.add(c);
		}
	}

	private static boolean isConsumable( Item item ){
		return item instanceof Potion || item instanceof Scroll;
	}

	//called when an enemy drops its fixed loot type
	public static Item onSpecificMobDrop( Item item, Class<?> lootClass ){
		if (isConsumable(item) && (Potion.class.isAssignableFrom(lootClass) || Scroll.class.isAssignableFrom(lootClass))){
			item.modOrigin = MOB_DROP_KNOWN;
		}
		return item;
	}

	//an enemy drop reveals the type, so the hero learns it for the whole type when picking it up
	public static void onCollect( Item item ){
		if (isConsumable(item) && item.modOrigin == MOB_DROP_KNOWN){
			dropRevealedTypes.add(item.getClass());
		}
	}

	public static void onMerge( Item into, Item other ){
		if (!isConsumable(into)) return;
		if (other.modOrigin == MOB_DROP_KNOWN || (into.modOrigin == NONE && other.modOrigin != NONE)){
			into.modOrigin = other.modOrigin;
		}
		if (other.modNote != null && !other.modNote.isEmpty()){
			LinkedHashSet<String> notes = new LinkedHashSet<>();
			if (into.modNote != null && !into.modNote.isEmpty()) notes.addAll(Arrays.asList(into.modNote.split(",")));
			notes.addAll(Arrays.asList(other.modNote.split(",")));
			into.modNote = String.join(",", notes);
		}
	}

	//adds a 'this could be a ...' note to an unidentified potion/scroll
	public static Item addNote( Item item, String source, Class<?> possibleType ){
		if (!isConsumable(item) || item.isIdentified()) return item;
		if (Potion.class.isAssignableFrom(possibleType) != (item instanceof Potion)) return item;
		String entry = source + "|" + possibleType.getName();
		if (item.modNote == null || item.modNote.isEmpty()){
			item.modNote = entry;
		} else if (!Arrays.asList(item.modNote.split(",")).contains(entry)){
			item.modNote += "," + entry;
		}
		return item;
	}

	//shops always stock healing potions, and remove curse and magic mapping scrolls
	public static Item tagShopItem( Item item ){
		if (item instanceof Potion && !(item instanceof ExoticPotion)){
			addNote(item, NOTE_SHOP, PotionOfHealing.class);
		} else if (item instanceof Scroll && !(item instanceof ExoticScroll)){
			addNote(item, NOTE_SHOP, ScrollOfRemoveCurse.class);
			addNote(item, NOTE_SHOP, ScrollOfMagicMapping.class);
		}
		return item;
	}

	//special rooms add the potion needed to solve them to the floor's items
	public static void onItemToSpawn( Level level, Item item ){
		if (item instanceof Potion && !(item instanceof PotionOfStrength) && !(item instanceof ExoticPotion)){
			level.modRoomPotions.add(item.getClass());
		}
	}

	//potions found on a floor with room potions could be one of them
	public static void tagRoomPotions( Level level ){
		if (level.modRoomPotions.isEmpty()) return;
		for (Heap heap : level.heaps.valueList()){
			for (Item i : heap.items){
				if (i instanceof Potion && !(i instanceof ExoticPotion)){
					for (Class<?> c : level.modRoomPotions){
						addNote(i, NOTE_ROOM, c);
					}
				}
			}
		}
	}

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

	private static String typeName( Class<?> cls ){
		return Messages.titleCase(Messages.get(cls, "name"));
	}

	//possible types of an unidentified potion/scroll, weighted by how often each type is generated
	private static String consumableInfo( Item item ){
		if (item.isIdentified()) return "";
		boolean potion = item instanceof Potion;
		boolean exotic = item instanceof ExoticPotion || item instanceof ExoticScroll;
		StringBuilder sb = new StringBuilder();

		//enemy drop: the type is known
		if (item.modOrigin == MOB_DROP_KNOWN || dropRevealedTypes.contains(item.getClass())){
			sb.append("\n\n").append(get("drop_known", typeName(item.getClass())));
			return sb.toString();
		}

		HashSet<Class<?>> known = new HashSet<>(potion ? Potion.getKnown() : Scroll.getKnown());

		//rare certification
		boolean rare = item.modOrigin == RARE_LAB || item.modOrigin == RARE_LIBRARY;
		if (rare){
			sb.append("\n\n").append(get(item.modOrigin == RARE_LAB ? "rare_lab" : "rare_library"));
		}

		//possible types from notes, grouped by source
		if (item.modNote != null && !item.modNote.isEmpty()){
			for (String src : new String[]{NOTE_ROOM, NOTE_LIBRARY, NOTE_SHOP}){
				ArrayList<String> names = new ArrayList<>();
				for (String entry : item.modNote.split(",")){
					String[] parts = entry.split("\\|");
					if (parts.length != 2 || !parts[0].equals(src)) continue;
					try {
						Class<?> c = Class.forName(parts[1]);
						if (!known.contains(c) && !dropRevealedTypes.contains(c)){
							names.add(typeName(c));
						}
					} catch (ClassNotFoundException e){
						//ignore
					}
				}
				if (!names.isEmpty()){
					sb.append("\n\n").append(get("note_" + src, String.join(", ", names)));
				}
			}
		}

		if (!exotic){
			Generator.Category cat = potion ? Generator.Category.POTION : Generator.Category.SCROLL;
			ArrayList<Class<?>> types = new ArrayList<>();
			ArrayList<Float> weights = new ArrayList<>();
			float total = 0;
			for (int i = 0; i < cat.classes.length; i++){
				Class<?> c = cat.classes[i];
				if (c == PotionOfStrength.class || c == ScrollOfUpgrade.class) continue;
				if (known.contains(c) || dropRevealedTypes.contains(c)) continue;
				float w;
				if (item.modOrigin == RARE_LAB){
					Float lw = SecretLaboratoryRoom.potionChances.get(c);
					w = lw == null ? 0 : lw;
				} else if (item.modOrigin == RARE_LIBRARY){
					Float lw = SecretLibraryRoom.scrollChances.get(c);
					w = lw == null ? 0 : lw;
				} else {
					w = cat.defaultProbs[i] + (cat.defaultProbs2 != null ? cat.defaultProbs2[i] : 0);
				}
				if (w <= 0) continue;
				types.add(c);
				weights.add(w);
				total += w;
			}
			if (total > 0){
				sb.append("\n\n").append(get(potion ? "potion_odds" : "scroll_odds"));
				//most likely first
				ArrayList<Integer> order = new ArrayList<>();
				for (int i = 0; i < types.size(); i++) order.add(i);
				final ArrayList<Float> fw = weights;
				order.sort((x, y) -> Float.compare(fw.get(y), fw.get(x)));
				for (int i : order){
					sb.append("\n- ").append(typeName(types.get(i))).append(": ").append(pct(weights.get(i)/total));
				}
			}
		}
		return sb.toString();
	}

	public static String info( Item item ){
		if (!active() || item == null) return "";
		if (isConsumable(item)) return consumableInfo(item);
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
