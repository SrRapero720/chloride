Every setting Chloride adds to the video settings, screen by screen, with its id. Modpack makers lock a setting by
writing its id in `lockedOptions`, in `config/chloride-client.toml`: it stays visible, greyed out, and keeps the
value of the config file the pack ships.

```toml
lockedOptions = ["chloride:fast_chests", "chloride:enable_zoom", "sodium:general.vsync", "iris:all"]
```

- `chloride:all` locks every setting of this file, and `modid:all` every setting of another mod.
- The names are the English ones, as the game shows them.
- A mark like `[26.2]` or `[1.20.1 to 26.1.2]` says on which Minecraft versions a setting exists. A setting without
  a mark is on every version.
- The whitelists and the Shader Packs screen only exist on Chloride's own styles, and the particle toggles are a
  separate list on _Sodium_'s. Their ids lock the same way.

`modpackMode` was removed in 2.0.0. It hid the Darkness and Zoom screens, the fog settings and the name tags. Lock
them instead:

```toml
lockedOptions = [
  "chloride:darkness_mode",
  "chloride:darkness_on_no_sky_light",
  "chloride:darkness_by_default",
  "chloride:darkness_on_overworld",
  "chloride:darkness_dimension_whitelist",
  "chloride:darkness_on_nether",
  "chloride:darkness_nether_fog_bright",
  "chloride:darkness_on_end",
  "chloride:darkness_end_fog_bright",
  "chloride:darkness_block_light_only",
  "chloride:darkness_affected_by_moon_phase",
  "chloride:darkness_new_moon_bright",
  "chloride:darkness_full_moon_bright",
  "chloride:enable_zoom",
  "chloride:max_zoom",
  "chloride:smooth_zoom",
  "chloride:fog",
  "chloride:fog_on_overworld",
  "chloride:fog_on_nether",
  "chloride:fog_on_end",
  "chloride:custom_fog",
  "chloride:fog_start",
  "chloride:fog_end",
  "chloride:fog_shape",
  "chloride:entity_nametag_rendering",
  "chloride:player_nametag_rendering",
  "chloride:item_nametag_rendering"
]
```

# General
Screen of _Sodium_ (_Embeddium_ on 1.20.1), Chloride adds these settings to it.
- Fullscreen: `chloride:full_screen`
- VSync: `chloride:v_sync`
- Disable Borderless optimization: `chloride:disable_borderless_optimizations`
- True Brightness: `chloride:true_brightness`
- Distortion Effects: `chloride:screen_effect_scale`
- [26.2] Graphics API Hotswap: `chloride:hotswap`

# Performance
Screen of _Sodium_ (_Embeddium_ on 1.20.1), Chloride adds these settings to it.
- Fast Chests: `chloride:fast_chests`
- [1.20.1 to 26.1.2] Fast Beds: `chloride:fast_beds`

