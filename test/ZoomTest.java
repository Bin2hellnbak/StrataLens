package app.stratalens.offline;
import android.graphics.*;
import android.hardware.camera2.*;
import android.os.*;
import android.util.Size;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowCameraCharacteristics;
import org.robolectric.shadows.StreamConfigurationMapBuilder;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34,qualifiers="w360dp-h780dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ZoomTest {
 @Test public void previewKeepsAspectAcrossResizes(){
  RuntimeEnvironment.getApplication().getSharedPreferences("updates",0).edit().putBoolean("auto",false).commit();
  org.robolectric.android.controller.ActivityController<Main> controller=Robolectric.buildActivity(Main.class).setup();
  Main a=controller.get();
  ZoomCamera camera=new ZoomCamera(a);
  int checked=0;
  for(int[] box:new int[][]{{1080,2340},{1440,3120},{1080,1920},{1920,1080},{1500,1500},{800,1280}}){
   int w=box[0],h=box[1];
   a.view.layout(0,0,w,h);
   for(int[] stream:new int[][]{{1920,1080},{1440,1080},{1280,720}}){
    for(int mount:new int[]{0,90,180,270})for(int display:new int[]{0,90,180,270}){
     camera.displayDegrees=display;
     camera.sensorToDisplay=(mount-display+360)%360;
     boolean swap=camera.sensorToDisplay%180!=0;
     a.previewWidth=stream[swap?1:0];a.previewHeight=stream[swap?0:1];
     camera.orient();
     float sx=w*a.view.getScaleX()/a.previewWidth,sy=h*a.view.getScaleY()/a.previewHeight;
     assertEquals(sx,sy,.00001f);
     assertTrue(sx*a.previewWidth>=w-.01f&&sy*a.previewHeight>=h-.01f);
     Rect focus=camera.focusArea(w/2f,h/2f);
     assertEquals(0,focus.centerX());assertEquals(0,focus.centerY());
     float[] centre={w/2f,h/2f};a.view.getTransform(null).mapPoints(centre);
     assertEquals(w/2f,centre[0],.01f);assertEquals(h/2f,centre[1],.01f);
     checked++;
    }
   }
  }
  assertEquals(288,checked);
  controller.pause().stop().destroy();
 }
 @Test public void previewGeometry(){
  Size full=new Size(1920,1080);
  assertEquals(full,ZoomCamera.choose(new Size[]{new Size(1280,720),new Size(3840,2160),full}));
  Rect sensor=new Rect(0,0,4000,3000);
  assertEquals(new Rect(0,375,4000,2625),ZoomCamera.region(sensor,full,new Rect(-1000,-1000,1000,1000)));
  for(int d:new int[]{0,90,180,270}){
   float[] points={0,0,540,960,1080,1920};
   ZoomCamera.transform(1080,1920,d).mapPoints(points);
   assertEquals(d==180||d==270?1080:0,points[0],.01);
   assertEquals(d==90||d==180?1920:0,points[1],.01);
   assertEquals(540,points[2],.01);assertEquals(960,points[3],.01);
   assertEquals(1080,Math.abs(points[0]-points[4]),.01);
   assertEquals(1920,Math.abs(points[1]-points[5]),.01);
  }
 }
 @Test public void cameraRatioWithoutSecondCrop()throws Exception{
  RuntimeEnvironment.getApplication().getSharedPreferences("updates",0).edit().putBoolean("auto",false).commit();
  org.robolectric.android.controller.ActivityController<Main> controller=Robolectric.buildActivity(Main.class).setup();
  Main a=controller.get();
  CameraManager cm=a.getSystemService(CameraManager.class);
  CameraCharacteristics c=ShadowCameraCharacteristics.newCameraCharacteristics();
  ShadowCameraCharacteristics config=Shadows.shadowOf(c);
  config.set(CameraCharacteristics.LENS_FACING,CameraCharacteristics.LENS_FACING_BACK);
  config.set(CameraCharacteristics.SENSOR_ORIENTATION,90);
  config.set(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE,new android.util.Range<Float>(.6f,10f));
  config.set(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE,new Rect(0,0,4000,3000));
  config.set(CameraCharacteristics.CONTROL_MAX_REGIONS_AF,1);
  config.set(CameraCharacteristics.FLASH_INFO_AVAILABLE,true);
  config.set(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES,new int[]{1,4});
  config.set(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP,StreamConfigurationMapBuilder.newBuilder()
   .addOutputSize(new Size(1280,720)).addOutputSize(new Size(1920,1080)).build());
  Shadows.shadowOf(cm).addCamera("0",c);
  if(!a.view.isAvailable())a.view.setSurfaceTexture(new SurfaceTexture(0));
  Shadows.shadowOf(a.getApplication()).grantPermissions(android.Manifest.permission.CAMERA);
  a.modern=new ZoomCamera(a);
  assertTrue(a.modern.start());
  Shadows.shadowOf(Looper.getMainLooper()).idle();
  assertTrue(a.connected());assertEquals(1080,a.previewWidth);
  a.touch.target=500;a.touch.applyZoom();
  assertEquals(5f,a.modern.request.get(CaptureRequest.CONTROL_ZOOM_RATIO),.001);
  assertTrue(a.modern.settling());
  // Hardware zoom must leave the screen's aspect correction unchanged.
  for(int[] shape:new int[][]{{1080,2340},{1440,3120},{1080,2400},{1080,1920},{900,1200},{1080,2340}}){
   int w=shape[0],h=shape[1];
   a.root.layout(0,0,w,h);a.view.layout(0,0,w,h);
   for(int sourceWidth:new int[]{1080,1440}){
    a.previewWidth=sourceWidth;a.previewHeight=1920;a.fillPreview();
    float sx=a.view.getScaleX(),sy=a.view.getScaleY();
    assertEquals(-1,a.view.getLayoutParams().width);
    assertEquals(-1,a.view.getLayoutParams().height);
    assertEquals("A circle must stay round",w*sx/sourceWidth,h*sy/1920,.0001);
    assertEquals(1f,Math.min(sx,sy),.0001);
    assertEquals(new Rect(-100,-100,100,100),a.modern.focusArea(w/2f,h/2f));
    a.modern.orient();
    assertEquals(sx,a.view.getScaleX(),.0001);
    assertEquals(sy,a.view.getScaleY(),.0001);
   }
  }
  a.previewWidth=1080;a.fillPreview();
  assertEquals(1.21875f,a.view.getScaleX(),.0001);
  assertEquals(1f,a.view.getScaleY(),.0001);
  assertEquals(new Rect(-100,721,100,921),a.modern.focusArea(0,1170));
  Bitmap raw=Bitmap.createBitmap(1080,1920,Bitmap.Config.ARGB_8888);
  assertSame(raw,a.touch.visibleFrame(raw));
  a.modern.reportZoom(2f,2f);
  assertEquals(1f,a.modern.confirmed,.001);
  a.modern.reportZoom(5f,5f);
  assertEquals(5f,a.modern.confirmed,.001);
  a.onSurfaceTextureSizeChanged(a.view.getSurfaceTexture(),1080,2340);
  assertEquals(691,a.scanEdge(raw));
  // Camera2's SurfaceTexture has already applied the sensor orientation.
  // Mark the top, bottom and left of the upright scene independently.
  a.modern.orient();
  Matrix applied=a.view.getTransform(null);
  assertEquals(90,a.touch.rotation);
  assertEquals(1920,a.previewHeight);
  Bitmap scene=Bitmap.createBitmap(1316,2340,Bitmap.Config.ARGB_8888);
  Canvas marks=new Canvas(scene);Paint paint=new Paint();
  paint.setColor(Color.RED);marks.drawRect(620,850,695,930,paint);
  paint.setColor(Color.BLUE);marks.drawRect(620,1410,695,1490,paint);
  paint.setColor(Color.GREEN);marks.drawRect(330,1130,410,1210,paint);
  Bitmap preview=Bitmap.createBitmap(1316,2340,Bitmap.Config.ARGB_8888);
  new Canvas(preview).drawBitmap(scene,applied,null);
  assertEquals("Top moved sideways",Color.RED,preview.getPixel(658,890));
  assertEquals(Color.BLUE,preview.getPixel(658,1450));
  assertEquals(Color.GREEN,preview.getPixel(370,1170));
  Bitmap upright=Bitmap.createScaledBitmap(preview,1080,1920,true);
  Bitmap input=a.modelInput(a.touch.visibleFrame(upright));
  assertEquals(Color.RED,input.getPixel(112,38));
  assertEquals(Color.BLUE,input.getPixel(112,186));
  assertEquals(Color.GREEN,input.getPixel(36,112));
  String folder=System.getProperty("test.teeth");
  if(folder!=null){
   a.worker.submit(()->{}).get();
   Bitmap tooth=BitmapFactory.decodeFile(folder+"/nik_1252.jpg");
   Bitmap detail=a.square(tooth,Math.round(tooth.getWidth()*.48f));
   new Canvas(raw).drawBitmap(detail,null,new Rect(195,615,886,1306),new Paint(Paint.FILTER_BITMAP_FLAG));
   Matcher.Match match=a.engine.scan(a.modelInput(a.touch.visibleFrame(raw)));
   assertTrue(match.tooth);assertEquals("Otodus",match.comparison);
  }
  a.flash();assertTrue(a.torch);
  assertEquals(5f,a.modern.request.get(CaptureRequest.CONTROL_ZOOM_RATIO),.001);
  a.touch.focus(540,960);
  assertTrue(a.touch.focusing);
  a.touch.restoreFocus();
  a.touch.target=100;a.touch.applyZoom();
  assertEquals(1f,a.modern.request.get(CaptureRequest.CONTROL_ZOOM_RATIO),.001);
  assertEquals(1.21875f,a.view.getScaleX(),.0001);
  a.displayFrame(upright,true);
  Bitmap held=((android.graphics.drawable.BitmapDrawable)a.still.getDrawable()).getBitmap();
  assertEquals(Color.RED,held.getPixel(540,730));
  assertEquals(Color.BLUE,held.getPixel(540,1190));
  controller.pause().stop().destroy();assertNull(a.modern);
 }
}
