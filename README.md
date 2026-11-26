<p align="center" style="text-align: center;">
<a href="https://www.curseforge.com/projects/931925"><img src="https://cf.way2muchnoise.eu/931925.svg?badge_style=for_the_badge" alt="CurseForge downloads"></a>
<a href="https://www.curseforge.com/projects/931925"><img src="https://img.shields.io/curseforge/v/931925?style=for-the-badge&label=CURSEFORGE&labelColor=2d2d2d&color=e04e14" alt="CurseForge"></a>
<a href="https://modrinth.com/mod/chloride"><img src="https://img.shields.io/modrinth/v/chloride?style=for-the-badge&logo=modrinth&label=MODRINTH&color=1bd96a" alt="Modrinth"></a>
<a href="https://discord.gg/cuYAzzZ"><img src="https://img.shields.io/discord/486853064284831744?style=for-the-badge&logo=discord&logoColor=white&label=DISCORD&color=7289DA" alt="Discord"></a>
</p>

<h1 style="color: #2FBF2F;"><strong>🧂 OVERVIEW</strong></h1>

Chloride is a performance and quality-of-life addon for _Sodium_. It adds the settings _Sodium_ leaves out: culling
by distance, borderless fullscreen, True Darkness, fog and sky controls, HUD overlays, a zoom key and new settings
screens with search, undo and reset. Everything lives inside the video settings, making _Sodium_ a tasteful
experience (`NaCl`).

Supports NeoForge and Fabric on Minecraft 1.21.1, 1.21.11, 26.1.2, 26.2 and 26.3 with _Sodium_, and Forge on 1.20.1
with _Embeddium_. It is a client mod: servers don't need it.

<h1 style="color: #2FBF2F;"><strong>🛠️ FEATURES</strong></h1>

\* Not on every Minecraft version, the entry says where.

<h3 style="color: #2FBF2F;"><strong>⚡ Performance</strong></h3>

- 🐄 Distance culling for entities, monsters and block entities, each with its own range and whitelist
  (`minecraft:bat` for one, `create:all` for a whole mod), plus a limit of entities drawn at once
- 🌿 Leaves culling in five levels, from only the leaves buried deep inside a tree to every hidden face. It also
  hides the extra planes of Better Leaves resource packs
- 📦 Fast Chests and Fast Beds: solid block models instead of animated ones\* (the game already does it for beds
  from 26.2)
- 🎞️ Texture animation toggles: all of them, or only water, lava, fire, portal, sculk or the rest
- 🗿 Render toggles for armor stands, item frames, paintings, the enchanting table book and the beacon beam
- ✨ Particle toggles for rain, splashes and block breaking, and a searchable list with every particle of every mod
- 🔦 Hides the JEI, REI or EMI item list until you type in its search bar
- 🌎 Fast language reload, in less than a second
- 🔳 Font shadows toggle, which helps on screens full of text
- 💡 Light Updates toggle for benchmarks and screenshots

<h3 style="color: #2FBF2F;"><strong>🖥️ Window</strong></h3>

- 🪟 Borderless fullscreen next to windowed and fullscreen: instant alt-tab and no black screen. F11 can cycle
  through the three, or keep its vanilla behavior
- 🔄 Adaptive V-Sync: syncs like V-Sync, but tears instead of stalling when a frame arrives late
- 🔁 Live switch between OpenGL and Vulkan without restarting the game\* (26.2)

<h3 style="color: #2FBF2F;"><strong>🌍 World</strong></h3>

- 🕯️ True Darkness: five levels of real darkness, per dimension, with moon phases and a block-light-only mode
- 🌁 Fog toggles per dimension, a custom fog with its own start, end and shape, and the blue band of the horizon
- 🌤️ Sky toggles: sky, sun, moon, stars and biome sky colors
- 🌧️ Weather toggles: all of it at once, or only the rain sound, the darkening or the lightning flashes
- ☁️ Clouds height, void horizon height and a far skybox
- 👁️ Chunk Fade In: new chunks fade in from the fog color instead of popping in\* (1.20.1 and 1.21.1, the game has
  its own from 1.21.11)
