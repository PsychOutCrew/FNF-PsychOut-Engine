package backend;

import flixel.FlxState;
import backend.PsychCamera;
#if HSCRIPT_ALLOWED
import psychlua.HScript;
import psychlua.LuaUtils;
#end

class MusicBeatState extends FlxState
{
	private var curSection:Int = 0;
	private var stepsToDo:Int = 0;

	private var curStep:Int = 0;
	private var curBeat:Int = 0;

	private var curDecStep:Float = 0;
	private var curDecBeat:Float = 0;
	public var controls(get, never):Controls;
	private function get_controls()
	{
		return Controls.instance;
	}

	public var touchPad:TouchPad;
	public var touchPadCam:FlxCamera;
	public var mobileControls:IMobileControls;
	public var mobileControlsCam:FlxCamera;

	#if HSCRIPT_ALLOWED
	public var stateScripts:Array<HScript> = [];
	public var globalScripts:Array<HScript> = [];
	public var overrideState:Bool = false;
	#end

	public function addTouchPad(DPad:String, Action:String)
	{
		touchPad = new TouchPad(DPad, Action);
		add(touchPad);
	}

	public function removeTouchPad()
	{
		if (touchPad != null)
		{
			remove(touchPad);
			touchPad = FlxDestroyUtil.destroy(touchPad);
		}

		if(touchPadCam != null)
		{
			FlxG.cameras.remove(touchPadCam);
			touchPadCam = FlxDestroyUtil.destroy(touchPadCam);
		}
	}

	public function addMobileControls(defaultDrawTarget:Bool = false):Void
	{
		var extraMode = MobileData.extraActions.get(ClientPrefs.data.extraButtons);

		switch (MobileData.mode)
		{
			case 0: // RIGHT_FULL
				mobileControls = new TouchPad('RIGHT_FULL', 'NONE', extraMode);
			case 1: // LEFT_FULL
				mobileControls = new TouchPad('LEFT_FULL', 'NONE', extraMode);
			case 2: // CUSTOM
				mobileControls = MobileData.getTouchPadCustom(new TouchPad('RIGHT_FULL', 'NONE', extraMode));
			case 3: // HITBOX
				mobileControls = new Hitbox(extraMode);
		}

		mobileControls.instance = MobileData.setButtonsColors(mobileControls.instance);
		mobileControlsCam = new FlxCamera();
		mobileControlsCam.bgColor.alpha = 0;
		FlxG.cameras.add(mobileControlsCam, defaultDrawTarget);

		mobileControls.instance.cameras = [mobileControlsCam];
		mobileControls.instance.visible = false;
		add(mobileControls.instance);
	}

	public function removeMobileControls()
	{
		if (mobileControls != null)
		{
			remove(mobileControls.instance);
			mobileControls.instance = FlxDestroyUtil.destroy(mobileControls.instance);
			mobileControls = null;
		}

		if (mobileControlsCam != null)
		{
			FlxG.cameras.remove(mobileControlsCam);
			mobileControlsCam = FlxDestroyUtil.destroy(mobileControlsCam);
		}
	}

	public function addTouchPadCamera(defaultDrawTarget:Bool = false):Void
	{
		if (touchPad != null)
		{
			touchPadCam = new FlxCamera();
			touchPadCam.bgColor.alpha = 0;
			FlxG.cameras.add(touchPadCam, defaultDrawTarget);
			touchPad.cameras = [touchPadCam];
		}
	}

	override function destroy()
	{
		#if HSCRIPT_ALLOWED
		callOnGlobalScripts('onDestroy');
		for (script in stateScripts)
			if (script != null) script.destroy();
		stateScripts = [];

		for (script in globalScripts)
			if (script != null) script.destroy();
		globalScripts = [];
		#end

		removeTouchPad();
		removeMobileControls();
		
		super.destroy();
	}

	var _psychCameraInitialized:Bool = false;

	public var variables:Map<String, Dynamic> = new Map<String, Dynamic>();
	public static function getVariables()
		return getState().variables;

