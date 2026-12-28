package app.stratalens.offline;

import java.io.*;
import java.util.*;

final class Matcher {
 final String[] names;
 final float[] mean, weights, refs;
 final int[] labels, counts;
 static final int D=768;
 private float[] crystalWeights,crystalRefs;
 private int selenite=-1;
 int extra;
 void loadCrystals(InputStream in)throws IOException{
  try(DataInputStream data=new DataInputStream(new BufferedInputStream(in))){
   extra=data.readInt();
   int examples=data.readInt();
   crystalWeights=read(data,D);
   crystalRefs=read(data,D*examples);
   for(int i=0;i<names.length;i++)if(names[i].equals("Gypsum Selenite")){
    selenite=i;
    names[i]="Selenite (gypsum)";
    counts[i]+=extra;
   }
   if(selenite<0)throw new IOException("Missing label");
  }
 }
 Matcher(InputStream in) throws IOException {
  try(DataInputStream d=new DataInputStream(new BufferedInputStream(in,131072))){
   int n=d.readInt(),m=d.readInt();
   names=new String[n]; counts=new int[n];
   for(int i=0;i<n;i++) names[i]=d.readUTF();
   mean=read(d,D); weights=read(d,n*D); refs=read(d,m*D);
   labels=new int[m];
   for(int j=0;j<m;j++) counts[labels[j]=d.readInt()]++;
  }
 }
 static float[] read(DataInputStream d,int n)throws IOException {
  float[] a=new float[n];for(int i=0;i<n;i++)a[i]=d.readFloat();return a;
 }
 static float dot(float[] a,float[] b,int off) {
  float sum=0;for(int j=0;j<D;j++)sum+=a[j]*b[j+off];return sum;
 }
 static class Match {
  int[] top={-1,-1,-1};
  float similarity,margin,score;
  boolean crystal;
  boolean tentative;
  boolean strong(){return crystal?!tentative:similarity>=.42f && margin>=.085f && score>=.34f;}
 }
 Match predict(float[] x){
  for(int offset=0;offset<D;offset+=384){
   double sq=0;
   for(int j=offset;j<offset+384;j++){x[j]-=mean[j];sq+=x[j]*x[j];}
   float scale=(float)(1/Math.sqrt(Math.max(1e-16,2*sq)));
   for(int j=offset;j<offset+384;j++)x[j]*=scale;
  }
  float[] sim=new float[names.length];Arrays.fill(sim,-2);
  for(int i=0;i<labels.length;i++){
   int k=labels[i];sim[k]=Math.max(sim[k],dot(x,refs,i*D));
  }
  Match result=new Match();int[] top=result.top;
  float[] scores=new float[names.length];
  for(int k=0;k<names.length;k++){
   scores[k]=(sim[k]+dot(x,weights,k*D))*.5f;
   for(int t=0;t<3;t++)if(top[t]<0||scores[k]>scores[top[t]]){
    for(int j=2;j>t;j--)top[j]=top[j-1];top[t]=k;break;
   }
  }
  result.similarity=sim[top[0]];result.score=scores[top[0]];
  result.margin=result.score-scores[top[1]];
  if(selenite>=0 && (!result.strong() || names[top[0]].equals("Gypsum"))){
   float affinity=dot(x,crystalWeights,0);
   if(affinity>=.32f){
    float nearest=0;
    for(int off=0;off<crystalRefs.length;off+=D)nearest=Math.max(nearest,dot(x,crystalRefs,off));
    if(nearest>=.46f){
     int old=top[0];
     if(old!=selenite){
      if(top[1]!=selenite)top[2]=top[1];
      top[1]=old;top[0]=selenite;
     }
     result.crystal=true;
     result.tentative=affinity<.42f || nearest<.48f;
    }
   }
  }
  return result;
 }
}
