package app.stratalens.offline;

import java.io.*;
import java.util.*;

final class Matcher {
 final String[] names;
 final float[] mean, weights, refs;
 final int[] labels, counts;
 static final int D=768;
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
  boolean strong(){return similarity>=.42f && margin>=.085f && score>=.34f;}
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
  result.margin=result.score-scores[top[1]];return result;
 }
}
