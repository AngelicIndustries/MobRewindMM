package industries.angelic.mobrewindmm.common;

import industries.angelic.behavioral.entity.SpawnBiomes;
import industries.angelic.mobrewindmm.common.entity.EntityElokosa;
import industries.angelic.mobrewindmm.common.entity.EntityGrottol;
import industries.angelic.mobrewindmm.common.entity.EntityLantern;
import industries.angelic.mobrewindmm.common.entity.EntityNaga;
import industries.angelic.mobrewindmm.common.savanna.Grove;
import industries.angelic.mobrewindmm.common.savanna.Savanna;
import industries.angelic.mobrewindmm.config.SpawningConfig;

public final class Habitats {

    public static final SpawnBiomes LANTERN = new SpawnBiomes(EntityLantern::habitat, SpawningConfig.lanternBiomes);
    public static final SpawnBiomes GROTTOL = new SpawnBiomes(EntityGrottol::habitat, SpawningConfig.grottolBiomes);
    public static final SpawnBiomes NAGA = new SpawnBiomes(EntityNaga::habitat, SpawningConfig.nagaBiomes);
    public static final SpawnBiomes ELOKOSA = new SpawnBiomes(EntityElokosa::habitat, SpawningConfig.elokosaBiomes);
    public static final SpawnBiomes PATROL = new SpawnBiomes(Savanna::savanna, SpawningConfig.patrolBiomes);
    public static final SpawnBiomes GROVE = new SpawnBiomes(Grove::habitat, SpawningConfig.groveBiomes);
    public static final SpawnBiomes FROSTMAW = new SpawnBiomes(FrostmawSites::snow, SpawningConfig.frostmawBiomes);

    private Habitats() {}
}
