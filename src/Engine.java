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
 }
 Matcher.Match run(Bitmap frame)throws Exception{
  int size=224*224;
  int[] pixels=new int[size];frame.getPixels(pixels,0,224,0,0,224,224);
  return Encoder.classify(pixels,env,session,matcher);
 }
}
