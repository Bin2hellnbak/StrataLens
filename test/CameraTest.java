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
 @Test public void automaticHoldAndResume()throws Exception{
  RuntimeEnvironment.getApplication().getSharedPreferences("updates",0).edit().putBoolean("auto",false).commit();
  org.robolectric.android.controller.ActivityController<Main> controller=Robolectric.buildActivity(Main.class).setup();
  Main a=controller.get();a.worker.submit(()->{}).get();
  Shadows.shadowOf(Looper.getMainLooper()).idle();
  Shadows.shadowOf(a.getApplication()).grantPermissions(android.Manifest.permission.CAMERA);
  Bitmap first=Bitmap.createBitmap(300,600,Bitmap.Config.ARGB_8888);
  Bitmap second=Bitmap.createBitmap(300,600,Bitmap.Config.ARGB_8888);
  Matcher.Match m=new Matcher.Match();
  int k=0;while(a.engine.matcher.counts[k]<5)k++;
  m.top=new int[]{k,1,2};m.similarity=.6f;m.score=.5f;m.margin=.01f;
  a.show(m,first);a.show(m,first);
  assertFalse(a.paused);
  m.supportingPhotos=6;
  a.show(m,first);a.show(m,second);
  assertFalse(a.paused);
  assertTrue(a.state.getText().toString().startsWith("UNCERTAIN"));
  assertEquals(a.engine.matcher.names[k].replace("Fossil · ",""),a.name.getText().toString());
  assertEquals(88,a.resultCard.target);
  m.supportingPhotos=0;
  m.margin=.2f;
  a.show(m,first);assertFalse(a.paused);
  a.show(null,first);a.show(m,first);assertFalse(a.paused);
  assertNotEquals(HapticFeedbackConstants.CONFIRM,Shadows.shadowOf(a.card).lastHapticFeedbackPerformed());
  a.previewBuffer=second;
  a.show(m,second);
  assertTrue(a.paused);assertNull(a.previewBuffer);
  assertSame(second,((android.graphics.drawable.BitmapDrawable)a.still.getDrawable()).getBitmap());
  assertEquals(HapticFeedbackConstants.CONFIRM,Shadows.shadowOf(a.card).lastHapticFeedbackPerformed());
  assertEquals(a.engine.matcher.names[k].replace("Fossil · ",""),a.name.getText().toString());
  assertEquals("Resume",a.action.getText().toString());
  assertEquals(95,a.resultCard.target);
  a.resultCard.animation.end();
  assertEquals("95%",a.resultCard.percent.getText().toString());
  assertEquals(View.GONE,a.hint.getVisibility());
  assertEquals("https://en.wikipedia.org/wiki/Malachite",ResultCard.article("Malachite").toString());
  assertEquals("A & B",ResultCard.article("A & B").getQueryParameter("search"));
  a.resultCard.wiki.performClick();
  android.content.Intent link=Shadows.shadowOf(a).getNextStartedActivity();
  assertEquals(Intent.ACTION_VIEW,link.getAction());
  assertEquals("en.wikipedia.org",link.getData().getHost());
  assertNull(link.getExtras());
  assertEquals(View.GONE,a.buttons.getChildAt(0).getVisibility());
  controller.pause().resume();
  assertTrue(a.paused);
  a.action.performClick();
  assertFalse(a.paused);assertNull(a.still.getDrawable());
  assertEquals(View.GONE,a.resultCard.percent.getVisibility());
  assertEquals(View.GONE,a.resultCard.wiki.getVisibility());
  a.show(m,first);a.show(m,first);assertFalse(a.paused);
  Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
  m.referenceSimilarity=.83f;m.pair=0;m.comparison="Baryte + calcite";
  a.show(m,first);assertFalse(a.paused);
  a.show(m,second);assertTrue(a.paused);
  assertEquals("Baryte + calcite",a.name.getText().toString());
  assertEquals(83,a.resultCard.target);
  assertEquals("VISUAL SIMILARITY",a.state.getText().toString());
  controller.pause().stop().destroy();
 }
 void fingers(Main a,int action,int time,float span){
  MotionEvent.PointerProperties[] ids=new MotionEvent.PointerProperties[2];
  MotionEvent.PointerCoords[] points=new MotionEvent.PointerCoords[2];
  for(int i=0;i<2;i++){
   ids[i]=new MotionEvent.PointerProperties();ids[i].id=i;ids[i].toolType=MotionEvent.TOOL_TYPE_FINGER;
   points[i]=new MotionEvent.PointerCoords();points[i].x=675+(i-.5f)*span;points[i].y=1000;points[i].pressure=1;
  }
  MotionEvent e=MotionEvent.obtain(100,time,action,span==0?1:2,ids,points,0,0,1,1,0,0,InputDevice.SOURCE_TOUCHSCREEN,0);
  a.view.dispatchTouchEvent(e);e.recycle();
  Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(25));
 }
 @Test public void zoomAndFocusCoordinates(){
  java.util.List<Integer> steps=java.util.Arrays.asList(100,113,140,200,400);
  assertEquals(0,CameraTouch.nearest(steps,33));
  assertEquals(4,CameraTouch.nearest(steps,560));
  assertEquals(2,CameraTouch.nearest(steps,132));
  for(int degrees:new int[]{0,90,180,270}){
   assertEquals(new Rect(-100,-100,100,100),CameraTouch.area(675,1200,1350,2400,degrees,false));
   assertTrue(new Rect(-1000,-1000,1000,1000).contains(CameraTouch.area(0,2400,1350,2400,degrees,false)));
  }
  assertEquals(new Rect(-600,700,-400,900),CameraTouch.area(135,600,1350,2400,90,false));
  assertEquals(new Rect(400,-900,600,-700),CameraTouch.area(135,600,1350,2400,270,false));
  assertEquals(new Rect(400,700,600,900),CameraTouch.area(135,600,1350,2400,90,true));
 }
 @SuppressWarnings("deprecation")
 @Test public void cameraControls(){
  RuntimeEnvironment.getApplication().getSharedPreferences("updates",0).edit().putBoolean("auto",false).commit();
  org.robolectric.android.controller.ActivityController<Main> controller=Robolectric.buildActivity(Main.class).setup();
  Main a=controller.get();
  a.view.layout(-135,0,1215,2400);
  a.camera=android.hardware.Camera.open();
  android.hardware.Camera.Parameters p=a.camera.getParameters();
  p.set("focus-mode-values","continuous-picture,auto");
  p.setFocusMode("continuous-picture");p.set("max-num-focus-areas",1);
  p.set("zoom-supported","true");p.set("zoom-ratios","100,150,200,300");p.set("max-zoom",3);p.setZoom(0);
  a.camera.setParameters(p);
  CameraTouch t=a.touch;t.attach(90,false);
  assertNotNull(t.ratios);
  t.target=200;t.applyZoom();
  assertEquals(2,a.camera.getParameters().getZoom());
  t.target=100;t.applyZoom();
  assertEquals(0,a.camera.getParameters().getZoom());
  a.view.dispatchTouchEvent(MotionEvent.obtain(1,1,MotionEvent.ACTION_DOWN,135,600,0));
  a.view.dispatchTouchEvent(MotionEvent.obtain(1,80,MotionEvent.ACTION_UP,135,600,0));
  assertTrue(t.focusing);
  assertEquals("auto",a.camera.getParameters().getFocusMode());
  assertEquals(new Rect(-600,700,-400,900),a.camera.getParameters().getFocusAreas().get(0).rect);
  Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(3300));
  assertFalse(t.focusing);
  assertEquals("continuous-picture",a.camera.getParameters().getFocusMode());
  assertNull(a.camera.getParameters().getFocusAreas());
  fingers(a,MotionEvent.ACTION_DOWN,100,0);
  fingers(a,MotionEvent.ACTION_POINTER_DOWN|256,125,450);
  fingers(a,MotionEvent.ACTION_MOVE,150,460);
  fingers(a,MotionEvent.ACTION_MOVE,175,900);
  assertEquals(2,a.camera.getParameters().getZoom());
  fingers(a,MotionEvent.ACTION_MOVE,200,450);
  fingers(a,MotionEvent.ACTION_POINTER_UP|256,225,450);
  fingers(a,MotionEvent.ACTION_UP,250,0);
  assertEquals(0,a.camera.getParameters().getZoom());
  assertFalse(t.focusing);
  controller.pause().stop().destroy();
  assertNull(t.ratios);
 }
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
  assertEquals(267,a.engine.matcher.additional);
  String teeth=System.getProperty("test.teeth");
  if(teeth!=null){
   int found=0;
   for(File path:new File(teeth).listFiles()){
    Bitmap b=BitmapFactory.decodeFile(path.toString());
    Matcher.Match r=a.engine.scan(b);
    a.paused=true;a.show(r);
    String label=a.name.getText().toString();
    System.out.println(path+" => "+label+" "+r.strong()+" "+r.referenceSimilarity);
    assertFalse(label.contains("Selenite"));
    if(label.equals("Shark tooth"))found++;
    if(path.getName().equals("nik_1252.jpg")){
     assertEquals("Shark tooth",label);
     assertTrue(r.strong());
     Bitmap close=a.square(b,Math.round(b.getWidth()*.48f));
     a.show(a.engine.scan(Bitmap.createScaledBitmap(close,224,224,true)));
     assertEquals("Shark tooth",a.name.getText().toString());
    }
   }
   System.out.println("Teeth identified "+found);
  }
  String field=System.getProperty("field.samples");
  if(field!=null){
   for(String id:new String[]{"DSCN0139b","DSCN0124b","DSCN0127b","DSCN0117b","dscn0141b"}){
    Bitmap frame=BitmapFactory.decodeFile(field+"/"+id+".jpg");
    Matcher.Match match=a.engine.scan(frame);
    a.paused=true;a.show(match);
    String result=a.name.getText().toString();
    System.out.println(id+" => "+result);
    if(id.equals("DSCN0139b")){
     assertEquals("Baryte + calcite",result);
     Bitmap square=a.square(frame,Math.min(frame.getWidth(),frame.getHeight()));
     Matcher.Match crop=a.engine.scan(Bitmap.createScaledBitmap(square,224,224,true));
     a.last=-1;a.paused=false;a.show(crop);
     assertEquals("Hold steady",a.name.getText().toString());
     a.show(crop);
     assertEquals("Baryte + calcite",a.name.getText().toString());
    }
    if(id.equals("DSCN0127b")||id.equals("DSCN0117b"))assertEquals("Baryte",result);
    if(id.equals("dscn0141b"))assertEquals(-1,match.pair);
   }
  }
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
   assertTrue(matches>=13);
  }
  controller.pause().stop().destroy();
 }
}
