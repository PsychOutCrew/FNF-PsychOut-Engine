package flixel.system;

import flixel.FlxG;
import flixel.FlxState;
import flixel.tweens.FlxEase;
import flixel.tweens.FlxTween;
import flixel.util.FlxColor;
import flixel.util.FlxTimer;
import flixel.util.typeLimit.NextState;
import openfl.Lib;
import openfl.display.Graphics;
import openfl.display.Sprite;
import openfl.text.TextField;
import openfl.text.TextFormat;
import openfl.text.TextFormatAlign;

class FlxSplash extends FlxState
{
	/**
	 * @since 4.8.0
	 */
	public static var muted:Bool = #if html5 true #else false #end;
	
	var _sprite:Sprite;
	var _parts:Array<Sprite>;
	var _text:TextField;
	
	var _times:Array<Float>;
	var _colors:Array<Int>;
	var _functions:Array<Graphics->Void>;
	var _bounceX:Array<Float>;
	var _bounceY:Array<Float>;
	var _curPart:Int = 0;
	var _cachedBgColor:FlxColor;
	var _cachedTimestep:Bool;
	var _cachedAutoPause:Bool;
	var _baseTextY:Float = 0;
	
	var nextState:NextState;
	
	public function new(nextState:NextState)
	{
		super();
		this.nextState = nextState;
	}
	
	override public function create():Void
	{
		_cachedBgColor = FlxG.cameras.bgColor;
		FlxG.cameras.bgColor = FlxColor.BLACK;

		// This is required for sound and animation to synch up properly
		_cachedTimestep = FlxG.fixedTimestep;
		FlxG.fixedTimestep = false;

		_cachedAutoPause = FlxG.autoPause;
		FlxG.autoPause = false;

		#if FLX_KEYBOARD
		FlxG.keys.enabled = false;
		#end

		_times = [0.041, 0.184, 0.334, 0.495, 0.636];
		_colors = [0x00b922, 0xffc132, 0xf5274e, 0x3641ff, 0x04cdfb];
		_functions = [drawGreen, drawYellow, drawRed, drawBlue, drawLightBlue];
		_bounceX = [0, -13, 13, -13, 13];
		_bounceY = [0, -13, -13, 13, 13];

		for (time in _times)
		{
			new FlxTimer().start(time, timerCallback);
		}

		var stageWidth:Int = Lib.current.stage.stageWidth;
		var stageHeight:Int = Lib.current.stage.stageHeight;

		_sprite = new Sprite();
		FlxG.stage.addChild(_sprite);

		_parts = [];
		for (i in 0...5)
		{
			var part = new Sprite();
			_functions[i](part.graphics);
			part.visible = false;
			_sprite.addChild(part);
			_parts.push(part);
		}

		_text = new TextField();
		_text.selectable = false;
		_text.embedFonts = true;
		var dtf = new TextFormat(FlxAssets.FONT_DEFAULT, 16, 0xffffff);
		dtf.align = TextFormatAlign.CENTER;
		_text.defaultTextFormat = dtf;
		_text.text = "HaxeFlixel";
		_text.alpha = 0;
		FlxG.stage.addChild(_text);

		onResize(stageWidth, stageHeight);

		#if FLX_SOUND_SYSTEM
		if (!muted)
		{
			FlxG.sound.create("flixel/sounds/flixel").play();
		}
		#end
	}

	override public function destroy():Void
	{
		_sprite = null;
		_parts = null;
		_text = null;
		_times = null;
		_colors = null;
		_functions = null;
		_bounceX = null;
		_bounceY = null;
		super.destroy();
	}
	
	function complete()
	{
		FlxG.switchState(nextState);
	}
	
	override public function onResize(Width:Int, Height:Int):Void
	{
		super.onResize(Width, Height);

		_sprite.x = (Width / 2);
		_sprite.y = (Height / 2) - 20 * FlxG.game.scaleY;

		_text.width = Width / FlxG.game.scaleX;
		_text.x = 0;
		_baseTextY = _sprite.y + 80 * FlxG.game.scaleY;
		_text.y = _baseTextY;

		_sprite.scaleX = _text.scaleX = FlxG.game.scaleX;
		_sprite.scaleY = _text.scaleY = FlxG.game.scaleY;
	}

