<div align="center">

# Friday Night Funkin': PsychOut Engine

<img src="art/iconOG.png" alt="PsychOut Engine Logo" width="128"/>

![Version](https://badgen.net)
![Base](https://badgen.net)
![Platform](https://badgen.net)

[About](#about) • [Features](#features) • [Getting Started](#getting-started) • [Modding](#modding) • [Project Configuration](#project-configuration) • [Credits](#original-project-credits)

</div>

---

## About

**PsychOut Engine** is an Android-oriented fork of **Friday Night Funkin': Psych Engine 1.0.4**, built with **Haxe** and **HaxeFlixel**.

The project focuses on maintaining **100% compatibility** with existing Psych Engine 1.0.4 mods while delivering a smoother, cleaner mobile experience, direct APK asset loading without slow startup extraction screens, and flexible scripting tools for mod creators.

---

## Features

* **100% Mod Compatibility:** Runs standard Psych Engine 1.0.4 charts, scripts, and assets out of the box without breaking gameplay or HUD.
* **All Base Game Weeks:** Includes Tutorial, Weeks 1–7, and Weekend 1 ready to play.
* **Native APK Asset Loading:** Reads base game files directly from the APK with zero manual folder transfers or startup extraction delays.
* **Extended HScript Modding:** Supports overriding game states (`mods/<mod>/states/<StateName>.hx`) and running global UI scripts (`mods/<mod>/global/*.hx`).
* **Automated Android CI:** Configured for cloud APK builds via GitHub Actions using Haxe 4.3.6 and Lime.

---

## Getting Started

### Downloads
Check the **Releases** tab in the [PsychOutCrew/FNF-PsychOut-Engine](https://github.com) repository for available APK builds. Development builds are also available through **GitHub Actions**.

### Building from Source
1. Install **Haxe 4.3.6** and configure **Lime / OpenFL / HaxeFlixel** dependencies according to `Project.xml`.
2. Run `lime build android` (or `lime test windows` for desktop testing).

---

## Modding

**PsychOut Engine** supports standard Psych Engine modding workflows out of the box:

* **Mod Directory (Android):** `/sdcard/.PsychOutEngine/mods/`
* **Easy Installation:** Drop your extracted mod folders directly into the `mods/` directory and enable them via the in-game **Mods** menu.
* **Scripting:** Full support for **Lua** (`linc_luajit`) and **HScript** (`hscript-iris`), including custom state overrides and global scripts.

---

## Project Configuration

| Setting | Value |
| :--- | :--- |
| **Project Title** | `Friday Night Funkin': PsychOut Engine (Alpha)` |
| **Package Name** | `com.psychoutcrew.psychout` |
| **Executable Name** | `PsychOutEngine` |
| **Version** | `0.1.0` (Alpha) |
| **Company** | `PsychOutCrew` |

---

## Developers

| Developer | Role |
| :--- | :--- |
| **PsychOutCrew** | Lead Developer & Fork Maintainer |

---

## Original Project Credits

* **Original Game:** [FunkinCrew on GitHub](https://github.com)
* **Base Engine:** [ShadowMario/FNF-PsychEngine](https://github.com)
* **Mobile Porting Framework:** Mobile Porting Team
* **Language & Framework:** [Haxe](https://haxe.org) & [HaxeFlixel](https://haxeflixel.com)
