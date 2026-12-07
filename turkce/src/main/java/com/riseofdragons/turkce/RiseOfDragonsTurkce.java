package com.riseofdragons.turkce;

import net.neoforged.fml.common.Mod;

/**
 * Rise of Dragons Turkce: paketin butun Turkce cevirileri tek jar'da.
 * - assets/<mod>/lang/tr_tr.json dosyalari: diger modlarin Turkce cevirileri.
 * - berkbrain paketi: BerkBrain'in kendi icindeki mesajlarini Turkce gosterir,
 *   yapay zeka ejderhalari Turkce konusturur ve yabani yuva cokmesini duzeltir.
 *   BerkBrain kurulu degilse bu kisim hic devreye girmez (TurkceMixinPlugin).
 */
@Mod(RiseOfDragonsTurkce.ID)
public class RiseOfDragonsTurkce {
    public static final String ID = "riseofdragons_turkce";
}
