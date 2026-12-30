package com.markov.raid;

import net.minecraftforge.fml.common.Mod;

@Mod(MarkovRaid.ID)
public class MarkovRaid {
    public static final String ID = "markovraid";

    public MarkovRaid() {
        Net.register();
    }
}