	function timerCallback(Timer:FlxTimer):Void
	{
		var part = _parts[_curPart];
		part.visible = true;

		if (_curPart < 4)
		{
			_curPart++;
			return;
		}

		// 5-й элемент (правый нижний голубой) летит "из экрана" к ромбу
		part.alpha = 0;
		part.scaleX = 2.2;
		part.scaleY = 2.2;
		part.x = 45;
		part.y = 45;

		FlxTween.tween(part, {alpha: 1, scaleX: 1.0, scaleY: 1.0, x: 0, y: 0}, 0.14, {
			ease: FlxEase.quadIn,
			onComplete: (_) -> onImpact()
		});

		_curPart++;
	}

	function onImpact():Void
	{
		if (_sprite == null || _parts == null) return;

		_text.textColor = 0x04cdfb;
		_text.text = "HaxeFlixel";
		_text.y = _baseTextY + 8 * FlxG.game.scaleY;
		FlxTween.tween(_text, {alpha: 1, y: _baseTextY}, 0.25, {ease: FlxEase.quadOut});

		for (i in 1...5)
		{
			var corner = _parts[i];
			var bx = _bounceX[i];
			var by = _bounceY[i];

			FlxTween.tween(corner, {x: bx, y: by}, 0.11, {
				ease: FlxEase.quadOut,
				onComplete: (_) -> {
					if (corner != null)
						FlxTween.tween(corner, {x: 0, y: 0}, 0.28, {ease: FlxEase.quadInOut});
				}
			});
		}

		// Make the logo a tad bit longer, so our users fully appreciate our hard work :D
		FlxTween.tween(_sprite, {alpha: 0}, 3.0, {ease: FlxEase.quadOut, startDelay: 0.2, onComplete: (_)->complete()});
		FlxTween.tween(_text, {alpha: 0}, 3.0, {ease: FlxEase.quadOut, startDelay: 0.2});
	}

	function drawGreen(gfx:Graphics):Void
	{
		gfx.beginFill(0x00b922);
		gfx.moveTo(0, -37);
		gfx.lineTo(1, -37);
		gfx.lineTo(37, 0);
		gfx.lineTo(37, 1);
		gfx.lineTo(1, 37);
		gfx.lineTo(0, 37);
		gfx.lineTo(-37, 1);
		gfx.lineTo(-37, 0);
		gfx.lineTo(0, -37);
		gfx.endFill();
	}

	function drawYellow(gfx:Graphics):Void
	{
		gfx.beginFill(0xffc132);
		gfx.moveTo(-50, -50);
		gfx.lineTo(-25, -50);
		gfx.lineTo(0, -37);
		gfx.lineTo(-37, 0);
		gfx.lineTo(-50, -25);
		gfx.lineTo(-50, -50);
		gfx.endFill();
	}

	function drawRed(gfx:Graphics):Void
	{
		gfx.beginFill(0xf5274e);
		gfx.moveTo(50, -50);
		gfx.lineTo(25, -50);
		gfx.lineTo(1, -37);
		gfx.lineTo(37, 0);
		gfx.lineTo(50, -25);
		gfx.lineTo(50, -50);
		gfx.endFill();
	}

	function drawBlue(gfx:Graphics):Void
	{
		gfx.beginFill(0x3641ff);
		gfx.moveTo(-50, 50);
		gfx.lineTo(-25, 50);
		gfx.lineTo(0, 37);
		gfx.lineTo(-37, 1);
		gfx.lineTo(-50, 25);
		gfx.lineTo(-50, 50);
		gfx.endFill();
	}

	function drawLightBlue(gfx:Graphics):Void
	{
		gfx.beginFill(0x04cdfb);
		gfx.moveTo(50, 50);
		gfx.lineTo(25, 50);
		gfx.lineTo(1, 37);
		gfx.lineTo(37, 1);
		gfx.lineTo(50, 25);
		gfx.lineTo(50, 50);
		gfx.endFill();
	}

	override function startOutro(onOutroComplete:() -> Void)
	{
		FlxG.cameras.bgColor = _cachedBgColor;
		FlxG.fixedTimestep = _cachedTimestep;
		FlxG.autoPause = _cachedAutoPause;
		#if FLX_KEYBOARD
		FlxG.keys.enabled = true;
		#end
		FlxG.stage.removeChild(_sprite);
		FlxG.stage.removeChild(_text);
		
		super.startOutro(onOutroComplete);
	}
}
