package app.stratalens.offline;
import ai.onnxruntime.*;
import java.nio.*;
import java.util.Collections;

final class Encoder {
 static Matcher.Match classify(int[] pixels,OrtEnvironment env,OrtSession session,Matcher matcher)throws Exception {
  int size=224*224;
  float[] input=new float[size*3];double avg=0,sq=0;
  for(int i=0;i<size;i++){
   int p=pixels[i],r=p>>16&255,g=p>>8&255,b=p&255;
   double lum=.3*r+.59*g+.11*b;avg+=lum;sq+=lum*lum;
   input[i]=(r/255f-.485f)/.229f;input[i+size]=(g/255f-.456f)/.224f;input[i+2*size]=(b/255f-.406f)/.225f;
  }
  avg/=size;if(avg<14||avg>246||sq/size-avg*avg<70)return null;
  try(OnnxTensor tensor=OnnxTensor.createTensor(env,FloatBuffer.wrap(input),new long[]{1,3,224,224});
      OrtSession.Result output=session.run(Collections.singletonMap("pixel_values",tensor))){
   FloatBuffer values=((OnnxTensor)output.get(0)).getFloatBuffer();
   float[] f=new float[768];values.get(f,0,384);
   for(int t=0;t<256;t++)for(int j=384;j<768;j++)f[j]+=values.get()/256;
   return matcher.predict(f);
  }
 }
}