# Overlay
- Overlay Scale: `chloride:overlay_scale`
- Overlay Contrast: `chloride:overlay_contrast`
- Show FPS: `chloride:fps_display_mode`
- Show System Stats: `chloride:fps_display_system_mode`
- Show Active Engine: `chloride:overlay_engine`
- Show Total Memory: `chloride:overlay_total_memory`
- Horizontal Alignment (FPS): `chloride:fps_display_align`
- Vertical Alignment (FPS): `chloride:fps_display_valign`
- Horizontal Margin (FPS): `chloride:fps_display_margin`
- Vertical Margin (FPS): `chloride:fps_display_vmargin`
- Transparency (FPS): `chloride:fps_display_transparency`
- Show Coordinates: `chloride:overlay_coordinates`
- Coordinate Colors: `chloride:overlay_coordinate_colors`
- Show Rotation in New Line: `chloride:overlay_rotation_line`
- Rotation Transparency: `chloride:overlay_rotation_transparency`
- Horizontal Alignment (Coordinates): `chloride:overlay_coords_align`
- Vertical Alignment (Coordinates): `chloride:overlay_coords_valign`
- Horizontal Margin (Coordinates): `chloride:overlay_coords_margin`
- Vertical Margin (Coordinates): `chloride:overlay_coords_vmargin`
- Transparency (Coordinates): `chloride:overlay_coords_transparency`
- Show Biome: `chloride:overlay_biome`
- Color by Biome: `chloride:overlay_biome_colors`
- Horizontal Alignment (Biome): `chloride:overlay_biome_align`
- Vertical Alignment (Biome): `chloride:overlay_biome_valign`
- Horizontal Margin (Biome): `chloride:overlay_biome_margin`
- Vertical Margin (Biome): `chloride:overlay_biome_vmargin`
- Transparency (Biome): `chloride:overlay_biome_transparency`
- Light on Change (Biome): `chloride:overlay_biome_light_change`
- Show Running: `chloride:overlay_running`
- Horizontal Alignment (Running): `chloride:overlay_running_align`
- Vertical Alignment (Running): `chloride:overlay_running_valign`
- Horizontal Margin (Running): `chloride:overlay_running_margin`
- Vertical Margin (Running): `chloride:overlay_running_vmargin`
- Transparency (Running): `chloride:overlay_running_transparency`
- Light on Change (Running): `chloride:overlay_running_light_change`

# Interface
- Font Shadows: `chloride:font_shadows`
- Hide JEI/REI/EMI until Searching: `chloride:hide_jremi`
- Hide hint message: `chloride:hide_jremihint`
- Advanced Item Tooltips: `chloride:advanced_tooltips`
- Toasts: `chloride:toasts`
- Advancement Toasts: `chloride:toasts_advancements`
- Recipe Toasts: `chloride:toasts_recipes`
- System Toasts: `chloride:toasts_system`
- Tutorial Toasts: `chloride:toasts_tutorial`
- Borderless on F11: `chloride:borderless_attach_mode_f11`
- Fast Language Reload: `chloride:fast_language_reload`
- Persistent Profiler Pie: `chloride:profiler_pie`
- Steady Debug Screen: `chloride:steady_debug`
- Debug Screen Refresh: `chloride:steady_debug_interval`

# World
- Sky Blue band: `chloride:blue_band`
- Sky: `chloride:sky_dome`
- Sun: `chloride:sky_sun`
- Moon: `chloride:sky_moon`
- Stars: `chloride:sky_stars`
- Biome Sky Colors: `chloride:biome_sky_colors`
- Global Sky Fog: `chloride:fog`
- Overworld Sky Fog: `chloride:fog_on_overworld`
- Nether Sky Fog: `chloride:fog_on_nether`
- End Sky Fog: `chloride:fog_on_end`
- Custom Fog: `chloride:custom_fog`
- Custom Fog Start: `chloride:fog_start`
- Custom Fog End: `chloride:fog_end`
- Custom Fog Shape: `chloride:fog_shape`
- Leaves Culling: `chloride:leaves_culling`
- Cloud Height: `chloride:clouds_height`
- [1.20.1 to 26.3] Void Horizon Height: `chloride:lower_void_horizon`
- Far Skybox: `chloride:far_skybox`
- Piston Push: `chloride:piston_push`
- Light Updates: `chloride:light_updates`
- Light Updates Reminder: `chloride:light_updates_warning`
- Shadowyness: `chloride:shadowyness`
- Only Path Blocks: `chloride:shadowy_only_paths`
- Vanilla Path Lighting: `chloride:vanilla_path_lighting`
- Weather: `chloride:weather`
- Rain Sound: `chloride:weather_sound`
- Weather Darkening: `chloride:weather_darkening`
- Lightning Flashes: `chloride:weather_flash`
- Texture Animations: `chloride:texture_animations`
- Water Animation: `chloride:water_animation`
- Lava Animation: `chloride:lava_animation`
- Fire Animation: `chloride:fire_animation`
- Portal Animation: `chloride:portal_animation`
- Sculk Animation: `chloride:sculk_animation`
- Other Animations: `chloride:other_animations`
- [1.20.1 1.21.1] Chunk Fade in: `chloride:chunk_fade_speed`

