# Where the sounds come from

Shots, blasts, engines, rotors, tracks and metal are made of live recordings by the scripts beside this file. Every recording is in the public domain (CC0): nobody has to be named, and here they are all the same, with thanks.

What is drawn and not recorded: the turning note of a turbine, the hum of the electric motors, rails, plasma, the tones of the radio and of the pocket computer.

## Guns

**The Free Firearm Sound Library**, recorded by Ben Jaszczak, Brian Nelson, Kevin Heras and Matthew Nanney, CC0: <https://opengameart.org/content/the-free-firearm-sound-library>. Single takes as cut for <https://github.com/blkpanfa/sidekick-sounds>. The cannons of tanks and aircraft are these rifles and shotguns slowed down and laid over one another, with the thump of the air added.

**Medieval Sound Effects**, Ben Jaszczak and Brian Nelson (Still North Media), CC0: <https://opengameart.org/content/medieval-sound-effects-weapon-textures>.

## Machines, weather, metal

From **freesound.org**, each clip marked CC0 in the list of <https://github.com/karolpiczak/ESC-50>; clips of that collection with any other mark are not used:

- plane.wav, by UncleSigmund: <https://freesound.org/people/UncleSigmund/sounds/36929/>
- car-horn.wav, by krissyeliot: <https://freesound.org/people/krissyeliot/sounds/125520/>
- Chainsaw - Tree cases.WAV, by Ohrwurm: <https://freesound.org/people/Ohrwurm/sounds/68391/>
- police.wav, by guitarguy1985: <https://freesound.org/people/guitarguy1985/sounds/70936/>
- Motorbike Idling.wav, by lmbubec: <https://freesound.org/people/lmbubec/sounds/119455/>
- Diesel Truck Idling Front.wav, by ibirdfilm: <https://freesound.org/people/ibirdfilm/sounds/128160/>
- 20120202 Bangkok Thunderstorm, by kijjaz: <https://freesound.org/people/kijjaz/sounds/144891/>
- helicopter.wav, by soundingoffagain: <https://freesound.org/people/soundingoffagain/sounds/150979/>
- Car Engine Idling.wav, by jpkweli: <https://freesound.org/people/jpkweli/sounds/154758/>
- On a train in Argentina, between two wagons. Metal pieces are squeaking, by felix.blume: <https://freesound.org/people/felix.blume/sounds/165845/>
- Helicopter Fly By, by altfuture: <https://freesound.org/people/altfuture/sounds/175000/>
- engine2_idle_loop2.wav, by ReadeOnly: <https://freesound.org/people/ReadeOnly/sounds/186936/>
- Whelen WPS-3016 Siren.mp3, by 2887679652: <https://freesound.org/people/2887679652/sounds/133989/>
- Lightening.wav, by chrscrwfrd18: <https://freesound.org/people/chrscrwfrd18/sounds/156999/>
- sea waves atmo.wav, by monotraum: <https://freesound.org/people/monotraum/sounds/208810/>
- ps_fast_flighby_01.wav, by laribum: <https://freesound.org/people/laribum/sounds/215447/>
- Diesel-drive2.wav, by fastson: <https://freesound.org/people/fastson/sounds/243773/>
- Diesel-drive.wav, by fastson: <https://freesound.org/people/fastson/sounds/243783/>

From **OpenGameArt.org**, packs marked CC0:

- 100 cc0 metal and wood sfx: <https://opengameart.org/sites/default/files/100-CC0-wood-metal-SFX.zip>
- 75 cc0 breaking falling hit sfx: <https://opengameart.org/sites/default/files/sfx_breaking_and_falling.zip>
- cardoorsfx: <https://opengameart.org/sites/default/files/door_closing.wav>
- chain winch sounds: <https://opengameart.org/sites/default/files/winch.zip>
- chunky explosion: <https://opengameart.org/sites/default/files/Chunky%20Explosion.mp3>
- metal interactions: <https://opengameart.org/sites/default/files/metal_interactions.7z>
- steam release sounds: <https://opengameart.org/sites/default/files/steam_hisses.zip>
- various sound effects 0: <https://opengameart.org/sites/default/files/dull_explosion.wav>
- various sound effects: <https://opengameart.org/sites/default/files/sounds_8.zip>
- 2 gun reloads: <https://opengameart.org/sites/default/files/gun_reload_-_starninjas.zip>
- 25 cc0 bang firework sfx: <https://opengameart.org/sites/default/files/25-CC0-bang-sfx.zip>
- battle at sea: <https://opengameart.org/sites/default/files/cannon_hit_1.ogg>
- cannon fire: <https://opengameart.org/sites/default/files/cannon_fire_0.ogg>
- gun reload sound effects: <https://opengameart.org/sites/default/files/clipload1.wav>
- gun reload sounds: <https://opengameart.org/sites/default/files/assaultriflereload1_0.wav>
- handgun reload sound effect: <https://opengameart.org/sites/default/files/reload.wav>
- helicopter sfx: <https://opengameart.org/sites/default/files/heli_0.ogg>
- iron door: <https://opengameart.org/sites/default/files/iron_door_0.ogg>
- mechanical sounds: <https://opengameart.org/sites/default/files/clank1.wav>
- metal impact sounds: <https://opengameart.org/sites/default/files/bong1.wav>
- ship sinking: <https://opengameart.org/sites/default/files/ship_destroyed_0.ogg>
- shotgun reload sound effects: <https://opengameart.org/sites/default/files/shotgunsounds.zip>

## How they are made

`lib.py` reads a recording, `kit.py` has the tools (a harder attack, the room outdoors, the same from afar, a loop without a seam), and then `heavy.py` makes guns and blasts, `engines.py` everything that turns, `misc.py` doors, loaders, launches and tyres, `last.py` the sonic boom and the ring in the ears. `install.py <tree>` puts them into the mod and writes `sounds.json`. The recordings themselves are not kept here: the folder with them is named by the variable `SND`.

How far a sound carries, how late it comes and what it turns into on the way is not in the files: see `client/sound/Ear.java` and `Hum.java`.
