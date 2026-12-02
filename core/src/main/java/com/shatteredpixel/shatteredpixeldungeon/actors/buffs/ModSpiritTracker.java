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

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ModSpirit;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

//drives the guardian spirit's idle chatter and situational advice
public class ModSpiritTracker extends Buff {

	{
		type = buffType.NEUTRAL;
		revivePersists = true;
		actPriority = BUFF_PRIO - 11;
	}

	private float chatterTimer = 0;
	private float championCooldown = 0;
	private float upgradeCooldown = 0;
	private float identifyCooldown = 0;
	private float upgradeHeld = 0;

	@Override
	public boolean act() {
		if (!ModSpirit.active() || !(target instanceof Hero)){
			detach();
			return true;
		}
		Hero hero = (Hero) target;

		championCooldown = Math.max(0, championCooldown - 1);
		upgradeCooldown = Math.max(0, upgradeCooldown - 1);
		identifyCooldown = Math.max(0, identifyCooldown - 1);

		//champion enemies in view
		if (championCooldown <= 0){
			for (Mob m : Dungeon.level.mobs){
				if (m.alignment != com.shatteredpixel.shatteredpixeldungeon.actors.Char.Alignment.ENEMY) continue;
				if (m.buff(ChampionEnemy.class) != null && hero.fieldOfView != null
						&& m.pos >= 0 && m.pos < hero.fieldOfView.length && hero.fieldOfView[m.pos]){
					if (ModSpirit.say("champion", false)) championCooldown = 300;
					break;
				}
			}
		}

		//advisor tips
		if (ModSpirit.isAdvisor()){
			Item sou = hero.belongings.getItem(ScrollOfUpgrade.class);
			if (sou != null && sou.isIdentified()){
				upgradeHeld++;
			} else {
				upgradeHeld = 0;
			}
			if (upgradeHeld > 200 && upgradeCooldown <= 0 && ModSpirit.say("adv_upgrade", false)){
				upgradeCooldown = 800;
			}

			if (identifyCooldown <= 0){
				int unknown = 0;
				for (Item i : hero.belongings){
					if ((i instanceof EquipableItem || i instanceof Wand) && !i.isIdentified()) unknown++;
				}
				if (unknown >= 4 && ModSpirit.say("adv_identify", false)){
					identifyCooldown = 900;
				}
			}
		}

		//idle chatter
		chatterTimer++;
		float interval = ModSpirit.CHATTER_INTERVAL[ModSpirit.chattiness()];
		if (chatterTimer >= interval * Random.Float(0.75f, 1.25f) && ModSpirit.timeSinceSpoke() > interval/3f){
			if (ModSpirit.say("chatter", false)) chatterTimer = 0;
		}

		spend(TICK);
		return true;
	}

	private static final String CHATTER     = "chatter";
	private static final String CHAMP_CD    = "champion_cd";
	private static final String UPG_CD      = "upgrade_cd";
	private static final String ID_CD       = "identify_cd";
	private static final String UPG_HELD    = "upgrade_held";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CHATTER, chatterTimer);
		bundle.put(CHAMP_CD, championCooldown);
		bundle.put(UPG_CD, upgradeCooldown);
		bundle.put(ID_CD, identifyCooldown);
		bundle.put(UPG_HELD, upgradeHeld);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		chatterTimer = bundle.getFloat(CHATTER);
		championCooldown = bundle.getFloat(CHAMP_CD);
		upgradeCooldown = bundle.getFloat(UPG_CD);
		identifyCooldown = bundle.getFloat(ID_CD);
		upgradeHeld = bundle.getFloat(UPG_HELD);
	}
}
