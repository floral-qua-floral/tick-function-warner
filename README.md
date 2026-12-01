# Tick Function Warner

## Availability

It's only available for Fabric because that's what I enjoy developing with. It's such a simple mod that it will work perfectly with Sinytra Connector; that's how I'll be using it, personally.

It probably works on way more Minecraft versions than just 1.21.1, on account of how very simple it is, but I haven't tested it on other versions.

## What's the point?

Today I ran a profiler on my modpack and discovered that more than 33% of the MSPT was being taken up by command execution, specifically caused by a 'mod' (data pack) which was filtering players by NBT about 15 times in a row during a function that it registers to `#minecraft:tick`. This meant that the game had to fully serialize the player data (including, most problematically, the Recipe Book) about 300 times a second.

The only way I could even guess at what functions the game was running every tick was to Open to LAN to get command access, then scroll through the `/function` command's autocomplete suggestions, looking for functions with "tick" in their name. And to actually check what any of those tick functions were do, in order to identify the culprit, I needed to find the relevant mod jar, open it up in 7zip, and check out the tick function in there.

It's inconvenient!! And moreover it's just an awkward process! Why do I have to fudge it so hard, just guessing which functions are being run every tick based on their name, when the game's got that information itself? So I threw together a mod that whines and cries whenever there are any functions in `#minecraft:tick`. Then I made it so that you could add functions to tags to make it either ignore or entirely reject those functions. Then I made it so you can read the functions' commands in-game. That said, I'm pretty sure line breaks and comments (do those exist in .mcfunction...?) won't show up.

Maybe it will be useful to other people. If so, that's what it's been uploaded online for. Also, I don't want to lose access to this if I replace my computer some day.

## Functionality

Upon joining the world, you'll be notified of any unauthorized functions being added to `#minecraft:tick`. By unauthorized function, I mean literally anything, by default. Keep in mind that you'll only be notified if you have operator permissions, or if it's a Singleplayer world. Also, if datapacks get reloaded (such as by the `/reload` command), every player will be notified again.

You can look at the contents of any function registered by any datapack by using the `/viewfunction` command. When you're notified of unauthorized functions, you can click on their IDs in the message to run this command on them and peer at their contents easystyle.

Any function can be 'authorized' for ticking by adding it to the `#tickfunctionwarner:authorized_for_tick` function tag. This functionality is included in case you vet a tick function yourself, and decide that it's well-optimized enough to live another day.

Any function can also be 'banned' from ticking by adding it to the `#tickfunctionwarner:banned_from_tick` function tag. I added this in case you have a structure or biome mod or something, which might come with a tick function that doesn't do anything essential, and you want to kill it, while keeping the other features of the datapack. Any function which is in this tag will be ignored when Minecraft is preparing its list of per-tick functions. You can still call said functions manually, including by running `/function #minecraft:tick`.

You could add a function to both if you want, but doing so has no effect whatsoever; it will behave exactly the same as putting it in the banned tag only.

## Future????

I don't anticipate updating this project. I threw it together over the course of 4 and a half hours in a fit of impotent crankiness, so while I still take pride in my work, it is not what I would describe as a high-commitment project. If you would like additional features or availability on other Minecraft versions, I would encourage you to fork the project. If there's a bug, feel free to open an Issue report here, though.

## License

I don't understand licenses. Do what you want with it :)