- 🔆 Extended Brightness, from the vanilla 100% up to Fullbright
- 🛤️ Shadowyness: brings back the vanilla shadows on path blocks, slabs and stairs
- 🧱 Piston Push toggle, to make pistons snap to their final state

<h3 style="color: #2FBF2F;"><strong>🧮 HUD</strong></h3>

- 📊 Overlays for FPS (current, average and minimum, GPU and memory usage), coordinates, biome and sprinting, each
  one with its own position, margins and transparency
- 🐞 Steady Debug Screen (F3 refreshes on an interval), a persistent profiler pie and advanced item tooltips that
  stay on after a restart
- 🍞 Toast toggles: all of them, or only advancements, recipes, system or tutorial

<h3 style="color: #2FBF2F;"><strong>🎮 Player</strong></h3>

- 🔍 Zoom key with scroll to zoom further and a smooth animation
- 👟 Fast Sneak (no camera smoothing), Clear Spectator (no creeper or enderman screen effects) and sliders for the
  distortion and FOV effects

<h3 style="color: #2FBF2F;"><strong>⚙️ Settings screens</strong></h3>

- 🎨 Four styles next to _Sodium_'s own: Chloride, Reese, Populi and Vanilla. One button switches between them
- 🔎 Search across every mod, undo and reset per option, Reset All, and nothing is saved until you press Apply
- 🌈 Shader Packs page inside the settings: toggle, pack list, pack settings and install by dropping the file
  (needs _Iris_, or _Oculus_ on 1.20.1)
- 🔒 Modpack makers can lock any setting, see FOR USERS

<h1 style="color: #2FBF2F;"><strong>🧩 COMPATIBILITY</strong></h1>

<table width="100%" style="width: 100%">
  <tr><th>Minecraft</th><th>Loaders</th><th>Requires</th></tr>
  <tr><td>1.20.1</td><td>Forge</td><td>Embeddium</td></tr>
  <tr><td>1.21.1</td><td>NeoForge, Fabric</td><td>Sodium 0.8.12 or newer</td></tr>
  <tr><td>1.21.11</td><td>NeoForge, Fabric</td><td>Sodium 0.8.13 or newer</td></tr>
  <tr><td>26.1.2</td><td>NeoForge, Fabric</td><td>Sodium 0.9.1 or newer</td></tr>
  <tr><td>26.2</td><td>NeoForge, Fabric</td><td>Sodium 0.9.2 or newer</td></tr>
  <tr><td>26.3</td><td>NeoForge, Fabric</td><td>Sodium 0.9.3 or newer</td></tr>
</table>

- ✅ Works together with _Iris_ / _Oculus_, _JEI_, _REI_, _EMI_, _Sable_ and _Valkyrien Skies_, where they exist
  for your Minecraft version
- ⚠️ With _Just Zoom_, _Zume_, _Ok Zoomer_, _Zoomify_ or _ZoomLens_ installed, Chloride's zoom turns itself off
- ⚠️ With _Enhanced Block Entities_ installed, Fast Chests turns itself off
- ❌ Incompatible with _Cubes Without Borders_ (both replace the same fullscreen setting) and _Smooth Skies_ (its
  features are already here)

<h1 style="color: #2FBF2F;"><strong>🎮 CREATE YOUR SERVER AT LOW PRICES</strong></h1>

KineticHosting, our partners in hosting solutions, are great to make a server and play with your friends. Use the
code `WATERMoDS` for a discount.

