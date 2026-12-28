package app.stratalens.offline;
import org.junit.*;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import android.content.*;
import android.graphics.*;
import android.view.*;
import android.os.*;
import java.io.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34,qualifiers="w360dp-h780dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CameraTest {
 @Test public void fullscreenAndRecognition()throws Exception{
  RuntimeEnvironment.getApplication().getSharedPreferences("updates",0).edit().putBoolean("auto",false).commit();
  org.robolectric.android.controller.ActivityController<Main> controller=Robolectric.buildActivity(Main.class).setup();
  Main a=controller.get();a.worker.submit(()->{}).get();
  Shadows.shadowOf(Looper.getMainLooper()).idle();
  a.onWindowFocusChanged(true);
  assertEquals(0,a.root.getPaddingTop());assertEquals(0,a.root.getPaddingBottom());
  assertEquals(WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS,a.getWindow().getAttributes().layoutInDisplayCutoutMode);
  assertEquals(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE,a.getWindow().getInsetsController().getSystemBarsBehavior());
  a.previewWidth=720;a.previewHeight=1280;
  for(int h:new int[]{1920,2340,2560}){
   a.root.layout(0,0,1080,h);a.fillPreview();
   assertTrue(a.view.getLayoutParams().height>=h);
   assertTrue(a.view.getLayoutParams().width>=1080);
  }
  assertNotNull(a.engine);assertEquals(69,a.engine.matcher.extra);
  String file=System.getProperty("test.samples");
  if(file!=null){
   int matches=0,possible=0;
   for(String path:java.nio.file.Files.readAllLines(java.nio.file.Paths.get(file))){
    Bitmap b=BitmapFactory.decodeFile(path);
    Matcher.Match m=a.engine.scan(b);
    a.paused=true;a.show(m);
    String result=a.name.getText().toString();
    System.out.println(path+" => "+a.state.getText()+" "+result);
    if(result.contains("Selenite")){matches++;if(m.strong())possible++;}
   }
   System.out.println("Selenite hits "+matches+" possible "+possible);
   assertTrue(matches>=9);
  }
  controller.pause().stop().destroy();
 }
}
