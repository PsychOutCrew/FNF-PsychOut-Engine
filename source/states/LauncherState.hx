package states;

import backend.Mods;
import flixel.FlxG;
import flixel.FlxSprite;
import flixel.group.FlxGroup.FlxTypedGroup;
import flixel.group.FlxSpriteGroup;
import flixel.text.FlxText;
import flixel.tweens.FlxEase;
import flixel.tweens.FlxTween;
import flixel.util.FlxColor;
import flixel.util.FlxSpriteUtil;
import haxe.Http;
import haxe.Json;
import haxe.io.BytesInput;
import haxe.io.Path;
import haxe.zip.Reader;
import lime.ui.FileDialog;
import sys.FileSystem;
import sys.io.File;

class LauncherState extends MusicBeatState
{
	// Material You Dark Tonal Palette
	static final M3_BG:FlxColor = 0xFF111318;
	static final M3_SURFACE:FlxColor = 0xFF1D2026;
	static final M3_SURFACE_HIGH:FlxColor = 0xFF282A31;
	static final M3_PRIMARY_CONT:FlxColor = 0xFF3A4379;
	static final M3_ON_PRIMARY_CONT:FlxColor = 0xFFDCE1FF;
	static final M3_SECONDARY_CONT:FlxColor = 0xFF3E4759;
	static final M3_TERTIARY_CONT:FlxColor = 0xFF5B3D57;
	static final M3_TEXT_MAIN:FlxColor = 0xFFE2E2E9;
	static final M3_TEXT_SUB:FlxColor = 0xFFC4C6D0;

	var statusText:FlxText;
	var modsPillText:FlxText;
	var cardsGroup:FlxTypedGroup<M3Card>;
	var curSelected:Int = 0;

	var playCard:M3Card;
	var playProgressBar:FlxSprite;
	var autoLaunchCard:M3Card;
	var lowEndCard:M3Card;
	var updateCard:M3Card;

	var autoLaunchTimer:Float = 3.0;
	var autoLaunchRunning:Bool = false;
	var launching:Bool = false;
	var isBusy:Bool = false;

