package app.stratalens.offline;

import android.graphics.*;
import android.hardware.camera2.*;
import android.hardware.camera2.params.*;
import android.os.*;
import android.util.*;
import android.view.*;
import java.util.Collections;

/** Android 11+ zoom-ratio camera. All callbacks share the Activity's main looper. */
final class ZoomCamera {
 final Main a;
 CameraDevice device;
 CameraCaptureSession session;
 CaptureRequest.Builder request;
 Surface output;
 Rect sensor;
 int sensorToDisplay,displayDegrees,afMode,afRegions;
 boolean flash,autoFocus;
 float maxZoom,requested=1,confirmed=1;
 long changed;
 Size size;
 ZoomCamera(Main main){a=main;}
 boolean current(){return a.modern==this&&a.active&&!a.paused;}
 static Size choose(Size[] sizes){
  Size best=null;double score=Double.MAX_VALUE;
  for(Size s:sizes){
   int w=s.getWidth(),h=s.getHeight();
   double cost=Math.abs(w-1920)+Math.abs(h-1080)+Math.abs(w*9-h*16)*.12;
   if(cost<score){score=cost;best=s;}
  }
  return best;
 }
 static boolean contains(int[] modes,int mode){
  if(modes!=null)for(int m:modes)if(m==mode)return true;
  return false;
 }
 boolean start()throws CameraAccessException{
  CameraManager manager=a.getSystemService(CameraManager.class);
  CameraCharacteristics selected=null;String id=null;
  for(String key:manager.getCameraIdList()){
   CameraCharacteristics c=manager.getCameraCharacteristics(key);
   if(!Integer.valueOf(CameraCharacteristics.LENS_FACING_BACK).equals(c.get(CameraCharacteristics.LENS_FACING)))continue;
   Range<Float> range=c.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE);
   if(range==null||!range.contains(1f)||range.getUpper()<1.1f)continue;
   selected=c;id=key;maxZoom=Math.min(6f,range.getUpper());
   if(contains(c.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES),
     CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_LOGICAL_MULTI_CAMERA))break;
  }
  if(selected==null)return false;
  sensor=selected.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
  StreamConfigurationMap map=selected.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
  size=choose(map.getOutputSizes(SurfaceTexture.class));
  if(size==null||sensor==null)return false;
  int[] modes=selected.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES);
  autoFocus=contains(modes,CaptureRequest.CONTROL_AF_MODE_AUTO);
  afMode=contains(modes,CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)?
   CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE:CaptureRequest.CONTROL_AF_MODE_OFF;
  afRegions=selected.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AF);
  flash=Boolean.TRUE.equals(selected.get(CameraCharacteristics.FLASH_INFO_AVAILABLE));
  displayDegrees=a.getWindowManager().getDefaultDisplay().getRotation()*90;
  sensorToDisplay=(selected.get(CameraCharacteristics.SENSOR_ORIENTATION)-displayDegrees+360)%360;
  boolean swap=sensorToDisplay%180!=0;
  a.previewWidth=swap?size.getHeight():size.getWidth();
  a.previewHeight=swap?size.getWidth():size.getHeight();
  a.fillPreview();
  SurfaceTexture texture=a.view.getSurfaceTexture();
  texture.setDefaultBufferSize(size.getWidth(),size.getHeight());
  output=new Surface(texture);
  manager.openCamera(id,new CameraDevice.StateCallback(){
   public void onOpened(CameraDevice c){
    if(!current()){c.close();return;}
    device=c;
    try{
     request=c.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
     request.addTarget(output);
     request.set(CaptureRequest.CONTROL_AF_MODE,afMode);
     request.set(CaptureRequest.CONTROL_ZOOM_RATIO,1f);
     c.createCaptureSession(Collections.singletonList(output),new CameraCaptureSession.StateCallback(){
      public void onConfigured(CameraCaptureSession s){
       if(!current()){s.close();return;}
       session=s;
       try{
        repeat();a.touch.attach(sensorToDisplay,false);a.previewStarted();
       }catch(Exception e){fail();}
      }
      public void onConfigureFailed(CameraCaptureSession s){fail();}
     },a.ui);
    }catch(Exception e){fail();}
   }
   public void onDisconnected(CameraDevice c){c.close();fail();}
   public void onError(CameraDevice c,int error){c.close();fail();}
  },a.ui);
  return true;
 }
 // TextureView already incorporates the camera producer's sensor transform.
 // Only compensate for the display here. Keep sensorToDisplay for AF and sizing.
 static Matrix transform(int w,int h,int displayDegrees){
  Matrix m=new Matrix();
  if(w>0&&h>0&&displayDegrees!=0){
   m.setRotate(-displayDegrees,w*.5f,h*.5f);
   if(displayDegrees%180!=0)m.postScale((float)w/h,(float)h/w,w*.5f,h*.5f);
  }
  return m;
 }
 void orient(){
  int w=a.view.getWidth(),h=a.view.getHeight();
  if(w<=0||h<=0||a.previewWidth<=0||a.previewHeight<=0)return;
  // TextureView fits the producer to both dimensions independently. Undo
  // that stretch on the view itself so bitmap reads retain the full stream.
  float fill=Math.max(w/(float)a.previewWidth,h/(float)a.previewHeight);
  a.view.setTransform(transform(w,h,displayDegrees));
  a.view.setScaleX(fill*a.previewWidth/w);
  a.view.setScaleY(fill*a.previewHeight/h);
 }
 Rect focusArea(float x,float y){
  int w=a.view.getWidth(),h=a.view.getHeight();
  float u=w*.5f+(x-w*.5f)/a.view.getScaleX();
  float v=h*.5f+(y-h*.5f)/a.view.getScaleY();
  return CameraTouch.area(u,v,w,h,sensorToDisplay,false);
 }
 void fail(){
  if(!current())return;
  a.legacyOnly=true;a.release();a.view.postDelayed(a::open,250);
 }
 void close(){
  if(session!=null)session.close();
  if(device!=null)device.close();
  if(output!=null)output.release();
  a.view.setTransform(null);a.view.setScaleX(1);a.view.setScaleY(1);
 }
 void repeat()throws CameraAccessException{
  session.setRepeatingRequest(request.build(),results,a.ui);
 }
 boolean settling(){return Math.abs(requested-confirmed)>.015f||SystemClock.uptimeMillis()-changed<280;}
 final CameraCaptureSession.CaptureCallback results=new CameraCaptureSession.CaptureCallback(){
  @Override public void onCaptureCompleted(CameraCaptureSession s,CaptureRequest r,TotalCaptureResult result){
   if(!current()||s!=session)return;
   Float applied=result.get(CaptureResult.CONTROL_ZOOM_RATIO);
   Float sent=r.get(CaptureRequest.CONTROL_ZOOM_RATIO);
   reportZoom(sent,applied);
   Integer af=result.get(CaptureResult.CONTROL_AF_STATE);
   if(a.touch.focusing&&af!=null&&r.get(CaptureRequest.CONTROL_AF_MODE)==CaptureRequest.CONTROL_AF_MODE_AUTO&&
      (af==CaptureResult.CONTROL_AF_STATE_FOCUSED_LOCKED||af==CaptureResult.CONTROL_AF_STATE_NOT_FOCUSED_LOCKED)){
    a.touch.focusResult(af==CaptureResult.CONTROL_AF_STATE_FOCUSED_LOCKED);
   }
  }
 };
 void reportZoom(Float sent,Float applied){
   if(sent!=null&&Math.abs(sent-requested)<.001f){
    if(applied!=null&&Math.abs(applied-confirmed)>.001f){
     confirmed=applied;a.touch.showZoom(confirmed);
    }
    if(Math.abs(requested-confirmed)>.015f&&SystemClock.uptimeMillis()-changed>1000){
     requested=confirmed;a.touch.target=100*confirmed;
     a.touch.showZoom(confirmed);
     a.message("Camera limited the zoom");
    }
   }
 }
 void zoom(float ratio){
  float next=Math.max(1,Math.min(maxZoom,ratio));
  if(next==requested)return;
  try{
   request.set(CaptureRequest.CONTROL_ZOOM_RATIO,next);
   repeat();requested=next;changed=SystemClock.uptimeMillis();
   a.touch.invalidateScan();
  }catch(Exception e){fail();}
 }
 void toggle(){
  if(!flash){a.message("No torch on this camera");return;}
  try{
   request.set(CaptureRequest.FLASH_MODE,a.torch?CaptureRequest.FLASH_MODE_OFF:CaptureRequest.FLASH_MODE_TORCH);
   repeat();a.torch=!a.torch;a.torchGlass.setLit(a.torch);
  }catch(Exception e){a.message("Light unavailable");}
 }
 // CONTROL_ZOOM_RATIO uses the post-zoom sensor coordinate system.
 static Rect region(Rect sensor,Size stream,Rect normalized){
  float scale=Math.min((float)sensor.width()/stream.getWidth(),(float)sensor.height()/stream.getHeight());
  float dx=scale*stream.getWidth()/2000f,dy=scale*stream.getHeight()/2000f;
  return new Rect(Math.round(sensor.exactCenterX()+normalized.left*dx),Math.round(sensor.exactCenterY()+normalized.top*dy),
    Math.round(sensor.exactCenterX()+normalized.right*dx),Math.round(sensor.exactCenterY()+normalized.bottom*dy));
 }
 void focus(Rect area)throws CameraAccessException{
  if(afRegions>0)request.set(CaptureRequest.CONTROL_AF_REGIONS,
   new MeteringRectangle[]{new MeteringRectangle(region(sensor,size,area),1000)});
  request.set(CaptureRequest.CONTROL_AF_MODE,CaptureRequest.CONTROL_AF_MODE_AUTO);
  request.set(CaptureRequest.CONTROL_AF_TRIGGER,CaptureRequest.CONTROL_AF_TRIGGER_START);
  session.capture(request.build(),null,a.ui);
  request.set(CaptureRequest.CONTROL_AF_TRIGGER,CaptureRequest.CONTROL_AF_TRIGGER_IDLE);
  repeat();
 }
 void restore()throws CameraAccessException{
  request.set(CaptureRequest.CONTROL_AF_TRIGGER,CaptureRequest.CONTROL_AF_TRIGGER_CANCEL);
  session.capture(request.build(),null,a.ui);
  request.set(CaptureRequest.CONTROL_AF_TRIGGER,CaptureRequest.CONTROL_AF_TRIGGER_IDLE);
  request.set(CaptureRequest.CONTROL_AF_MODE,afMode);
  if(afRegions>0)request.set(CaptureRequest.CONTROL_AF_REGIONS,null);
  repeat();
 }
}
