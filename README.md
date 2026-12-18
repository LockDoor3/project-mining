<p align="center"><strong>English</strong> · <a href="README_RU.md">Русский</a></p>

<h1 align="center">Project Mining</h1>

<p align="center">Build and power mining rigs in Minecraft, then earn virtual coins in Project Crypto Exchange.</p>

<p align="center">
  <img src="https://img.shields.io/badge/Minecraft-1.20.1-4D7C36?style=flat-square" alt="Minecraft 1.20.1">
  <img src="https://img.shields.io/badge/Forge-47.4.0%2B-E09542?style=flat-square" alt="Forge 47.4.0+">
  <img src="https://img.shields.io/badge/Java-17-C55530?style=flat-square" alt="Java 17">
  <img src="https://img.shields.io/badge/Version-0.1.14-8652C7?style=flat-square" alt="Version 0.1.14">
  <img src="https://img.shields.io/badge/Requires-Mekanism-008C8C?style=flat-square" alt="Requires Mekanism">
</p>

> [!IMPORTANT]
> Mining and payouts are simulated inside the Minecraft world. This mod does not mine or transfer real cryptocurrency.

## Contents

- [Installation](#installation)
- [Quick start](#quick-start)
- [Mining hardware](#mining-hardware)
- [Upgrades and configuration](#upgrades-and-configuration)
- [Payouts and server operation](#payouts-and-server-operation)
- [Building from source](#building-from-source)
- [License](#license)

---

## Installation

| Requirement | Version |
| --- | --- |
| Minecraft Java Edition | **1.20.1** |
| Forge | **47.4.0 or newer in the 47.x series** |
| Java | **17** |
| [Mekanism][mekanism] | **10.4.16 or newer in the 10.x series**, for Forge 1.20.1 |
| [Project Crypto Exchange][exchange] | **1.0.1**, Forge build for Minecraft 1.20.1 |
| [ProjectE][projecte] | A compatible Forge 1.20.1 build, required by Project Crypto Exchange |
| Project Mining | **0.1.14** · `project-mining-0.1.14.jar` |

For singleplayer, place all four mod JARs in the Forge profile’s `mods/` directory. For multiplayer, install the same builds on the dedicated server and all clients. Use the Forge build of Project Crypto Exchange, not its NeoForge build.

## Quick start

1. Place a miner and connect an FE cable to its rear power input.
2. Fit GPUs in a **Basic Mining Rig**, or 170HX compute modules in a **Server Miner**. **ASIC Rock** has a built-in mining chip.
3. Open the miner, set the recipient’s Minecraft name and choose a coin, then switch mining on.
4. Check your spot balance in **Project Crypto Exchange** after a payout clears.

**Mineable coins:** BTC · ETH · BNB · SOL · XRP · DOGE · TRX · ADA · AVAX.

## Mining hardware

| Miner | Hardware |
| --- | --- |
| **Basic Mining Rig** | Up to six GPUs: RTX 2060 Ti, RTX 3060 Ti, RTX 3090 Ti, RTX 4090 Ti, RTX 5090 Ti or CMP 170HX. |
| **Server Miner** | Two blocks tall, with six visible module bays and a **100,000 FE** buffer at default settings. Takes only 170HX compute modules, not individual GPUs. |
| **ASIC Rock** | Built-in mining chip. No GPU or module slots. |

A **170HX compute module** is crafted from three CMP 170HX cards and provides three times the base hashrate of one card. Installed GPUs and compute modules wear out during mining. Their fans stop when the machine stops, and the Server Miner’s animated fans are only rendered nearby.

## Upgrades and configuration

- **Speed Upgrade** increases mining speed and fan speed. The default bonus is **1% of the base per upgrade**, up to **64**. For example, 50 upgrades make the fans spin at **1.5×** their normal rate.
- **Energy Upgrade** reduces FE consumption. **Muffling Upgrade** silences the miner.
- **Redstone** controls when the miner can run. **Security** switches between private and public access; the owner controls the setting.

### Mekanism Configuration Card

On a miner you own, **sneak + right-click** with the card to save its configuration. The tooltip shows **Data: [block name]**. **Right-click** another miner of the same type to apply it.

The card stores the coin, recipient, Redstone mode, Security mode and equipment layout. Existing compatible parts are reused; missing GPUs, modules and upgrades are taken from the player’s inventory, not created. If parts are missing or removed ones won’t fit back into the inventory, nothing changes. The card does not copy block ownership, stored FE or mining progress.

## Payouts and server operation

Mining runs on the server and credits the recipient’s virtual spot balance through Project Crypto Exchange. **Pending · not credited to exchange** means the reward has been recorded but has not reached the exchange balance yet. Temporary failures are retried; check the server log for `Mining payout queued` if a payout remains pending.

Mining rates, GPU lifetimes, FE use and upgrade limits are configurable per world. See the [example server configuration](examples/project_mining-server.toml). Stop the server before backing up the world so mining and exchange data are saved together.

## Building from source

Use JDK 17 and the included Gradle Wrapper:

```sh
./gradlew build
```

On Windows, run `.\gradlew.bat build` in PowerShell. The JAR is written to `build/libs/`.

## License

**All rights reserved.** Project Mining is an independent Minecraft mod by **SSS_Loc**.

[mekanism]: https://www.curseforge.com/minecraft/mc-mods/mekanism
[exchange]: https://github.com/LockDoor3/project-crypto
[projecte]: https://www.curseforge.com/minecraft/mc-mods/projecte