	override function create()
	{
				Paths.clearStoredMemory();
		Paths.clearUnusedMemory();

		@:privateAccess
		Mods.updateModList();
		Mods.parseList();
		Mods.loadTopMod();

		autoLaunchRunning = ClientPrefs.data.autoLaunch;

		// Solid Material You Surface background
		var bg = new FlxSprite().makeGraphic(FlxG.width, FlxG.height, M3_BG);
		add(bg);

		// Top App Bar Card (Material 3)
		var topBar = FlxSpriteUtil.drawRoundRect(
			new FlxSprite(36, 22).makeGraphic(FlxG.width - 72, 86, FlxColor.TRANSPARENT),
			0, 0, FlxG.width - 72, 86, 24, 24, M3_SURFACE
		);
		add(topBar);

		var badge = FlxSpriteUtil.drawRoundRect(
			new FlxSprite(54, 36).makeGraphic(58, 58, FlxColor.TRANSPARENT),
			0, 0, 58, 58, 18, 18, M3_PRIMARY_CONT
		);
		add(badge);

		var badgeTxt = new FlxText(54, 48, 58, 'PO', 24);
		badgeTxt.setFormat(Paths.font('vcr.ttf'), 24, M3_ON_PRIMARY_CONT, CENTER);
		add(badgeTxt);

		var titleTxt = new FlxText(128, 34, 620, 'PsychOut Engine', 28);
		titleTxt.setFormat(Paths.font('vcr.ttf'), 28, M3_TEXT_MAIN, LEFT);
		add(titleTxt);

		var subTxt = new FlxText(128, 68, 620, 'Material You Launcher  •  v${MainMenuState.psychOutVersion}', 16);
		subTxt.setFormat(Paths.font('vcr.ttf'), 16, M3_TEXT_SUB, LEFT);
		add(subTxt);

		var pillBg = FlxSpriteUtil.drawRoundRect(
			new FlxSprite(FlxG.width - 370, 40).makeGraphic(314, 50, FlxColor.TRANSPARENT),
			0, 0, 314, 50, 25, 25, M3_SURFACE_HIGH
		);
		add(pillBg);

		modsPillText = new FlxText(FlxG.width - 360, 54, 294, '', 16);
		modsPillText.setFormat(Paths.font('vcr.ttf'), 16, M3_ON_PRIMARY_CONT, CENTER);
		add(modsPillText);
		refreshModsPill();

		// Bottom Status SnackBar
		var snackBar = FlxSpriteUtil.drawRoundRect(
			new FlxSprite(36, FlxG.height - 62).makeGraphic(FlxG.width - 72, 44, FlxColor.TRANSPARENT),
			0, 0, FlxG.width - 72, 44, 22, 22, M3_SURFACE_HIGH
		);
		add(snackBar);

		var initMsg = autoLaunchRunning
			? 'Auto-launching in 3.0s... Tap anywhere to pause.'
			: 'Ready. Auto-launch is OFF.';
		statusText = new FlxText(60, FlxG.height - 50, FlxG.width - 120, initMsg, 16);
		statusText.setFormat(Paths.font('vcr.ttf'), 16, M3_ON_PRIMARY_CONT, LEFT);
		add(statusText);

		cardsGroup = new FlxTypedGroup<M3Card>();
		add(cardsGroup);

		// Top Row: PLAY GAME (Left) + AUTO-LAUNCH TOGGLE (Right)
		playCard = addCard(36, 124, 760, 118, 'PLAY GAME', 'Tap to launch Friday Night Funkin\'', M3_PRIMARY_CONT, M3_ON_PRIMARY_CONT, () -> {
			launchGame();
		});

		playProgressBar = new FlxSprite(56, 226).makeGraphic(720, 6, M3_ON_PRIMARY_CONT);
		playProgressBar.origin.set(0, 0);
		playProgressBar.visible = autoLaunchRunning;
		add(playProgressBar);

		autoLaunchCard = addCard(812, 124, 432, 118, '', '', M3_SECONDARY_CONT, M3_TEXT_MAIN, () -> {
			toggleAutoLaunchSetting();
		});
		updateAutoLaunchCard();

		// 2x3 Grid of Material You Action Cards
		var colW:Int = 596;
		var colH:Int = 114;
		var leftX:Float = 36;
		var rightX:Float = 648;
		var row1Y:Float = 260;
		var rowGap:Float = 128;

		addCard(leftX, row1Y, colW, colH, 'Install Mod (.zip)', 'Pick .zip archive & auto-extract to mods/', M3_SURFACE, M3_TEXT_MAIN, () -> {
			pauseAutoLaunchTimer();
			openModZipPicker();
		});

		addCard(leftX, row1Y + rowGap, colW, colH, 'Manage Mods', 'Toggle, prioritize or configure installed mods', M3_SURFACE, M3_TEXT_MAIN, () -> {
			pauseAutoLaunchTimer();
			FlxG.sound.play(Paths.sound('confirmMenu'));
			MusicBeatState.switchState(new ModsMenuState());
		});

		addCard(leftX, row1Y + rowGap * 2, colW, colH, 'GitHub Repository', 'StepsPro112/FNF-PsychOut-Engine', M3_SURFACE, M3_TEXT_MAIN, () -> {
			pauseAutoLaunchTimer();
			FlxG.openURL('https://github.com');
		});

		lowEndCard = addCard(rightX, row1Y, colW, colH, '', '', M3_SECONDARY_CONT, M3_TEXT_MAIN, () -> {
			pauseAutoLaunchTimer();
			toggleLowEndPreset();
		});
		updateLowEndCard();

		updateCard = addCard(rightX, row1Y + rowGap, colW, colH, 'Check Updates', 'Check latest release via GitHub API', M3_SURFACE, M3_TEXT_MAIN, () -> {
			pauseAutoLaunchTimer();
			checkGitHubUpdates();
		});

		addCard(rightX, row1Y + rowGap * 2, colW, colH, 'GameBanana Mods', 'Download Psych Engine mods for Android', M3_TERTIARY_CONT, 0xFFFFD7F5, () -> {
			pauseAutoLaunchTimer();
			FlxG.openURL('https://gamebanana.com');
		});

		updateSelection(0);
		super.create();
	}
	function addCard(x:Float, y:Float, w:Int, h:Int, title:String, sub:String, fill:FlxColor, textCol:FlxColor, cb:Void->Void):M3Card
	{
		var card = new M3Card(x, y, w, h, title, sub, fill, textCol, cb);
		cardsGroup.add(card);
		return card;
	}

