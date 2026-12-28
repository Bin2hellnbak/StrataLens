package app.stratalens.offline;

import java.io.*;
import java.util.*;

final class ToothIndex {
 static final class Candidate {
  final String name,url,source;
  final float similarity;
  Candidate(String name,String url,String source,float similarity){
   this.name=name;this.url=url;this.source=source;this.similarity=similarity;
  }
 }
 private final String[] names,urls,sources;
 private final float[][] features;
 ToothIndex(InputStream in)throws IOException{
  try(DataInputStream d=new DataInputStream(new BufferedInputStream(in))){
   int n=d.readInt();
   names=new String[n];urls=new String[n];sources=new String[n];features=new float[n][];
   for(int i=0;i<n;i++){
    names[i]=d.readUTF();urls[i]=d.readUTF();sources[i]=d.readUTF();
    features[i]=Matcher.read(d,Matcher.D*3);
   }
  }
 }
 Candidate[] nearest(float[] x){
  // Collapse crop variants and repeated labels before measuring separation.
  Map<String,Candidate> best=new HashMap<>();
  for(int i=0;i<names.length;i++){
   float similarity=-1;
   for(int j=0;j<3;j++)similarity=Math.max(similarity,Matcher.dot(x,features[i],j*Matcher.D));
   Candidate prior=best.get(names[i]);
   if(prior==null||prior.similarity<similarity)
    best.put(names[i],new Candidate(names[i],urls[i],sources[i],similarity));
  }
  List<Candidate> sorted=new ArrayList<>(best.values());
  Collections.sort(sorted,(l,r)->Float.compare(r.similarity,l.similarity));
  return sorted.subList(0,Math.min(3,sorted.size())).toArray(new Candidate[0]);
 }
 static String suggestion(Candidate[] choices){
  if(choices==null||choices.length<2)return null;
  float best=choices[0].similarity,gap=best-choices[1].similarity;
  return best>=.80f&&gap>=(best>=.90f?.05f:.08f)?choices[0].name:null;
 }
}
