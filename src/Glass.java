package app.stratalens.offline;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;

/** Uses downsampled preview pixels, so the tint follows the scene without retaining a camera frame. */
final class Glass extends Drawable {
 final View owner;
 final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
 final float density;
 final boolean torch;
 boolean lit;
 Bitmap sample;
 final RectF frame=new RectF();
 final Path mask=new Path();
 Glass(View v,boolean isTorch){
  owner=v;torch=isTorch;density=v.getResources().getDisplayMetrics().density;
 }
 void update(Bitmap preview){
  sample=preview;invalidateSelf();
 }
 void setLit(boolean value){
  lit=value;owner.setContentDescription(lit?"Turn torch off":"Turn torch on");invalidateSelf();
 }
 @Override public void draw(Canvas c){
  float w=getBounds().width(),h=getBounds().height(),r=Math.min(30*density,h/2);
  if(w<1||h<1)return;
  frame.set(.7f*density,.7f*density,w-.7f*density,h-.7f*density);
  mask.reset();mask.addRoundRect(frame,r,r,Path.Direction.CW);
  c.save();c.clipPath(mask);
  paint.setStyle(Paint.Style.FILL);paint.setShader(null);paint.setColor(Color.WHITE);
  View parent=(View)owner.getParent();
  if(sample!=null&&parent!=null){
   float width=parent.getWidth(),height=parent.getHeight();
   float scale=Math.max(width/sample.getWidth(),height/sample.getHeight())*1.06f;
   float dx=(width-sample.getWidth()*scale)/2-owner.getLeft();
   float dy=(height-sample.getHeight()*scale)/2-owner.getTop();
   c.drawBitmap(sample,null,new RectF(dx,dy,dx+sample.getWidth()*scale,dy+sample.getHeight()*scale),paint);
  }
  c.drawColor(lit?0xd7abffe8:0xb2050f19);
  paint.setShader(new LinearGradient(0,0,w*.35f,h,new int[]{0x53ffffff,0x18e2fbff,0x04ffffff,0x13b4e3ff},new float[]{0,.3f,.72f,1},Shader.TileMode.CLAMP));
  c.drawRect(frame,paint);c.restore();
  paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(density);
  paint.setShader(new LinearGradient(0,0,w,h,new int[]{0xbaffffff,0x23ffffff,0x70daefff},null,Shader.TileMode.CLAMP));
  c.drawRoundRect(frame,r,r,paint);paint.setShader(null);
  if(torch){
   c.save();c.translate(w/2,h/2);c.scale(density,density);
   paint.setColor(lit?0xff07191c:Color.WHITE);paint.setStrokeWidth(1.8f);paint.setStrokeJoin(Paint.Join.ROUND);
   Path p=new Path();p.moveTo(2,-11);p.lineTo(-8,1);p.lineTo(-1,1);p.lineTo(-2,11);p.lineTo(8,-2);p.lineTo(1,-2);p.close();
   paint.setStyle(lit?Paint.Style.FILL:Paint.Style.STROKE);c.drawPath(p,paint);c.restore();
  }
 }
 public int getOpacity(){return PixelFormat.TRANSLUCENT;}
 public void setAlpha(int a){}
 public void setColorFilter(ColorFilter f){}
}
