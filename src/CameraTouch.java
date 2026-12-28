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
 List<Integer> ratios;
 int rotation,index,token;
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
  a.view.setOnTouchListener(this);
 }
 void attach(int degrees,boolean front){
  rotation=degrees;mirror=front;
  try{
   Camera.Parameters p=a.camera.getParameters();
   if(p.isZoomSupported()&&p.getMaxZoom()>0){
    index=p.getZoom();
    ratios=p.getZoomRatios().subList(0,p.getMaxZoom()+1);
   }
  }catch(RuntimeException ignored){ratios=null;}
 }
 void detach(){
  tap=focusing=pending=pinching=false;initialSpan=0;token++;ratios=null;
  a.ui.removeCallbacks(restore);a.view.removeCallbacks(apply);
  for(View v:new View[]{ring,badge}){v.animate().cancel();v.setVisibility(View.GONE);}
 }
 @Override public boolean onTouch(View v,MotionEvent e){
  if(a.camera==null||a.paused)return false;
  // Measure from first contact so short pinches also work on high-density displays.
  if(e.getPointerCount()==2&&e.getActionMasked()!=MotionEvent.ACTION_POINTER_UP){
   float span=(float)Math.hypot(e.getX(1)-e.getX(0),e.getY(1)-e.getY(0));
   if(initialSpan==0){
    initialSpan=Math.max(slop,span);
    if(ratios!=null)initialZoom=pending?target:ratios.get(index);
    else a.message("Zoom unavailable on this camera");
   }
   if(ratios!=null&&(pinching||Math.abs(span-initialSpan)>slop)){
    if(!pinching){restoreFocus();pinching=true;}
    target=Math.max(ratios.get(0),Math.min(ratios.get(ratios.size()-1),initialZoom*span/initialSpan));
    if(!pending){pending=true;a.view.postOnAnimation(apply);}
   }
  }else{initialSpan=0;pinching=false;}
  int action=e.getActionMasked();
  if(action==MotionEvent.ACTION_DOWN){tap=true;downX=e.getX();downY=e.getY();}
  if(e.getPointerCount()>1||action==MotionEvent.ACTION_CANCEL||
     Math.hypot(e.getX()-downX,e.getY()-downY)>slop)tap=false;
  if(action==MotionEvent.ACTION_UP&&tap&&e.getEventTime()-e.getDownTime()<ViewConfiguration.getLongPressTimeout()){
   focus(e.getX(),e.getY());
  }
  return true;
 }
 static int nearest(List<Integer> ratios,float value){
  int i=0;
  while(i+1<ratios.size()&&value>(ratios.get(i)+ratios.get(i+1))*.5f)i++;
  return i;
 }
 void briefly(View v,int hold){
  v.animate().cancel();v.setAlpha(1);v.setVisibility(View.VISIBLE);
  v.animate().alpha(0).setStartDelay(hold).setDuration(210).withEndAction(()->v.setVisibility(View.GONE)).start();
 }
 void applyZoom(){
  pending=false;
  if(a.camera==null||ratios==null)return;
  int next=nearest(ratios,target);
  try{
   if(index!=next){
    Camera.Parameters p=a.camera.getParameters();
    p.setZoom(next);a.camera.setParameters(p);index=next;
    // Wait for the new preview before accepting another scanner result.
    a.ready=false;a.serial++;a.last=-1;a.repeats=0;
    a.status("SCANNING","Hold steady","");
   }
   badge.setText(String.format(Locale.getDefault(),"%.1f×",ratios.get(index)/100f));
   briefly(badge,800);
  }catch(RuntimeException e){ratios=null;a.message("Camera could not change zoom");}
 }
 // Touch coordinates belong to the entire centred TextureView, including its
 // cropped margins. Camera1 areas are relative to the already zoomed image.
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
 void focus(float x,float y){
  restoreFocus();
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
    Rect r=area(x,y,a.view.getWidth(),a.view.getHeight(),rotation,mirror);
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
   a.camera.cancelAutoFocus();
   Camera.Parameters p=a.camera.getParameters();
   if(p.getMaxNumFocusAreas()>0)p.setFocusAreas(null);
   p.setFocusMode(originalMode);a.camera.setParameters(p);
  }catch(RuntimeException ignored){}
 }
}
