package app.stratalens.offline;

import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Camera;
import android.view.*;
import android.widget.TextView;
import java.util.*;

@SuppressWarnings("deprecation")
final class CameraTouch implements View.OnTouchListener {
 final Main a;
 float initialSpan,initialZoom;
 boolean pinching;
 final View ring;
 final TextView badge;
 final int slop;
 float zoom=1f;
 int rotation,token;
 boolean mirror,tap,focusing,pending;
 float target,downX,downY;
 String originalMode;
 final Runnable restore=this::restoreFocus;
 final Runnable apply=this::applyZoom;

 CameraTouch(Main main){
  a=main;
  slop=ViewConfiguration.get(a).getScaledTouchSlop();
  ring=new View(a);
  ring.setVisibility(View.GONE);
  a.add(ring,Gravity.TOP|Gravity.LEFT,a.dp(64),a.dp(64),0);
  badge=a.label("",15,Color.WHITE);
  badge.setGravity(Gravity.CENTER);
  badge.setBackground(a.box(0xb012202c,18));
  badge.setVisibility(View.GONE);
  a.add(badge,Gravity.TOP|Gravity.CENTER_HORIZONTAL,a.dp(76),a.dp(36),76);
  a.guideView.setOnTouchListener(this);
 }
 void attach(int degrees,boolean front){
  rotation=degrees;mirror=front;
  target=100;zoom=1;
 }
 void detach(){
  tap=focusing=pending=pinching=false;initialSpan=0;token++;zoom=1;target=100;
  a.view.setScaleX(1);a.view.setScaleY(1);
  a.ui.removeCallbacks(restore);a.view.removeCallbacks(apply);
  for(View v:new View[]{ring,badge}){v.animate().cancel();v.setVisibility(View.GONE);}
 }
 @Override public boolean onTouch(View v,MotionEvent e){
  if(!a.connected()||a.paused)return false;
  // Measure from first contact so short pinches also work on high-density displays.
  if(e.getPointerCount()==2&&e.getActionMasked()!=MotionEvent.ACTION_POINTER_UP){
   float span=(float)Math.hypot(e.getX(1)-e.getX(0),e.getY(1)-e.getY(0));
   if(initialSpan==0){
    initialSpan=Math.max(slop,span);
    initialZoom=target;
   }
   if(pinching||Math.abs(span-initialSpan)>slop){
    if(!pinching){restoreFocus();pinching=true;}
    target=Math.max(100f,Math.min(maxZoom()*100f,initialZoom*span/initialSpan));
    if(!pending){pending=true;a.view.postOnAnimation(apply);}
   }
  }else{initialSpan=0;pinching=false;}
  int action=e.getActionMasked();
  if(action==MotionEvent.ACTION_DOWN){tap=true;downX=e.getX();downY=e.getY();}
  if(e.getPointerCount()>1||action==MotionEvent.ACTION_CANCEL||
     Math.hypot(e.getX()-downX,e.getY()-downY)>slop)tap=false;
  if(action==MotionEvent.ACTION_UP&&tap&&e.getEventTime()-e.getDownTime()<ViewConfiguration.getLongPressTimeout()){
   focus(e.getX()-a.view.getLeft(),e.getY()-a.view.getTop());
  }
  return true;
 }
 void briefly(View v,int hold){
  v.animate().cancel();v.setAlpha(1);v.setVisibility(View.VISIBLE);
  v.animate().alpha(0).setStartDelay(hold).setDuration(210).withEndAction(()->v.setVisibility(View.GONE)).start();
 }
 float maxZoom(){
  if(a.modern!=null)return a.modern.maxZoom;
  // Limit enlargement so the centre region still supplies the model's 224px input.
  float width=a.previewWidth*(float)a.root.getWidth()/Math.max(1,a.view.getWidth());
  return a.previewWidth==0?2f:Math.max(1f,Math.min(2f,.78f*width/224f));
 }
 void invalidateScan(){
  a.serial++;a.last=-1;a.repeats=0;a.previousEligible=false;a.ready=false;
  a.status("SCANNING","Hold steady","");
 }
 void applyZoom(){
  pending=false;
  if(!a.connected()||a.paused)return;
  float next=Math.min(maxZoom(),Math.max(1,target/100f));
  if(a.modern!=null){a.modern.zoom(next);return;}
  if(zoom!=next){
   zoom=next;
   // View scaling affects rendering, not TextureView.getBitmap().
   // Apply the corresponding source crop separately to every sampled frame.
   a.view.setScaleX(zoom);a.view.setScaleY(zoom);
   invalidateScan();
  }
  showZoom(zoom);
 }
 void showZoom(float applied){
  badge.setText(String.format(Locale.getDefault(),"%.1f×",applied));
  briefly(badge,800);
 }
 Bitmap visibleFrame(Bitmap b){
  if(zoom==1f)return b;
  int w=Math.max(1,Math.round(b.getWidth()/zoom)),h=Math.max(1,Math.round(b.getHeight()/zoom));
  return Bitmap.createBitmap(b,(b.getWidth()-w)/2,(b.getHeight()-h)/2,w,h);
 }
 float sensor(float point,int size){return size*.5f+(point-size*.5f)/zoom;}
 static Rect area(float x,float y,int w,int h,int rotation,boolean mirror){
  int u=Math.round(2000*x/w-1000),v=Math.round(2000*y/h-1000);
  for(int i=0;i<rotation;i+=90){int t=u;u=v;v=-t;}
  if(mirror)u=-u;
  u=Math.max(-900,Math.min(900,u));v=Math.max(-900,Math.min(900,v));
  return new Rect(u-100,v-100,u+100,v+100);
 }
 void outline(int color){
  GradientDrawable border=a.box(0x10000000,22);
  border.setStroke(a.dp(2),color);ring.setBackground(border);
 }
 boolean focusReported;
 void focusResult(boolean ok){
  if(focusReported)return;
  focusReported=true;outline(ok?a.mint:0xffffbf78);briefly(ring,550);
 }
 void focus(float x,float y){
  restoreFocus();
  focusReported=false;
  if(a.modern!=null){
   if(!a.modern.autoFocus){a.message("Tap focus unavailable");return;}
   try{
    boolean spot=a.modern.afRegions>0;
    a.modern.focus(area(x,y,a.view.getWidth(),a.view.getHeight(),rotation,false));
    focusing=true;
    ring.setX(spot?x+a.view.getLeft()-a.dp(32):(a.root.getWidth()-a.dp(64))/2f);
    ring.setY(spot?y+a.view.getTop()-a.dp(32):(a.root.getHeight()-a.dp(64))/2f);
    outline(Color.WHITE);briefly(ring,2400);a.ui.postDelayed(restore,3200);
   }catch(Exception e){a.message("Camera could not focus");}
   return;
  }
  Camera c=a.camera;
  try{
   Camera.Parameters p=c.getParameters();
   if(!p.getSupportedFocusModes().contains("auto")){a.message("Tap focus unavailable");return;}
   originalMode=p.getFocusMode();
   focusing=true;
   int id=++token;
   c.cancelAutoFocus();
   p.setFocusMode("auto");
   boolean spot=p.getMaxNumFocusAreas()>0;
   if(spot){
    Rect r=area(sensor(x,a.view.getWidth()),sensor(y,a.view.getHeight()),a.view.getWidth(),a.view.getHeight(),rotation,mirror);
    p.setFocusAreas(Collections.singletonList(new Camera.Area(r,1000)));
   }
   c.setParameters(p);
   ring.setX(spot?x+a.view.getLeft()-a.dp(32):(a.root.getWidth()-a.dp(64))/2f);
   ring.setY(spot?y+a.view.getTop()-a.dp(32):(a.root.getHeight()-a.dp(64))/2f);
   outline(Color.WHITE);briefly(ring,2400);
   a.ui.postDelayed(restore,3200);
   c.autoFocus((ok,cam)->{
    if(id!=token||cam!=a.camera)return;
    outline(ok?a.mint:0xffffbf78);briefly(ring,550);
   });
  }catch(RuntimeException e){restoreFocus();a.message("Camera could not focus");}
 }
 void restoreFocus(){
  if(!focusing)return;
  focusing=false;token++;a.ui.removeCallbacks(restore);
  ring.animate().cancel();ring.setVisibility(View.GONE);
  try{
   if(a.modern!=null){a.modern.restore();return;}
   a.camera.cancelAutoFocus();
   Camera.Parameters p=a.camera.getParameters();
   if(p.getMaxNumFocusAreas()>0)p.setFocusAreas(null);
   p.setFocusMode(originalMode);a.camera.setParameters(p);
  }catch(Exception ignored){}
 }
}