	function updateAutoLaunchCard()
	{
		var isOn = ClientPrefs.data.autoLaunch;
		autoLaunchCard.setTexts(
			'Auto-Launch (3s): ' + (isOn ? 'ON' : 'OFF'),
			isOn ? 'Starts game automatically in 3s' : 'Stay in launcher on startup'
		);
		autoLaunchCard.bg.color = isOn ? M3_SECONDARY_CONT : M3_SURFACE;
	}

	function toggleAutoLaunchSetting()
	{
		ClientPrefs.data.autoLaunch = !ClientPrefs.data.autoLaunch;
		ClientPrefs.saveSettings();
		updateAutoLaunchCard();
		FlxG.sound.play(Paths.sound('scrollMenu'));

		if (ClientPrefs.data.autoLaunch)
		{
			autoLaunchTimer = 3.0;
			autoLaunchRunning = true;
			if (playProgressBar != null)
			{
				playProgressBar.visible = true;
				playProgressBar.scale.x = 1.0;
			}
			setStatus('Auto-Launch enabled (3.0s).', 0xFF9CD67D);
		}
		else
		{
			autoLaunchRunning = false;
			if (playProgressBar != null) playProgressBar.visible = false;
			playCard.setTexts('PLAY GAME', 'Tap to launch Friday Night Funkin\'');
			setStatus('Auto-Launch disabled.', M3_TEXT_SUB);
		}
	}

	function pauseAutoLaunchTimer()
	{
		if (!autoLaunchRunning) return;
		autoLaunchRunning = false;
		if (playProgressBar != null) playProgressBar.visible = false;
		if (playCard != null)
			playCard.setTexts('PLAY GAME', 'Tap to launch Friday Night Funkin\'');
		setStatus('Timer paused.', M3_TEXT_SUB);
	}

	function launchGame()
	{
		if (launching) return;
		launching = true;
		autoLaunchRunning = false;
		FlxG.sound.play(Paths.sound('confirmMenu'));
		MusicBeatState.switchState(new TitleState());
	}

	function refreshModsPill()
	{
		var list = Mods.parseList();
		modsPillText.text = 'Mods: ${list.enabled.length} active / ${list.all.length} total';
	}

	function setStatus(msg:String, color:FlxColor = 0xFFE2E2E9)
	{
		if (statusText != null)
		{
			statusText.text = msg;
			statusText.color = color;
		}
	}

	function updateLowEndCard()
	{
		var isLow = ClientPrefs.data.lowQuality && !ClientPrefs.data.shaders;
		lowEndCard.setTexts(
			'Low-End Mode: ' + (isLow ? 'ON' : 'OFF'),
			isLow ? 'Low Quality ON • Shaders & AA OFF' : 'Optimize graphics for weak phones'
		);
	}

	function toggleLowEndPreset()
	{
		var enableLow = !(ClientPrefs.data.lowQuality && !ClientPrefs.data.shaders);
		ClientPrefs.data.lowQuality = enableLow;
		ClientPrefs.data.shaders = !enableLow;
		ClientPrefs.data.antialiasing = !enableLow;
		ClientPrefs.data.cacheOnGPU = false;
		ClientPrefs.saveSettings();
		updateLowEndCard();
		FlxG.sound.play(Paths.sound('scrollMenu'));
		setStatus(enableLow ? 'Low-End Preset enabled!' : 'Standard Graphics restored!', 0xFF9CD67D);
	}

	function openModZipPicker()
	{
		if (isBusy) return;
		setStatus('Opening Android file picker... Select a .zip mod.', 0xFFFFD97D);

		var dialog = new FileDialog();
		dialog.onSelect.add(function(path:String) {
			if (path == null || path.trim() == '')
			{
				setStatus('Selection cancelled.', M3_TEXT_SUB);
				return;
			}
			installZipMod(path);
		});
		dialog.onCancel.add(function() {
			setStatus('Mod installation cancelled.', M3_TEXT_SUB);
		});
		dialog.browse(OPEN, 'zip', null, 'Select FNF Mod (.zip)');
	}

