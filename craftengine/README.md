# CraftEngine pack (custom blocks)

Foodrework's custom blocks, such as the mango tree, are real server-side blocks registered by
[CraftEngine](https://modrinth.com/plugin/craftengine) (version 26.11, Paper build).

- `foodrework/pack.yml`: the pack's name and namespace (`foodrework`).
- `foodrework/configuration/`: one YAML file per tree or block set, such as `mango_tree.yml`.
- `foodrework/resourcepack/assets/foodrework/textures/block/`: the blocks' textures.

`./gradlew runServer` downloads CraftEngine and copies this pack into
`run/plugins/CraftEngine/resources/foodrework` (task `installCraftEnginePack`).
After changing it while the server runs: `./gradlew installCraftEnginePack`, then `/ce reload all`.

## The resource pack

CraftEngine builds one combined pack from this folder and the project's `resourcepack/` folder
(corn, bonus icons, the HUD shader). It writes it to
`run/plugins/CraftEngine/generated/resource_pack.zip` when the server starts or on `/ce reload all`.

To publish: `./gradlew zipResourcePack`, upload `build/resourcepack/foodrework-resourcepack.zip`
as a new GitHub release, and put its URL and SHA-1 in `run/server.properties`.

## Settings in run/plugins/CraftEngine (not tracked by git)

If the `run/` folder is ever recreated, set these again in `run/plugins/CraftEngine/config.yml`:

1. `resource-pack.merge-external-folders`: add `"../../resourcepack"`.
2. `resource-pack.workflows.default.steps`: remove (or comment out) the `upload` and `send_pack`
   steps, because the pack is hosted on GitHub Releases.
3. `resource-pack.delivery.send-on-join`: `false`, because `server.properties` sends the pack.

And in `run/plugins/CraftEngine/resources/`, CraftEngine's demo packs are turned off
(`enable: false` in their `pack.yml`): `default_assets`, `remove_shulker_head`,
`legacy_armor` and `default_feature_populator`. `default_templates` and `internal` stay on,
because our configs use their templates.

Note: on a brand-new server, start it once *before* adding our pack, so CraftEngine unpacks its
default packs. If `resources/` already has a folder in it, CraftEngine skips that step.