	#if HSCRIPT_ALLOWED
	public function loadStateScripts():Void
	{
		var className:String = Type.getClassName(Type.getClass(this));
		if (className == null) return;
		var shortName:String = className.split('.').pop();
		if (shortName == 'PlayState') return;

		#if MODS_ALLOWED
		var foldersToCheck:Array<String> = [Paths.mods('states/$shortName.hx')];
		if (Mods.currentModDirectory != null && Mods.currentModDirectory.length > 0)
			foldersToCheck.unshift(Paths.mods(Mods.currentModDirectory + '/states/$shortName.hx'));

		for (mod in Mods.getGlobalMods())
			foldersToCheck.unshift(Paths.mods(mod + '/states/$shortName.hx'));

		var loadedPaths:Array<String> = [];
		for (path in foldersToCheck)
		{
			if (FileSystem.exists(path) && !loadedPaths.contains(path))
			{
				loadedPaths.push(path);
				try {
					var hs:HScript = new HScript(null, path);
					setupStateScriptVars(hs);
					stateScripts.push(hs);
				} catch (e:Dynamic) {
					trace('Error loading state script $path: $e');
				}
			}
		}

		var globalFolders:Array<String> = [Paths.mods('global/')];
		if (Mods.currentModDirectory != null && Mods.currentModDirectory.length > 0)
			globalFolders.unshift(Paths.mods(Mods.currentModDirectory + '/global/'));

		for (mod in Mods.getGlobalMods())
			globalFolders.unshift(Paths.mods(mod + '/global/'));

		for (folder in globalFolders)
		{
			if (FileSystem.exists(folder) && FileSystem.isDirectory(folder))
			{
				for (file in FileSystem.readDirectory(folder))
				{
					if (file.endsWith('.hx'))
					{
						var fullPath:String = folder + file;
						if (!loadedPaths.contains(fullPath))
						{
							loadedPaths.push(fullPath);
							try {
								var hs:HScript = new HScript(null, fullPath);
								setupStateScriptVars(hs);
								globalScripts.push(hs);
							} catch (e:Dynamic) {
								trace('Error loading global script $fullPath: $e');
							}
						}
					}
				}
			}
		}
		#end
  }
  	function setupStateScriptVars(hs:HScript):Void
	{
		if (hs == null) return;
		hs.set('state', this);
		hs.set('add', add);
		hs.set('remove', remove);
		hs.set('insert', insert);
		hs.set('openSubState', openSubState);
		hs.set('closeSubState', closeSubState);
		hs.set('MusicBeatState', MusicBeatState);
		hs.set('MainMenuState', states.MainMenuState);
		hs.set('FreeplayState', states.FreeplayState);
		hs.set('StoryMenuState', states.StoryMenuState);
		hs.set('TitleState', states.TitleState);
		hs.set('OptionsState', options.OptionsState);
		hs.set('ModsMenuState', states.ModsMenuState);
		hs.set('CreditsState', states.CreditsState);
		hs.set('AchievementsMenuState', states.AchievementsMenuState);
		hs.set('MasterEditorMenu', states.editors.MasterEditorMenu);
		hs.set('addTouchPad', addTouchPad);
		hs.set('removeTouchPad', removeTouchPad);
		hs.set('addTouchPadCamera', addTouchPadCamera);
		hs.set('touchPad', touchPad);
	}
		public function callOnGlobalScripts(funcToRun:String, ?args:Array<Dynamic>):Dynamic
	{
		var returnVal:Dynamic = LuaUtils.Function_Continue;
		for (script in globalScripts)
		{
			if (script != null && script.exists(funcToRun))
			{
				var call = script.call(funcToRun, args);
				if (call != null && call.returnValue == LuaUtils.Function_Stop)
					returnVal = LuaUtils.Function_Stop;
			}
		}
		for (script in stateScripts)
		{
			if (script != null && script.exists(funcToRun))
			{
				var call = script.call(funcToRun, args);
				if (call != null && call.returnValue == LuaUtils.Function_Stop)
					returnVal = LuaUtils.Function_Stop;
			}
		}
		return returnVal;
	}
	#end

	override function create() {
		var skip:Bool = FlxTransitionableState.skipNextTransOut;
		#if MODS_ALLOWED Mods.updatedOnState = false; #end

		if(!_psychCameraInitialized) initPsychCamera();

		#if HSCRIPT_ALLOWED
		loadStateScripts();
		if (callOnGlobalScripts('onCreate') == LuaUtils.Function_Stop)
			overrideState = true;
		#end

		super.create();

		#if HSCRIPT_ALLOWED
		callOnGlobalScripts('onCreatePost');
		#end

		if(!skip) {
			openSubState(new CustomFadeTransition(0.5, true));
		}
		FlxTransitionableState.skipNextTransOut = false;
		timePassedOnState = 0;
	}

	public function initPsychCamera():PsychCamera
	{
		var camera = new PsychCamera();
		FlxG.cameras.reset(camera);
		FlxG.cameras.setDefaultDrawTarget(camera, true);
		_psychCameraInitialized = true;
		return camera;
	}

