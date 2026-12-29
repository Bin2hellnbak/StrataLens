package app.stratalens.offline;

import android.content.Context;
import android.graphics.Bitmap;
import java.io.*;
import java.nio.*;
import java.util.Collections;
import ai.onnxruntime.*;

final class Engine {
 final Matcher matcher;
 final OrtEnvironment env;
 final OrtSession session;
 Engine(Context c)throws Exception{
  File file=new File(c.getFilesDir(),"dinov2-1.onnx");
  if(!file.exists()){
   File tmp=new File(c.getFilesDir(),"model.part");
   try(InputStream in=c.getAssets().open("dino.onnx");OutputStream out=new FileOutputStream(tmp)){
    byte[] buf=new byte[131072];int n;
    while((n=in.read(buf))!=-1)out.write(buf,0,n);
   }
   if(!tmp.renameTo(file)&&!file.exists())throw new IOException();
  }
  env=OrtEnvironment.getEnvironment();
  try(OrtSession.SessionOptions opt=new OrtSession.SessionOptions()){
   opt.setIntraOpNumThreads(3);opt.setInterOpNumThreads(1);
   session=env.createSession(file.getPath(),opt);
  }
  matcher=new Matcher(c.getAssets().open("index.bin"));
  matcher.taxa=new ToothIndex(c.getAssets().open("taxa.dat"));
  matcher.loadTeeth(c.getAssets().open("teeth.dat"));
  matcher.loadShore(c.getAssets().open("shore.dat"));
  matcher.loadMinerals(c.getAssets().open("minerals.dat"));
  matcher.loadNatural(c.getAssets().open("natural.dat"));
  matcher.review=new CrystalReview(c.getAssets().open("crystals.dat"),matcher.names);
  matcher.loadPairs(c.getAssets().open("pairs.dat"));
  matcher.loadCrystals(c.getAssets().open("selenite.dat"));
 }
 Matcher.Match scan(Bitmap frame)throws Exception{
  Matcher.Match full=run(Bitmap.createScaledBitmap(frame,224,224,true));
  // A broad gypsum suggestion still needs a second look for the selenite variety.
  if(full==null||(full.fieldHint>=0&&!matcher.names[full.fieldHint].equals("Gypsum"))||full.pair>=0||full.tooth||Thread.currentThread().isInterrupted())return full;
  // A landscape gypsum image can still resolve to the selenite variety
  // when viewed upright. Preserve the parent label for any other result.
  boolean refineGypsum=full.strong()&&frame.getWidth()>frame.getHeight()&&matcher.names[full.top[0]].equals("Gypsum");
  if(full.strong()&&!refineGypsum)return full;
  // A slim specimen held vertically can occupy less than a third of the guide.
  // Exclude outer background and the hand at the base for a second look.
  int w=frame.getWidth(),h=frame.getHeight();
  if(w<64||h<64)return full;
  // When the frame resembles a field photo, check a square crop without
  // the surrounding hand or display border. Require a close reference hit.
  if(w==h&&full.fieldSimilarity>=.60f&&full.fieldHint<0&&!full.consensus&&
     full.supportingPhotos<6&&!full.crystal&&!Thread.currentThread().isInterrupted()){
   int inset=w/8;
   Bitmap centre=Bitmap.createBitmap(frame,inset,inset,w-2*inset,w-2*inset);
   Matcher.Match crop=run(Bitmap.createScaledBitmap(centre,224,224,true));
   if(crop!=null&&crop.fieldHint>=0&&crop.fieldSimilarity>=.84f)return crop;
  }
  Bitmap detail;
  if(w>h){
   android.graphics.Matrix rotate=new android.graphics.Matrix();rotate.setRotate(-90);
   detail=Bitmap.createBitmap(frame,0,0,w,h,rotate,true);
  }else{
   detail=Bitmap.createBitmap(frame,w*28/100,h*8/100,w*44/100,h*78/100);
  }
  Matcher.Match inner=run(Bitmap.createScaledBitmap(detail,224,224,true));
  return combine(full,inner,refineGypsum,w<=h);
 }

 // The narrow view stretches a thin strip to a square. It must not turn
 // competing interpretations into an automatic hold.
 Matcher.Match combine(Matcher.Match full,Matcher.Match inner,boolean refineGypsum,boolean portrait){
  if(inner!=null){
   if(full.compareFirst>=0&&(inner.strong()||inner.pair>=0))return full;
   // Both general rankings see quartz. Ignore a weak specialist override
   // that only appears in the distorted detail. Preserve any full-frame lead.
   if(portrait&&inner.gypsumComparison&&!full.crystal&&!full.gypsumComparison&&
      isQuartz(matcher.names[full.top[1]])&&
      matcher.names[full.top[0]].equals("Quartz")&&isQuartz(matcher.names[inner.top[0]])){
    if(full.compareFirst<0&&full.fieldHint<0&&!full.consensus&&full.supportingPhotos<6&&
       full.similarity>=.50f){
     full.fieldHint=full.top[0];full.referenceSimilarity=full.similarity;
    }
    return full;
   }
   if(refineGypsum&&!inner.crystal)return full;
   if((inner.crystal||inner.gypsumComparison)&&((portrait&&full.gypsumEvidence<.20f)||matcher.names[full.top[0]].startsWith("Fossil · ")))return full;
   if(inner.gypsumComparison&&!full.strong()&&!full.crystal&&full.fieldHint<0){
    if(!full.gypsumComparison||inner.referenceSimilarity>full.referenceSimilarity)return inner;
    return full;
   }
   if(full.fieldHint>=0&&!inner.crystal)return full;
   // A second crop alone must not turn an ambiguous view into a gypsum lock.
   if(inner.crystal){
    boolean corroborated=full.crystal||matcher.names[full.top[0]].equals("Gypsum")||
      matcher.names[full.top[0]].equals("Selenite (gypsum)");
    if(!corroborated){
     if(full.fieldHint>=0||full.strong())return full;
     full.compareFirst=full.top[0];full.compareSecond=inner.top[0];
     full.gypsumComparison=true;full.consensus=false;full.supportingPhotos=0;
     return full;
    }
    if(!full.crystal||inner.referenceSimilarity>full.referenceSimilarity){
     inner.tentative=true;
     return inner;
    }
    return full;
   }
   if(inner.pair>=0||inner.strong())return inner;
   if(inner.fieldHint>=0&&!full.consensus&&full.supportingPhotos<6&&!full.crystal&&
     (inner.fieldHint==full.compareFirst||inner.fieldHint==full.top[0]))return inner;
  }
  return full;
 }
 private static boolean isQuartz(String key){
  return key.equals("Quartz")||key.startsWith("Quartz ")||key.endsWith(" Quartz")||
   key.equals("Amethyst")||key.equals("Citrine")||key.equals("Morion");
 }
 Matcher.Match run(Bitmap frame)throws Exception{
  int size=224*224;
  int[] pixels=new int[size];frame.getPixels(pixels,0,224,0,0,224,224);
  return Encoder.classify(pixels,env,session,matcher);
 }
}
