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

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.HashMap;

//the guardian spirit challenge: a companion who comments on the run in the game log
public class ModSpirit {

	//personalities, in the order they appear in the selection window
	public static final String[] PERSONAS = new String[]{
			"edelweiss",    //encouraging
			"justice",      //advice
			"sunny",        //flattery
			"rose"          //tsundere
	};

	public static final int MAX_LINES = 12;

	public static boolean active(){
		return Dungeon.isChallenged(Challenges.GUARDIAN_SPIRIT);
	}

	public static int persona(){
		int p = SPDSettings.spiritPersona();
		return p >= 0 && p < PERSONAS.length ? p : 0;
	}

	public static boolean isAdvisor(){
		return persona() == 1;
	}

	public static String personaName( int p ){
		return Messages.get(ModSpirit.class, "name_" + PERSONAS[p]);
	}

	public static String personaDesc( int p ){
		return Messages.get(ModSpirit.class, "desc_" + PERSONAS[p]);
	}

	// ***** run state *****

	//deepest floor the spirit has commented on
	private static int lastDepth = 0;
	private static float lastSpoke = -1000;
	private static final HashMap<String, Integer> lastLine = new HashMap<>();

	public static void reset(){
		lastDepth = 0;
		lastSpoke = -1000;
		lastLine.clear();
	}

	private static final String LAST_DEPTH = "mod_spirit_depth";

	public static void storeInBundle( Bundle bundle ){
		bundle.put( LAST_DEPTH, lastDepth );
	}

	public static void restoreFromBundle( Bundle bundle ){
		reset();
		lastDepth = bundle.getInt( LAST_DEPTH );
	}

	// ***** talking *****

	//minimum turns between non-important lines, by chattiness (rarely / normal / chatty)
	private static final float[] MIN_GAP = new float[]{60, 25, 10};
	//turns between idle chatter
	public static final float[] CHATTER_INTERVAL = new float[]{800, 400, 180};

	public static int chattiness(){
		int c = SPDSettings.spiritChattiness();
		return c >= 0 && c <= 2 ? c : 1;
	}

	private static int lineCount( String key ){
		int n = 0;
		while (n < MAX_LINES && !Messages.get(ModSpirit.class, key + "_" + (n+1)).equals(Messages.NO_TEXT_FOUND)){
			n++;
		}
		return n;
	}

	//says a random line for an event, returns false if nothing was said
	public static boolean say( String event, boolean important ){
		if (!active() || Dungeon.hero == null) return false;
		float now = Actor.now();
		if (!important && now - lastSpoke < MIN_GAP[chattiness()]) return false;

		String key = PERSONAS[persona()] + "_" + event;
		int count = lineCount(key);
		if (count == 0) return false;

		int idx = Random.Int(count);
		Integer last = lastLine.get(key);
		if (count > 1 && last != null && idx == last){
			idx = (idx + 1 + Random.Int(count - 1)) % count;
		}
		lastLine.put(key, idx);

		String text = Messages.get(ModSpirit.class, key + "_" + (idx+1));
		GLog.newLine();
		GLog.h(Messages.get(ModSpirit.class, "line"), personaName(persona()), text);
		lastSpoke = now;
		return true;
	}

	public static float timeSinceSpoke(){
		return Actor.now() - lastSpoke;
	}

	// ***** events *****

	public static void onLevelEntered(){
		if (!active()) return;
		if (Dungeon.depth > lastDepth){
			lastDepth = Dungeon.depth;
			say(Dungeon.bossLevel() ? "bossfloor" : "floor", true);
		}
	}

	public static void onLevelUp(){
		say("levelup", true);
	}

	public static void onMobDied( Mob mob ){
		if (mob instanceof Goo || mob instanceof Tengu || mob instanceof DM300
				|| mob instanceof DwarfKing || mob instanceof YogDzewa){
			say("bosskill", true);
		}
	}

	private static boolean hasKnownItem( Class<? extends Item> cls ){
		Item i = Dungeon.hero.belongings.getItem(cls);
		return i != null && i.isIdentified();
	}

	public static void onHeroDamaged( Hero hero, int preHP, int postHP ){
		if (!active() || !hero.isAlive()) return;
		float crit = hero.HT * 0.15f, low = hero.HT * 0.35f;
		if (postHP <= crit && preHP > crit){
			if (!(isAdvisor() && hasKnownItem(PotionOfHealing.class) && say("adv_heal", true))){
				say("critical", true);
			}
		} else if (postHP <= low && preHP > low){
			if (!(isAdvisor() && hasKnownItem(PotionOfHealing.class) && say("adv_heal", false))){
				say("lowhp", false);
			}
		}
	}

	public static void onHungry(){
		if (!active()) return;
		if (!(isAdvisor() && Dungeon.hero.belongings.getItem(Food.class) != null && say("adv_eat", true))){
			say("hungry", true);
		}
	}

	public static void onStarving(){
		say("starving", true);
	}

	public static void onDeath(){
		say("death", true);
	}
}