	public static var timePassedOnState:Float = 0;
	override function update(elapsed:Float)
	{
		var oldStep:Int = curStep;
		timePassedOnState += elapsed;

		updateCurStep();
		updateBeat();

		if (oldStep != curStep)
		{
			if(curStep > 0)
				stepHit();

			if(PlayState.SONG != null)
			{
				if (oldStep < curStep)
					updateSection();
				else
					rollbackSection();
			}
		}

		if(FlxG.save.data != null) FlxG.save.data.fullscreen = FlxG.fullscreen;
		
		stagesFunc(function(stage:BaseStage) {
			stage.update(elapsed);
		});

		#if HSCRIPT_ALLOWED
		callOnGlobalScripts('onUpdate', [elapsed]);
		#end

		super.update(elapsed);

		#if HSCRIPT_ALLOWED
		callOnGlobalScripts('onUpdatePost', [elapsed]);
		#end
	}

	private function updateSection():Void
	{
		if(stepsToDo < 1) stepsToDo = Math.round(getBeatsOnSection() * 4);
		while(curStep >= stepsToDo)
		{
			curSection++;
			var beats:Float = getBeatsOnSection();
			stepsToDo += Math.round(beats * 4);
			sectionHit();
		}
	}

	private function rollbackSection():Void
	{
		if(curStep < 0) return;

		var lastSection:Int = curSection;
		curSection = 0;
		stepsToDo = 0;
		for (i in 0...PlayState.SONG.notes.length)
		{
			if (PlayState.SONG.notes[i] != null)
			{
				stepsToDo += Math.round(getBeatsOnSection() * 4);
				if(stepsToDo > curStep) break;
				
				curSection++;
			}
		}

		if(curSection > lastSection) sectionHit();
	}

	private function updateBeat():Void
	{
		curBeat = Math.floor(curStep / 4);
		curDecBeat = curDecStep/4;
	}

	private function updateCurStep():Void
	{
		var lastChange = Conductor.getBPMFromSeconds(Conductor.songPosition);

		var shit = ((Conductor.songPosition - ClientPrefs.data.noteOffset) - lastChange.songTime) / lastChange.stepCrochet;
		curDecStep = lastChange.stepTime + shit;
		curStep = lastChange.stepTime + Math.floor(shit);
	}

	public static function switchState(nextState:FlxState = null) {
		if(nextState == null) nextState = FlxG.state;
		if(nextState == FlxG.state)
		{
			resetState();
			return;
		}

		if(FlxTransitionableState.skipNextTransIn) FlxG.switchState(nextState);
		else startTransition(nextState);
		FlxTransitionableState.skipNextTransIn = false;
	}

	public static function resetState() {
		if(FlxTransitionableState.skipNextTransIn) FlxG.resetState();
		else startTransition();
		FlxTransitionableState.skipNextTransIn = false;
	}

	public static function startTransition(nextState:FlxState = null)
	{
		if(nextState == null)
			nextState = FlxG.state;

		FlxG.state.openSubState(new CustomFadeTransition(0.5, false));
		if(nextState == FlxG.state)
			CustomFadeTransition.finishCallback = function() FlxG.resetState();
		else
			CustomFadeTransition.finishCallback = function() FlxG.switchState(nextState);
	}

	public static function getState():MusicBeatState {
		return cast (FlxG.state, MusicBeatState);
	}

	public function stepHit():Void
	{
		stagesFunc(function(stage:BaseStage) {
			stage.curStep = curStep;
			stage.curDecStep = curDecStep;
			stage.stepHit();
		});

		#if HSCRIPT_ALLOWED
		callOnGlobalScripts('onStepHit');
		#end

		if (curStep % 4 == 0)
			beatHit();
	}

	public var stages:Array<BaseStage> = [];
	public function beatHit():Void
	{
		stagesFunc(function(stage:BaseStage) {
			stage.curBeat = curBeat;
			stage.curDecBeat = curDecBeat;
			stage.beatHit();
		});

		#if HSCRIPT_ALLOWED
		callOnGlobalScripts('onBeatHit');
		#end
	}

	public function sectionHit():Void
	{
		stagesFunc(function(stage:BaseStage) {
			stage.curSection = curSection;
			stage.sectionHit();
		});

		#if HSCRIPT_ALLOWED
		callOnGlobalScripts('onSectionHit');
		#end
	}

	function stagesFunc(func:BaseStage->Void)
	{
		for (stage in stages)
			if(stage != null && stage.exists && stage.active)
				func(stage);
	}

	function getBeatsOnSection()
	{
		var val:Null<Float> = 4;
		if(PlayState.SONG != null && PlayState.SONG.notes[curSection] != null) val = PlayState.SONG.notes[curSection].sectionBeats;
		return val == null ? 4 : val;
	}
}