	function installZipMod(zipPath:String)
	{
		isBusy = true;
		setStatus('Extracting ' + Path.withoutDirectory(zipPath) + '...', 0xFFFFD97D);

		try
		{
			var bytes = File.getBytes(zipPath);
			var input = new BytesInput(bytes);
			var entries = Reader.readZip(input);

			var modsRoot = #if android StorageUtil.getExternalStorageDirectory() + 'mods/' #else Sys.getCwd() + 'mods/' #end;
			if (!FileSystem.exists(modsRoot))
				FileSystem.createDirectory(modsRoot);

			var topFolders:Array<String> = [];
			var hasRootFiles:Bool = false;

			for (entry in entries)
			{
				var cleanName = StringTools.replace(entry.fileName, '\\', '/');
				if (cleanName.startsWith('/')) cleanName = cleanName.substr(1);
				if (cleanName == '' || cleanName.startsWith('__MACOSX')) continue;

				var parts = cleanName.split('/');
				if (parts.length == 1)
					hasRootFiles = true;
				else if (!topFolders.contains(parts[0]))
					topFolders.push(parts[0]);
			}

			var singleRootFolder = (!hasRootFiles && topFolders.length == 1);
			var fallbackModName = Path.withoutExtension(Path.withoutDirectory(zipPath));
			var targetBase = singleRootFolder ? modsRoot : Path.addTrailingSlash(modsRoot + fallbackModName);

			if (!FileSystem.exists(targetBase))
				FileSystem.createDirectory(targetBase);

			var extractedCount = 0;
			for (entry in entries)
			{
				var cleanName = StringTools.replace(entry.fileName, '\\', '/');
				if (cleanName.startsWith('/')) cleanName = cleanName.substr(1);
				if (cleanName == '' || cleanName.startsWith('__MACOSX')) continue;

				var fullOutPath = targetBase + cleanName;
				if (cleanName.endsWith('/'))
				{
					if (!FileSystem.exists(fullOutPath))
						FileSystem.createDirectory(fullOutPath);
				}
				else
				{
					var dir = Path.directory(fullOutPath);
					if (dir != '' && !FileSystem.exists(dir))
						FileSystem.createDirectory(dir);

					var data = Reader.unzip(entry);
					File.saveBytes(fullOutPath, data);
					extractedCount++;
				}
			}

						@:privateAccess
			Mods.updateModList();
			Mods.parseList();
			Mods.loadTopMod();
			refreshModsPill();


			var installedName = singleRootFolder ? topFolders[0] : fallbackModName;
			FlxG.sound.play(Paths.sound('confirmMenu'));
			setStatus('Installed "$installedName" ($extractedCount files)!', 0xFF9CD67D);
		}
		catch (e:Dynamic)
		{
			FlxG.sound.play(Paths.sound('cancelMenu'));
			setStatus('Extract error: ' + Std.string(e), 0xFFFFB4AB);
		}
		isBusy = false;
	}

	function checkGitHubUpdates()
	{
		if (isBusy) return;
		isBusy = true;
		setStatus('Checking GitHub releases...', 0xFFFFD97D);

		var http = new Http('https://github.com');
		http.setHeader('User-Agent', 'PsychOutEngine-Launcher');
		http.onData = function(raw:String) {
			isBusy = false;
			try
			{
				var json:Dynamic = Json.parse(raw);
				var tag:String = Std.string(json.tag_name);
				var cleanTag = StringTools.replace(tag, 'v', '');
				if (cleanTag != '' && cleanTag != MainMenuState.psychOutVersion)
				{
					setStatus('New update available: $tag! Tap Check Updates again to open.', 0xFF9CD67D);
					updateCard.setTexts('Update Available: $tag', 'Tap to open GitHub Releases');
					updateCard.onClick = () -> FlxG.openURL('https://github.com');
				}
				else
				{
					setStatus('You are on the latest version (v${MainMenuState.psychOutVersion}).', 0xFF9CD67D);
				}
			}
			catch (e:Dynamic)
			{
				setStatus('No releases published yet.', 0xFFFFD97D);
			}
		};
		http.onError = function(err:String) {
			isBusy = false;
			setStatus('Update check failed: $err', 0xFFFFB4AB);
		};
		http.request(false);
	}

