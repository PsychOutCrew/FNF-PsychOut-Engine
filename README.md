About

PsychOut Engine is an Android-oriented fork of Friday Night Funkin': Psych Engine 1.0.4, built with Haxe and HaxeFlixel.
The project focuses on maintaining 100% compatibility with existing Psych Engine 1.0.4 mods while delivering a smoother, cleaner mobile experience, direct APK asset loading without slow startup extraction screens, and more flexible scripting tools for mod creators.

Features

• 100% Mod Compatibility: Runs standard Psych Engine 1.0.4 charts, scripts, and assets out of the box without breaking gameplay or HUD.
• All Base Game Weeks: Includes Tutorial, Weeks 1–7, and Weekend 1 ready to play.
• Native APK Asset Loading: Reads base game files directly from the APK with zero manual folder transfers or startup extraction delays.
• Extended HScript Modding: Supports overriding game states (mods/<mod>/states/<StateName>.hx) and running global UI scripts (mods/<mod>/global/*.hx).
• Automated Android CI: Configured for cloud APK builds via GitHub Actions using Haxe 4.3.6 and Lime.

Getting Started


Downloads

Check the Releases section on GitHub for available APK builds. Development builds are also available through GitHub Actions.

Building from Source

1. Install Haxe 4.3.6 and configure Lime / OpenFL / HaxeFlixel dependencies according to Project.xml.
2. Run lime build android (or lime test windows for desktop testing).

Modding

PsychOut Engine supports standard Psych Engine modding workflows out of the box:
• Mod Directory (Android): /sdcard/.PsychOutEngine/mods/
• Easy Installation: Drop your extracted mod folders directly into the mods/ directory and enable them via the in-game Mods menu.
• Scripting: Full support for Lua (linc_luajit) and HScript (hscript-iris), including custom state overrides and global scripts.

Project Configuration

The project uses Project.xml for build settings and metadata:

Setting	Value
Project Title
	Friday Night Funkin': PsychOut Engine (Alpha)
Package Name
	com.psychoutcrew.psychout
Executable Name
	PsychOutEngine
Version
	0.1.0 (Alpha)
Company
	PsychOutCrew

Project ConfigurationЭкспортировать в Таблицы

Developers


Developer	Role
PsychOutCrew
	Lead Developer & Fork Maintainer

DevelopersЭкспортировать в Таблицы

Contributing

Suggestions, bug reports, and feedback are always welcome:
1. Check existing issues to avoid duplicates.
2. Open a new issue with clear details and steps to reproduce.

Original Project Credits

PsychOut Engine is based on the work of the Friday Night Funkin' and Psych Engine teams:
• Original Game: Funkin' Crew
• Base Engine: Shadow Mario & Psych Engine Team
• Mobile Porting Framework: Mobile Porting Team
• Language & Framework: Haxe & HaxeFlixel

License

PsychOut Engine follows the open-source licensing terms of Friday Night Funkin' and Psych Engine. See the LICENSE file in the repository for details.