[![KineticHosting sponsor code WATERMoDS](https://media.forgecdn.net/banner/console-affiliation-banners/banner_8ee65523-4b2b-41b3-a719-65528534b1c8.png "KineticHosting sponsor code WATERMoDS")](https://www.kinetichosting.net/game-servers/minecraft/order)

<h1 style="color: #2FBF2F;"><strong>⁉️ FAQ</strong></h1>

- **¿Do I need Sodium?**
  - *Yes. Chloride adds to Sodium's settings and renderer (Embeddium on 1.20.1), it doesn't replace them*
- **¿Does it go on the server?**
  - *No. Chloride is a client mod, and a server ignores it*
- **¿Where are the settings?**
  - *In Options > Video Settings. Chloride's pages sit next to Sodium's, and its style button is at the top left*
- **¿Why is a setting greyed out and won't change?**
  - *Your modpack locked it, it depends on another setting that is off, or your setup has no use for it (another
    zoom mod, a ships mod). Its description says what it needs*
- **¿What happened to Embeddium++?**
  - *It is this mod, under its new name*
- **¿Where are the dynamic lights?**
  - *They were removed some versions ago and are planned to come back, written from scratch*
- **¿Why doesn't Chunk Fade In do anything with shaders?**
  - *Shader packs draw the world with their own programs, so the fade is skipped while one is on*
- **¿Where do I report bugs?**
  - *On [GitHub Issues](https://github.com/SrRapero720/chloride/issues) or [Discord](https://discord.gg/cuYAzzZ)*

<h1 style="color: #2FBF2F;"><strong>🙋 FOR USERS</strong></h1>

Every setting is in the video settings screen. They are saved in `config/chloride-client.toml`, inside your game
folder, with a comment above every field. Edit the file while the game is closed.

<h2 style="color: #2FBF2F;"><strong>🎨 SETTINGS SCREEN STYLES</strong></h2>

The square button with the Chloride logo, at the top left of the video settings, switches to the next style:
_Sodium_, Chloride, Vanilla, Reese and Populi. The choice is remembered.

- Changes are staged: nothing is saved until you press **Apply**, and **Undo** takes them back.
- On the Chloride, Reese and Populi styles every option has its own undo and reset buttons. The Vanilla style has
  the reset one.
- **Reset All** stages the default of every option of every mod.
- The search looks into the name and the description of every option of every mod.
- Some options only exist on Chloride's styles, because _Sodium_'s screen cannot draw them: the whitelists, the
  resolution dropdown, the per-particle toggles (a separate list there) and the Shader Packs page.

<h2 style="color: #2FBF2F;"><strong>🔒 LOCK SETTINGS IN A MODPACK</strong></h2>

`lockedOptions` takes the ids of the settings players must not change. A locked setting stays visible, greyed out,
and keeps the value of the config file you ship:

```toml
lockedOptions = ["chloride:fast_chests", "chloride:enable_zoom", "sodium:general.vsync", "iris:all"]
```

- `modid:all` locks every setting of that mod, and `chloride:all` every setting of Chloride.
- The id of one setting of Chloride is its name in the
  [page sources](https://github.com/SrRapero720/chloride/tree/1.21.1/common/src/main/java/me/srrapero720/chloride/impl/sodium/pages)
  written in `snake_case`: `id("leavesCulling")` is `chloride:leaves_culling`.
- It works on the settings of any mod listed in the video settings, not only on Chloride's.
- A particle toggle is `chloride:particle/<mod id>/<particle>`, like `chloride:particle/minecraft/flame`.
- The lock covers the video settings and the F11 key. Settings that another screen also offers (the vanilla
  Accessibility screen, the keys of _Iris_) can still be changed from there.
- `modpackMode = true` hides the True Darkness and Zoom pages and the fog and name tag groups, while the values
  of the file still apply.

<h2 style="color: #2FBF2F;"><strong>📋 WHITELISTS</strong></h2>

The culling whitelists, the True Darkness dimensions and the disabled particles are lists of ids. `minecraft:ghast`
names one entry and `alexsmobs:all` every entry of that mod. Edit them from Chloride's settings screens, or in the
config file:

```toml
[entities.culling]
  entityWhitelist = ["create:all", "minecraft:armor_stand"]
```

<h1 style="color: #2FBF2F;"><strong>💻 FOR DEVELOPERS</strong></h1>

Chloride's settings screens can draw option types _Sodium_ doesn't have: text boxes, dropdowns, lists of ids and
action buttons. Any mod can use them through `SaltyConfigBuilder`, an extension of _Sodium_'s config API in the
package `me.srrapero720.chloride.api.config`. Everything outside it is internal and changes without notice, except
the events listed under GOOD TO KNOW.

<h2 style="color: #2FBF2F;"><strong>📦 SETUP</strong></h2>

Compile against the jar of your loader and Minecraft version, from the Modrinth Maven. The version is the _version
number_ shown on the page of that file. The license doesn't allow bundling Chloride inside your jar, so keep it
compile-only and let players install it.

```groovy
repositories {
    maven {
        url = 'https://api.modrinth.com/maven'
        content { includeGroup 'maven.modrinth' }
    }
}

dependencies {
    compileOnly "maven.modrinth:chloride:<version number>"    // NEOFORGE, AND FABRIC FROM 26.1
    modCompileOnly "maven.modrinth:chloride:<version number>" // FABRIC UP TO 1.21.11 (LOOM REMAPS IT)
}
```

Your options are registered the way _Sodium_ asks for: a class implementing `ConfigEntryPoint`, named in your mod
metadata. In `neoforge.mods.toml`:

```toml
[modproperties.yourmod]
    "sodium:config_api_user" = "com.example.ExampleConfig"
```

And in `fabric.mod.json`:

```json
"entrypoints": {
  "sodium:config_api_user": [ "com.example.ExampleConfig" ]
}
```

<h2 style="color: #2FBF2F;"><strong>🧩 HOW IT WORKS</strong></h2>

The `ConfigBuilder` _Sodium_ hands to `registerConfigLate` always implements `SaltyConfigBuilder` while Chloride is
installed, so `SaltyConfigBuilder.of(builder)` is a safe cast. Two rules follow from how the screens work:

- **Check `SaltyConfigBuilder.available()` first.** It is true while the player uses one of Chloride's styles. On
  _Sodium_'s own style the extended options cannot be drawn, so don't register them there. _Sodium_ calls
  `registerConfigLate` again every time the player switches style, and your code picks the right branch each time.
- **Keep Chloride optional.** When Chloride is not installed its classes don't exist. Ask your loader whether the
  mod `chloride` is present, and keep every use of the Salty API in a class of its own that only loads then.

An extended option is added to a _Sodium_ option group like any other. _Sodium_ stores a placeholder with its name,
tooltip and enabled state, and the value lives on Chloride's side. For the player it behaves like every other
option: staged until Apply, with undo, reset and Reset All, found by the search, and locked by `lockedOptions`.

<h2 style="color: #2FBF2F;"><strong>🎛️ OPTION TYPES</strong></h2>

<table width="100%" style="width: 100%">
  <tr><th>Method</th><th>Value</th><th>Drawn as</th></tr>
  <tr><td><code>createStringOption</code></td><td><code>String</code></td><td>An edit box on the option row</td></tr>
  <tr><td><code>createChoiceOption</code></td><td>One <code>String</code> out of a set</td><td>A dropdown, or one flag row per value</td></tr>
  <tr><td><code>createIdentifierListOption</code></td><td><code>List&lt;ResourceLocation&gt;</code></td><td>A foldable list with a row per entry and one to add more</td></tr>
  <tr><td><code>createActionOption</code></td><td>None</td><td>A button that runs something</td></tr>
  <tr><td><code>createDropdownEnumOption</code></td><td>An enum</td><td>A dropdown here, Sodium's own control on its screen</td></tr>
</table>

Every builder shares these setters:

- `setName` and `setTooltip`: required.
- `setEnabled` or `setEnabledProvider(provider, dependencies...)`: the same ones _Sodium_ has. The provider runs
  again when one of the options it depends on changes.
- `setStorageHandler`: runs once after Apply wrote the option through its binding, however many options share the
  handler. Save your config file there.
- `setFileDrop`: takes the files the player drops on the settings screen while the option is on show.

The three that hold a value add `setDefaultValue` and `setBinding(save, load)`, both required. After saving, the
value is read back through `load`, so a binding that clamps or refuses a value shows what it really kept.

- `StringOptionBuilder.setMaxLength`: the characters the edit box accepts, 64 by default.
- `ChoiceOptionBuilder.setEntries`: a supplier of the values, asked again every time the list is rebuilt, so the
  set can change while the screen is open.
- `ChoiceOptionBuilder.setStyle`: `DROPDOWN` (the default) or `RADIO`, one flag row per value.
- `ActionOptionBuilder.setAction`: required. `setLabel` changes the text of the button.

`createDropdownEnumOption` is different: it returns _Sodium_'s own `EnumOptionBuilder`. The option is a regular one
that works on every screen, and only its looks change on Chloride's. It needs no `available()` check.

<h2 style="color: #2FBF2F;"><strong>✍️ EXAMPLE</strong></h2>

```java
public final class ExampleConfig implements ConfigEntryPoint {
    @Override
    public void registerConfigLate(final ConfigBuilder builder) {
        final OptionGroupBuilder group = builder.createOptionGroup();
        // ... YOUR REGULAR SODIUM OPTIONS

        // THE SALTY API STAYS IN ITS OWN CLASS, WHICH ONLY LOADS WHILE CHLORIDE IS INSTALLED
        if (ExampleMod.CHLORIDE_INSTALLED) ExampleSaltyOptions.add(builder, group);

        builder.registerOwnModOptions().addPage(builder.createOptionPage()
                .setName(Component.literal("Example"))
                .addOptionGroup(group));
    }
}

final class ExampleSaltyOptions {
    private static final ResourceLocation GREETING = ResourceLocation.fromNamespaceAndPath("example", "greeting");
    private static final ResourceLocation THEME = ResourceLocation.fromNamespaceAndPath("example", "theme");
    private static final ResourceLocation IGNORED = ResourceLocation.fromNamespaceAndPath("example", "ignored");
    private static final ResourceLocation FOLDER = ResourceLocation.fromNamespaceAndPath("example", "folder");

    static void add(final ConfigBuilder builder, final OptionGroupBuilder group) {
        // SODIUM'S OWN SCREEN CANNOT DRAW THESE
        if (!SaltyConfigBuilder.available()) return;
        final SaltyConfigBuilder salty = SaltyConfigBuilder.of(builder);

        group.addOption(salty.createStringOption(GREETING)
                .setName(Component.literal("Greeting"))
                .setTooltip(Component.literal("Text shown when you join a world"))
                .setStorageHandler(ExampleMod::saveConfig)
                .setDefaultValue("Hello")
                .setMaxLength(32)
                .setBinding(value -> ExampleMod.greeting = value, () -> ExampleMod.greeting));

        group.addOption(salty.createChoiceOption(THEME)
                .setName(Component.literal("Theme"))
                .setTooltip(Component.literal("Colors of the example screen"))
                .setStorageHandler(ExampleMod::saveConfig)
                .setEntries(() -> List.of("light", "dark", "amoled"))
                .setDefaultValue("dark")
                .setBinding(value -> ExampleMod.theme = value, () -> ExampleMod.theme));

        group.addOption(salty.createIdentifierListOption(IGNORED)
                .setName(Component.literal("Ignored entities"))
                .setTooltip(Component.literal("Entities the example leaves alone"))
                .setStorageHandler(ExampleMod::saveConfig)
                .setDefaultValue(List.of(ResourceLocation.withDefaultNamespace("bat")))
                .setBinding(value -> ExampleMod.ignored = value, () -> ExampleMod.ignored));

        group.addOption(salty.createActionOption(FOLDER)
                .setName(Component.literal("Example folder"))
                .setTooltip(Component.literal("Opens the folder of the example files"))
                .setLabel(Component.literal("Open"))
                .setAction(ExampleMod::openFolder));
    }
}
```

<h2 style="color: #2FBF2F;"><strong>📂 FILE DROPS</strong></h2>

`setFileDrop` works on every extended option, action buttons included. When the player drops files on the settings
screen, the first enabled option on show with a handler takes them, and the list is rebuilt afterwards. It is how
the Shader Packs page installs a pack.

```java
salty.createChoiceOption(PACK)
        .setStyle(ChoiceOptionBuilder.Style.RADIO)
        .setEntries(ExampleMod::installedPacks)
        .setFileDrop(files -> files.forEach(ExampleMod::installPack))
        // ... NAME, TOOLTIP, DEFAULT AND BINDING
```

The handler runs on the render thread, inside a window callback. Catch what your file handling can throw, and keep
heavy copies off that thread.

<h2 style="color: #2FBF2F;"><strong>🪄 PAGES OF OTHER MODS</strong></h2>

Two calls change what another mod registered. They are how Chloride brings the shader pack selection of _Iris_
into the settings instead of jumping to its screen. Use them only while `available()` is true.

- `hideOption(id)`: hides an option, and its group too when nothing else is left in it. Don't hide an option that
  another one depends on, or the last option of a page: _Sodium_ refuses to build that config and the game stops.
- `replacePage(configId, name, page)`: shows your page in place of the page `name` of the mod `configId`. The name
  is matched against the component the mod registered, so it breaks if that mod renames its page.

Call them inside `registerConfigLate`, before the other mod builds its pages. Entry points run in no fixed order,
so Chloride itself hooks the entry point of _Iris_ for that.

<h2 style="color: #2FBF2F;"><strong>📌 GOOD TO KNOW</strong></h2>

- Option ids are unique across every mod in the video settings, extended options included.
- A required setter left out fails as soon as the option is added to its group, with a message naming it.
- The Salty API needs the config API of _Sodium_, so it is for Minecraft 1.21.1 and newer. On 1.20.1
  (_Embeddium_) Chloride keeps it to its own pages.
- `ResourceLocation` is `Identifier` from Minecraft 1.21.11 on, in the API too.
- NeoForge only: `FastModelSettingsUpdate.ChestEvent` and `BedEvent` are posted when Fast Chests or Fast Beds
  change. They are experimental.

<h1 style="color: #2FBF2F;"><strong>💰 DONATIONS</strong></h1>

Thank you for using Chloride! 🫶 Every donation, big or small, helps us keep it free, updated and growing with every
new Minecraft version.

[![Support me on Patreon](https://img.shields.io/badge/Patreon-F96854?style=for-the-badge&logo=patreon&logoColor=white)](https://patreon.com/SrRapero720)
[![Support me via Paypal](https://img.shields.io/badge/PayPal-00457C?style=for-the-badge&logo=paypal&logoColor=white)](https://paypal.me/SrRapero720)
[![Support me on Ko-Fi](https://img.shields.io/badge/Ko--fi-F16061?style=for-the-badge&logo=ko-fi&logoColor=white)](https://ko-fi.com/srrapero720)
[![Support me via Revolut](https://img.shields.io/badge/REVOLUT-DONATE%20DIRECTLY-191C1F?style=for-the-badge&logo=revolut&logoColor=black&labelColor=ffffff)](https://revolut.me/srrap720)

<h1 style="color: #2FBF2F;"><strong>⚖️ LICENSE</strong></h1>

Chloride is under the
[_Defensive Public Source (Non-Commercial) License v1.0.1_](https://github.com/SrRapero720/chloride/blob/1.21.1/LICENSE.md).
Copyright SrRapero720 (https://github.com/SrRapero720).

Permitted non-commercial usage (included and not limited to modpacks or server packs). Commercial use is forbidden;
contact us to use Chloride for commercial purposes.

The libraries Chloride ships keep their own licenses.
