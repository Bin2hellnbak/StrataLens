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
 @Test public void uncertainVarietyStaysLive()throws Exception{
  RuntimeEnvironment.getApplication().getSharedPreferences("updates",0).edit().putBoolean("auto",false).commit();
  org.robolectric.android.controller.ActivityController<Main> c=Robolectric.buildActivity(Main.class).setup();
  Main a=c.get();a.worker.submit(()->{}).get();
  Shadows.shadowOf(Looper.getMainLooper()).idle();
  Matcher matcher=a.engine.matcher;
  assertEquals(1386,matcher.review.labels.length);
  java.util.List<String> keys=java.util.Arrays.asList(matcher.names);
  Bitmap frame=Bitmap.createBitmap(224,224,Bitmap.Config.ARGB_8888);
  a.holdAfter=0;
  for(String[] labels:new String[][]{{"Quartz","Smoky Quartz","smoky"},{"Amethyst","Quartz","amethyst"},{"Gypsum","Selenite (gypsum)","selenite"}}){
   Matcher.Match m=new Matcher.Match();
   m.compareFirst=keys.indexOf(labels[0]);m.compareSecond=keys.indexOf(labels[1]);
   m.top=new int[]{m.compareFirst,m.compareSecond,0};
   m.similarity=.96f;m.margin=.2f;m.score=.7f;
   for(int repeat=0;repeat<5;repeat++){
    a.show(m,frame);assertFalse(a.paused);assertFalse(a.previousEligible);
   }
   assertTrue(a.name.getText().toString().contains("possibly "+labels[2]));
   assertEquals(View.GONE,a.resultCard.percent.getVisibility());
   assertArrayEquals(new String[]{labels[0],labels[1]},a.resultCard.alternatives);
   a.show(null,frame);assertNull(a.resultCard.alternatives);
  }
  int quartz=keys.indexOf("Quartz"),gypsum=keys.indexOf("Selenite (gypsum)");
  Matcher.Match wide=new Matcher.Match(),narrow=new Matcher.Match();
  wide.top=new int[]{quartz,keys.indexOf("Citrine"),0};wide.similarity=.62f;wide.gypsumEvidence=.32f;
  narrow.top=new int[]{keys.indexOf("Quartz Rutilated"),0,1};
  narrow.gypsumComparison=true;narrow.compareFirst=narrow.top[0];narrow.compareSecond=gypsum;
  assertSame(wide,a.engine.combine(wide,narrow,false,true));
  assertEquals(quartz,wide.fieldHint);assertFalse(wide.strong());
  wide.fieldHint=-1;wide.compareFirst=quartz;wide.compareSecond=keys.indexOf("Smoky Quartz");
  narrow.compareFirst=narrow.compareSecond=-1;narrow.gypsumComparison=false;
  narrow.score=.63f;narrow.similarity=.81f;narrow.margin=.12f;
  assertTrue(narrow.strong());
  assertSame(wide,a.engine.combine(wide,narrow,false,true));
  assertFalse(wide.strong());
  String folder=System.getProperty("field.smoky");
  if(folder!=null){
   for(int key:new int[]{475,484,510,534,549}){
    Bitmap b=BitmapFactory.decodeFile(folder+"/"+key+".jpg");
    assertNotNull(b);
    for(float scale:new float[]{1f,.78f}){
     int edge=Math.round(Math.min(b.getWidth(),b.getHeight())*scale);
     Bitmap crop=Bitmap.createScaledBitmap(a.square(b,edge),224,224,true);
     Matcher.Match match=a.engine.scan(crop);
     a.show(null,frame);
     for(int j=0;j<3;j++)a.show(match,crop);
     System.out.println("SMOKY "+key+" "+scale+" "+a.name.getText()+" frozen="+a.paused);
     assertFalse("Unexpected hold on smoky quartz",a.paused);
     assertFalse(a.name.getText().toString().toLowerCase(java.util.Locale.ROOT).contains("selenite"));
    }
   }
  }
  c.pause().stop().destroy();
 }
 @Test public void weakSeleniteNeverHolds()throws Exception{
  RuntimeEnvironment.getApplication().getSharedPreferences("updates",0).edit().putBoolean("auto",false).commit();
  org.robolectric.android.controller.ActivityController<Main> c=Robolectric.buildActivity(Main.class).setup();
  Main a=c.get();a.worker.submit(()->{}).get();
  Shadows.shadowOf(Looper.getMainLooper()).idle();
  int k=java.util.Arrays.asList(a.engine.matcher.names).indexOf("Selenite (gypsum)");
  assertTrue(k>=0);
  Bitmap frame=Bitmap.createBitmap(224,224,Bitmap.Config.ARGB_8888);
  for(int level=0;level<=255;level+=15){
   frame.eraseColor(Color.rgb(level,level,level));
   assertNull(a.engine.scan(frame));
  }
  Matcher.Match m=new Matcher.Match();
  m.top=new int[]{k,1,2};m.crystal=true;m.similarity=.85f;m.margin=.3f;m.score=.7f;
  a.holdAfter=0;
  for(int level:new int[]{48,59,60,61,70,79}){
   m.referenceSimilarity=level/100f;
   for(int repeat=0;repeat<6;repeat++){
    a.show(m,frame);
    assertFalse(a.paused);assertFalse(a.previousEligible);
   }
   assertEquals(level,a.resultCard.target);
   assertTrue(a.state.getText().toString().startsWith("UNCERTAIN"));
   a.show(null,frame);
  }
  m.referenceSimilarity=.95f;m.tentative=true;
  a.show(m,frame);a.show(m,frame);assertFalse(a.paused);
  m.tentative=false;a.show(m,frame);assertFalse(a.paused);
  a.show(m,frame);assertTrue(a.paused);
  c.pause().stop().destroy();
 }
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
  m.consensus=true;m.expanded=true;m.referenceSimilarity=.73f;
  a.show(m,first);a.show(m,second);
  assertFalse(a.paused);
  assertEquals("UNCERTAIN · VISUAL SIMILARITY",a.state.getText().toString());
  assertEquals(73,a.resultCard.target);
  m.consensus=false;m.expanded=false;
  m.compareFirst=k;m.compareSecond=1;
  a.show(m,first);a.show(m,second);
  assertFalse(a.paused);assertEquals("UNCERTAIN · COMPARE",a.state.getText().toString());
  assertEquals(View.GONE,a.resultCard.percent.getVisibility());
  m.compareFirst=-1;m.compareSecond=-1;m.fieldHint=k;m.referenceSimilarity=.64f;
  a.show(m,first);a.show(m,second);
  assertFalse(a.paused);assertEquals(64,a.resultCard.target);
  m.fieldHint=-1;
  m.margin=.2f;
  a.show(m,first);assertFalse(a.paused);
  a.show(null,first);a.show(null,second);
  assertFalse(a.paused);assertEquals(View.GONE,a.still.getVisibility());
  assertEquals("No clear match",a.name.getText().toString());
  a.show(m,first);assertFalse(a.paused);
  assertNotEquals(HapticFeedbackConstants.CONFIRM,Shadows.shadowOf(a.card).lastHapticFeedbackPerformed());
  a.previewBuffer=second;
  a.show(m,second);
  assertTrue(a.paused);assertNull(a.previewBuffer);
  a.show(null,first); // Late live frame must never erase a held result.
  assertFalse("No clear match".equals(a.name.getText().toString()));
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
  a.guideView.dispatchTouchEvent(e);e.recycle();
  Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(25));
 }
 @Test public void zoomAndFocusCoordinates(){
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
  Bitmap raw=Bitmap.createBitmap(400,800,Bitmap.Config.ARGB_8888);
  raw.eraseColor(Color.RED);
  new Canvas(raw).drawRect(100,200,300,600,new Paint());
  assertSame(raw,t.visibleFrame(raw));
  t.target=200;t.applyZoom();
  assertEquals(2f,a.view.getScaleX(),.001f);
  assertEquals(2f,a.view.getScaleY(),.001f);
  Bitmap crop=t.visibleFrame(raw);
  assertEquals(200,crop.getWidth());assertEquals(400,crop.getHeight());
  assertEquals(Color.BLACK,crop.getPixel(0,0));
  assertEquals(Color.BLACK,crop.getPixel(199,399));
  assertEquals(405f,t.sensor(135,1350),.01f);
  t.target=100;t.applyZoom();
  assertEquals(1f,a.view.getScaleX(),.001f);assertEquals(Color.RED,t.visibleFrame(raw).getPixel(0,0));
  a.guideView.dispatchTouchEvent(MotionEvent.obtain(1,1,MotionEvent.ACTION_DOWN,0,600,0));
  a.guideView.dispatchTouchEvent(MotionEvent.obtain(1,80,MotionEvent.ACTION_UP,0,600,0));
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
  assertEquals(2f,a.view.getScaleX(),.001f);
  fingers(a,MotionEvent.ACTION_MOVE,200,450);
  fingers(a,MotionEvent.ACTION_POINTER_UP|256,225,450);
  fingers(a,MotionEvent.ACTION_UP,250,0);
  assertEquals(1f,a.view.getScaleX(),.001f);assertEquals(Color.RED,t.visibleFrame(raw).getPixel(0,0));
  assertFalse(t.focusing);
  a.lastFrameAt=SystemClock.uptimeMillis()-4000;
  a.restartAttempts=1;a.checkPreview.run();
  assertNull(a.camera);assertFalse(a.paused);
  assertEquals("Preview stopped",a.name.getText().toString());
  controller.pause().stop().destroy();
  assertEquals(1f,t.zoom,.001f);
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
    assertFalse(label.toLowerCase(java.util.Locale.ROOT).contains("selenite"));
    if(r!=null&&r.tooth)found++;
    if(path.getName().equals("nik_1252.jpg")){
     assertEquals("Otodus",label);
     assertEquals(View.VISIBLE,a.resultCard.compare.getVisibility());
     assertTrue(r.choices[0].url.endsWith("/warden-point/"));
     assertEquals("https://en.wikipedia.org/wiki/Otodus",ResultCard.article(label).toString());
     assertTrue(r.strong());
     Bitmap close=a.square(b,Math.round(b.getWidth()*.48f));
     a.show(a.engine.scan(Bitmap.createScaledBitmap(close,224,224,true)));
     assertEquals("Otodus",a.name.getText().toString());
    }
   }
   System.out.println("Teeth identified "+found);
  }
  assertEquals(38,a.engine.matcher.shoreCount);
  assertEquals(1199,a.engine.matcher.extraLabels.length);
  assertEquals("Creedite",Main.displayName("Credit"));
  String examples=System.getProperty("field.crystals");
  if(examples!=null){
   for(String key:new String[]{"scot_0","british_0","Amethyst_0","Fluorite_0","Fluorite_11","a14_4","a10_8","a6_7","a8_6","a8_7","scot_3"}){
    Bitmap frame=BitmapFactory.decodeFile(examples+"/"+key+".jpg");
    int side=Math.min(frame.getWidth(),frame.getHeight());
    for(float scale:new float[]{1f,.78f}){
     Bitmap input=Bitmap.createScaledBitmap(a.square(frame,Math.round(side*scale)),224,224,true);
     Matcher.Match m=a.engine.scan(input);
     a.paused=true;a.show(m);
     System.out.println("CRYSTAL "+key+" "+scale+" => "+a.name.getText()+" ["+a.state.getText()+"]");
     String label=a.name.getText().toString();
     if(key.equals("scot_0")||key.equals("a14_4")||key.equals("a8_6"))assertTrue(label.contains("Quartz"));
     if(key.equals("Amethyst_0")||key.equals("a10_8")||key.equals("scot_3"))assertTrue(label.contains("Amethyst"));
     if(key.startsWith("Fluorite_"))assertEquals("Fluorite",label);
     if(key.equals("british_0")||key.equals("a6_7"))assertEquals("Jasper",label);
     if(key.equals("a8_7"))assertEquals("No clear match",label);
     if(scale==1f){
      // Stress probe only. This cannot reproduce optics, screen moire or sensor noise.
      Bitmap display=Bitmap.createBitmap(224,224,Bitmap.Config.ARGB_8888);
      Canvas canvas=new Canvas(display);canvas.drawColor(0xff15151a);
      canvas.rotate(3,112,112);
      ColorMatrix color=new ColorMatrix();color.setSaturation(1.5f);
      Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
      paint.setColorFilter(new ColorMatrixColorFilter(color));
      canvas.drawBitmap(input,null,new Rect(6,7,218,219),paint);
      a.show(a.engine.scan(display));
      System.out.println("DISPLAY "+key+" => "+a.name.getText());
     }
    }
   }
  }
  String shore=System.getProperty("shore");
  if(shore!=null){
   String palm="Fossil palm fruit (Nypa)";
   File original=new File(shore,"Isle-of-Sheppey-Nipa-fossil.jpg");
   assertTrue(original.isFile());
   for(File path:new File(shore).listFiles()){
    if(!path.getName().endsWith(".jpg"))continue;
    Bitmap frame=BitmapFactory.decodeFile(path.toString());
    for(float scale:new float[]{1f,.65f}){
     Bitmap input=scale==1f?frame:Bitmap.createScaledBitmap(a.square(frame,Math.round(frame.getWidth()*scale)),224,224,true);
     a.paused=true;a.show(a.engine.scan(input));
     String label=a.name.getText().toString();
     System.out.println(path+" "+scale+" => "+label);
     if(path.equals(original))assertEquals(palm,label);
     if(path.getName().contains("burrow"))assertEquals("Fossil burrow",label);
     if(!path.getName().toLowerCase(java.util.Locale.ROOT).contains("nipa"))assertNotEquals(palm,label);
    }
   }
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
    if(result.toLowerCase(java.util.Locale.ROOT).contains("selenite")){matches++;if(m.strong())possible++;}
   }
   System.out.println("Selenite hits "+matches+" possible "+possible);
   assertTrue(matches>=13);
  }
  controller.pause().stop().destroy();
 }
}
