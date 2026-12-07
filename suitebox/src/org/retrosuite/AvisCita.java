package org.retrosuite;

import android.content.*;

/** Salta 1, 2 o 3 hores abans d'una cita; també en engegar el telèfon i cada dues hores per refer les alarmes. */
public class AvisCita extends BroadcastReceiver {
    @Override public void onReceive(Context x, Intent i) {
        if (i.hasExtra("id")) Cites.avisa(x, i.getStringExtra("id"), i.getIntExtra("h", 1), i.getLongExtra("inici", 0));
        Cites.programa(x);
    }
}
