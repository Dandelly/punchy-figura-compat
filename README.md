# Punchy Moves x Figura Compat (NeoForge 1.21.1)

Client-only mod. Makes Figura avatars follow Punchy! Moves animations.

## The problem it fixes
Both mods hook the same spot in `LivingEntityRenderer.render`, right after `model.setupAnim(...)`:
- Figura's `preRender` saves the vanilla bones **and draws the avatar** there.
- Punchy Moves applies its pose there.

Which runs first depends on load order. When Figura runs first, the avatar is drawn with un-animated bones.
Punchy also moves the whole body with its own `root` bone (swim tilt, leaning, riding). That bone has no
vanilla part, so Figura never sees it. That is why avatars stayed upright while swimming.

## What it does
1. Just before `setupAnim`, it takes Figura's avatar off the renderer, so Figura's callback skips.
2. Just before `getRenderType` (after both mods' callbacks, before vanilla draws), it puts the avatar back
   and runs Figura's own `preRender`. The order is now always: vanilla → Punchy → Figura.
3. While Figura draws, it applies Punchy's root bone to the avatar.

It does nothing unless both `figura` and `punchy_moves` are loaded. If Figura's hook can't be found, it logs an error and stays off.
It uses no Punchy code: only the vanilla hook points and Punchy's public `PlayerModelRoot.punchymoves$root()` accessor.

## Install
Put `dist/punchy-figura-compat-neoforge-1.21.1-<version>.jar` in the instance's `mods` folder.

## Config (`config/punchy_figura_compat-client.toml`)
- `deferFiguraRender` (true): the ordering fix.
- `punchyRootTransform` (AUTO / ALWAYS / NEVER): apply Punchy's whole-body bone to the avatar.
  Set it to NEVER if the avatar tilts twice, or ALWAYS if it still stays upright.
- `debugLog` (false): logs what it decided every 3 s, for your own player.

## Avatar scripts
Scripts that put back the swim tilt by hand for Punchy (like Hickor's `swimTilt = "auto"`) should turn that off when
`client:isModLoaded("punchy_figura_compat")` is true. Otherwise the tilt is applied twice.

## Build
`gradlew build` (JDK 21). On Windows, build from a short path: NeoForge's setup fails under long folder paths.