	function updateSelection(change:Int)
	{
		curSelected += change;
		if (curSelected < 0) curSelected = cardsGroup.length - 1;
		if (curSelected >= cardsGroup.length) curSelected = 0;

		for (i in 0...cardsGroup.length)
			cardsGroup.members[i].setSelected(i == curSelected);
	}

	override function update(elapsed:Float)
	{
		super.update(elapsed);

		var anyTap = #if mobile TouchUtil.justPressed #else FlxG.mouse.justPressed #end;
		var overPlay = #if mobile TouchUtil.overlaps(playCard) #else FlxG.mouse.overlaps(playCard) #end;
		var overToggle = #if mobile TouchUtil.overlaps(autoLaunchCard) #else FlxG.mouse.overlaps(autoLaunchCard) #end;

		if (autoLaunchRunning && anyTap && !overPlay && !overToggle)
			pauseAutoLaunchTimer();

		if (autoLaunchRunning && !launching)
		{
			autoLaunchTimer -= elapsed;
			if (autoLaunchTimer <= 0)
			{
				autoLaunchTimer = 0;
				launchGame();
				return;
			}
			var secStr = Std.string(Math.ceil(autoLaunchTimer * 10) / 10);
			if (!secStr.contains('.')) secStr += '.0';
			playCard.setTexts('PLAY GAME (${secStr}s)', 'Tap anywhere to pause auto-launch');
			statusText.text = 'Auto-starting game in ${secStr}s...';
			if (playProgressBar != null)
				playProgressBar.scale.x = Math.max(0, autoLaunchTimer / 3.0);
		}

		if (controls.UI_UP_P || controls.UI_LEFT_P)
		{
			pauseAutoLaunchTimer();
			FlxG.sound.play(Paths.sound('scrollMenu'), 0.6);
			updateSelection(-1);
		}
		else if (controls.UI_DOWN_P || controls.UI_RIGHT_P)
		{
			pauseAutoLaunchTimer();
			FlxG.sound.play(Paths.sound('scrollMenu'), 0.6);
			updateSelection(1);
		}
		else if (controls.ACCEPT)
		{
			var card = cardsGroup.members[curSelected];
			if (card != null && card.onClick != null) card.onClick();
		}
	}
}

class M3Card extends FlxSpriteGroup
{
	public var bg:FlxSprite;
	public var titleTxt:FlxText;
	public var subTxt:FlxText;
	public var onClick:Void->Void;

	public function new(x:Float, y:Float, w:Int, h:Int, title:String, sub:String, fill:FlxColor, textCol:FlxColor, onClick:Void->Void)
	{
		super(x, y);
		this.onClick = onClick;

		bg = FlxSpriteUtil.drawRoundRect(
			new FlxSprite().makeGraphic(w, h, FlxColor.TRANSPARENT),
			0, 0, w, h, 26, 26, FlxColor.WHITE
		);
		bg.color = fill;
		add(bg);

		titleTxt = new FlxText(26, 22, w - 52, title, 25);
		titleTxt.setFormat(Paths.font('vcr.ttf'), 25, textCol, LEFT);
		add(titleTxt);

		subTxt = new FlxText(26, 62, w - 52, sub, 16);
		subTxt.setFormat(Paths.font('vcr.ttf'), 16, textCol, LEFT);
		subTxt.alpha = 0.8;
		add(subTxt);
	}

	public function setTexts(title:String, sub:String)
	{
		titleTxt.text = title;
		subTxt.text = sub;
	}

	public function setSelected(selected:Bool)
	{
		bg.alpha = selected ? 1.0 : 0.88;
	}

	override function update(elapsed:Float)
	{
		super.update(elapsed);

		var hovered = #if mobile TouchUtil.overlaps(this) #else FlxG.mouse.overlaps(this) #end;
		var pressed = #if mobile (hovered && TouchUtil.justPressed) #else (hovered && FlxG.mouse.justPressed) #end;

		if (hovered) setSelected(true);
		if (pressed && onClick != null)
		{
			FlxTween.cancelTweensOf(this.scale);
			this.scale.set(0.97, 0.97);
			FlxTween.tween(this.scale, {x: 1, y: 1}, 0.14, {ease: FlxEase.quadOut});
			onClick();
		}
	}
}
