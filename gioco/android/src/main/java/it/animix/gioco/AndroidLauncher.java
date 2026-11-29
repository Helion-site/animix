package it.animix.gioco;

import android.os.Bundle;

import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;

import animix.AnimixGioco;
import animix.Opzioni;

/** Avvio sul telefono Android. Tutto il gioco è nel modulo core. */
public class AndroidLauncher extends AndroidApplication {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AndroidApplicationConfiguration config = new AndroidApplicationConfiguration();
        config.useImmersiveMode = true;
        initialize(new AnimixGioco(new Opzioni()), config);
    }
}