# Darkness
- Darkness Level: `chloride:darkness_mode`
- Enable on SkyLess dimensions: `chloride:darkness_on_no_sky_light`
- Enable in Other dimensions: `chloride:darkness_by_default`
- Enable on Overworld: `chloride:darkness_on_overworld`
- Dimension Whitelist: `chloride:darkness_dimension_whitelist`
- Enable on Nether: `chloride:darkness_on_nether`
- Nether Fog Brightness: `chloride:darkness_nether_fog_bright`
- Enable on End: `chloride:darkness_on_end`
- End Fog Brightness: `chloride:darkness_end_fog_bright`
- Block light only: `chloride:darkness_block_light_only`
- Use Moon Phases: `chloride:darkness_affected_by_moon_phase`
- New Moon Bright (min): `chloride:darkness_new_moon_bright`
- Full Moon Bright (max): `chloride:darkness_full_moon_bright`

# Particles
- Rain Particles: `chloride:rain_particles`
- Rain Drop Particles: `chloride:rain_drop_particles`
- Block Cracking Particles: `chloride:cracking_block_particles`
- Block Breaking Particles: `chloride:destroyed_block_particles`
- Particle List, one toggle per particle of every mod: `chloride:particle/<mod id>/<particle>`, like
  `chloride:particle/minecraft/flame`

# Entities
- Nametag on Entities: `chloride:entity_nametag_rendering`
- Nametag on Players: `chloride:player_nametag_rendering`
- Nametag on Item Frames: `chloride:item_nametag_rendering`
- Armor Stands: `chloride:armor_stand_rendering`
- Item Frames: `chloride:item_frame_rendering`
- Paintings: `chloride:painting_rendering`
- Enchanting Table Book: `chloride:enchanting_book_rendering`
- Beacon Beam: `chloride:beacon_beam_rendering`
- Limit Beacon Beam Height: `chloride:beacon_beam_limit`
- Max Entity Distance: `chloride:entity_distance_culling`
- Entity Limit: `chloride:entity_limit`
- Entities Max Distance (Horizontal): `chloride:entity_culling_distance_x`
- Entities Max Distance (Vertical): `chloride:entity_culling_distance_y`
- Entity Whitelist: `chloride:entity_culling_whitelist`
- Max Monster Distance: `chloride:monster_distance_culling`
- Monsters Max Distance (Horizontal): `chloride:monster_culling_distance_x`
- Monsters Max Distance (Vertical): `chloride:monster_culling_distance_y`
- Monster Whitelist: `chloride:monster_culling_whitelist`
- Max Block Entity Distance: `chloride:tile_entity_distance_culling`
- Block Entities Max Distance (Horizontal): `chloride:tile_entity_culling_distance_x`
- Block Entities Max Distance (Vertical): `chloride:tile_entity_culling_distance_y`
- Block Entity Whitelist: `chloride:tile_entity_culling_whitelist`

# Player
- Fast Sneak: `chloride:fast_sneak`
- FOV Effects: `chloride:fov_effect_scale`
- Clear Spectator: `chloride:clear_spectator`

# Zoom
- Enable Zoom: `chloride:enable_zoom`
- Max Zoom: `chloride:max_zoom`
- Smooth Animation: `chloride:smooth_zoom`

# Shader Packs
Screen of _Iris_ (_Oculus_ on 1.20.1), which Chloride draws inside the video settings on its own styles.
- Enable Shaderpack: `chloride:shaders_enabled`
- Open Shader Pack Folder...: `chloride:open_shader_folder`
- Download Shaders: `chloride:download_shaders`
- Shader Pack Settings...: `chloride:shader_settings`
- Shader Packs: `chloride:shader_pack`
